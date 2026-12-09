package com.example.theoraclesplate.data.local

import android.annotation.SuppressLint
import android.content.Context
import android.content.SharedPreferences
import androidx.annotation.VisibleForTesting
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TokenManager private constructor(
    private val prefs: SharedPreferences,
    private val encryptedStorageActive: Boolean,
    initialSessionInvalidated: Boolean
) {
    private val _sessionExpiredFlow = MutableSharedFlow<Unit>(
        replay = if (initialSessionInvalidated) 1 else 0,
        extraBufferCapacity = 1
    )
    val sessionExpiredFlow = _sessionExpiredFlow.asSharedFlow()

    val isEncryptedStorageActive: Boolean
        get() = encryptedStorageActive

    init {
        if (initialSessionInvalidated) {
            _sessionExpiredFlow.tryEmit(Unit)
        }
    }

    @Inject
    constructor(@ApplicationContext context: Context) : this(
        initSecureStorage(context)
    )

    private constructor(initResult: StorageInitResult) : this(
        prefs = initResult.prefs,
        encryptedStorageActive = initResult.encryptedStorageActive,
        initialSessionInvalidated = initResult.sessionInvalidated
    )

    @VisibleForTesting
    internal constructor(
        prefsFactory: () -> SharedPreferences,
        wipeCorruptedStorage: () -> Unit = {}
    ) : this(
        initWithFactory(prefsFactory, wipeCorruptedStorage)
    )

    companion object {
        internal const val ENCRYPTED_PREFS_NAME = "oracle_secure_prefs"
        internal const val LEGACY_PREFS_NAME = "oracle_prefs"
        private const val KEY_TOKEN = "jwt_token"
        private const val KEY_REFRESH_TOKEN = "refresh_token"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_USER_ROLE = "user_role"
        private const val KEY_USER_ROLES = "user_roles"
        private const val KEY_USER_NAME = "user_name"
        private const val KEY_USER_EMAIL = "user_email"
        private const val KEY_PROFILE_IMAGE = "profile_image"
        private const val KEY_SELECTED_RESTAURANT_ID = "selected_restaurant_id"
        private const val KEY_SELECTED_CITY_ID = "selected_city_id"

        private data class StorageInitResult(
            val prefs: SharedPreferences,
            val encryptedStorageActive: Boolean,
            val sessionInvalidated: Boolean
        )

        private fun initSecureStorage(context: Context): StorageInitResult {
            return initWithFactory(
                prefsFactory = {
                    val securePrefs = createEncryptedPrefs(context)
                    migrateAndDeleteLegacyPrefs(context, securePrefs)
                    securePrefs
                },
                wipeCorruptedStorage = {
                    deletePrefsFile(context, ENCRYPTED_PREFS_NAME)
                    deletePrefsFile(context, LEGACY_PREFS_NAME)
                }
            )
        }

        private fun initWithFactory(
            prefsFactory: () -> SharedPreferences,
            wipeCorruptedStorage: () -> Unit
        ): StorageInitResult {
            return try {
                StorageInitResult(
                    prefs = prefsFactory(),
                    encryptedStorageActive = true,
                    sessionInvalidated = false
                )
            } catch (_: Exception) {
                // Encryption key or ciphertext may be corrupted (e.g., after keystore reset).
                // Wipe all local credential stores, invalidate any prior session, and retry encrypted init once.
                runCatching { wipeCorruptedStorage() }
                try {
                    StorageInitResult(
                        prefs = prefsFactory(),
                        encryptedStorageActive = true,
                        sessionInvalidated = true
                    )
                } catch (_: Exception) {
                    // Never fall back to plaintext SharedPreferences on disk.
                    // Use non-persisted in-memory storage and require reauthentication across restarts.
                    StorageInitResult(
                        prefs = VolatileInMemorySharedPreferences(),
                        encryptedStorageActive = false,
                        sessionInvalidated = true
                    )
                }
            }
        }

        @Suppress("DEPRECATION")
        private fun createEncryptedPrefs(context: Context): SharedPreferences {
            val masterKey = MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            return EncryptedSharedPreferences.create(
                context,
                ENCRYPTED_PREFS_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        }

        @SuppressLint("ApplySharedPref")
        private fun migrateAndDeleteLegacyPrefs(context: Context, securePrefs: SharedPreferences) {
            val legacy = context.getSharedPreferences(LEGACY_PREFS_NAME, Context.MODE_PRIVATE)
            if (legacy.all.isNotEmpty()) {
                val editor = securePrefs.edit()
                legacy.getString(KEY_TOKEN, null)?.let { editor.putString(KEY_TOKEN, it) }
                legacy.getString(KEY_USER_ID, null)?.let { editor.putString(KEY_USER_ID, it) }
                legacy.getString(KEY_USER_ROLE, null)?.let { editor.putString(KEY_USER_ROLE, it) }
                legacy.getString(KEY_USER_NAME, null)?.let { editor.putString(KEY_USER_NAME, it) }
                legacy.getString(KEY_USER_EMAIL, null)?.let { editor.putString(KEY_USER_EMAIL, it) }
                legacy.getString(KEY_PROFILE_IMAGE, null)?.let { editor.putString(KEY_PROFILE_IMAGE, it) }
                editor.commit()
            }
            deletePrefsFile(context, LEGACY_PREFS_NAME)
        }

        @SuppressLint("ApplySharedPref")
        private fun deletePrefsFile(context: Context, name: String) {
            runCatching {
                context.getSharedPreferences(name, Context.MODE_PRIVATE).edit().clear().commit()
            }
            runCatching {
                context.deleteSharedPreferences(name)
            }
        }
    }

    fun saveToken(token: String) = writeSafe { edit().putString(KEY_TOKEN, token).apply() }
    fun getToken(): String? = readSafe { getString(KEY_TOKEN, null)?.takeIf { it.isNotBlank() } }

    fun saveRefreshToken(refreshToken: String) = writeSafe { edit().putString(KEY_REFRESH_TOKEN, refreshToken).apply() }
    fun getRefreshToken(): String? = readSafe { getString(KEY_REFRESH_TOKEN, null)?.takeIf { it.isNotBlank() } }

    fun saveUserId(uid: String) = writeSafe { edit().putString(KEY_USER_ID, uid).apply() }
    fun getUserId(): String? = readSafe { getString(KEY_USER_ID, null)?.takeIf { it.isNotBlank() } }

    fun saveUserRole(role: String) = writeSafe { edit().putString(KEY_USER_ROLE, role).apply() }
    fun getUserRole(): String? = readSafe { getString(KEY_USER_ROLE, null)?.takeIf { it.isNotBlank() } }

    fun saveRoles(roles: List<String>) {
        val normalized = roles.map { it.trim().uppercase(Locale.ROOT) }.filter { it.isNotEmpty() }.toSet()
        writeSafe { edit().putStringSet(KEY_USER_ROLES, normalized).apply() }
    }

    fun getRoles(): Set<String> {
        val stored = readSafe { getStringSet(KEY_USER_ROLES, null) }
        if (!stored.isNullOrEmpty()) {
            return stored
        }
        val legacyRole = getUserRole() ?: return emptySet()
        return setOf(legacyRole.trim().uppercase(Locale.ROOT))
    }

    fun hasRoleForFlavor(flavor: String): Boolean {
        val expected = flavor.trim().uppercase(Locale.ROOT)
        return getRoles().any { it.equals(expected, ignoreCase = true) }
    }

    fun saveUserName(name: String) = writeSafe { edit().putString(KEY_USER_NAME, name).apply() }
    fun getUserName(): String? = readSafe { getString(KEY_USER_NAME, null) }

    fun saveUserEmail(email: String) = writeSafe { edit().putString(KEY_USER_EMAIL, email).apply() }
    fun getUserEmail(): String? = readSafe { getString(KEY_USER_EMAIL, null) }

    fun saveProfileImage(url: String) = writeSafe { edit().putString(KEY_PROFILE_IMAGE, url).apply() }
    fun getProfileImage(): String? = readSafe { getString(KEY_PROFILE_IMAGE, null) }

    fun saveSelectedRestaurantId(restaurantId: String) =
        writeSafe { edit().putString(KEY_SELECTED_RESTAURANT_ID, restaurantId).apply() }

    fun getSelectedRestaurantId(): String? =
        readSafe { getString(KEY_SELECTED_RESTAURANT_ID, null)?.takeIf { it.isNotBlank() } }

    fun saveSelectedCityId(cityId: String) =
        writeSafe { edit().putString(KEY_SELECTED_CITY_ID, cityId).apply() }

    fun getSelectedCityId(): String? =
        readSafe { getString(KEY_SELECTED_CITY_ID, null)?.takeIf { it.isNotBlank() } }

    @SuppressLint("ApplySharedPref")
    fun clearAll() {
        runCatching { prefs.edit().clear().commit() }
    }

    fun notifySessionExpired() {
        clearAll()
        _sessionExpiredFlow.tryEmit(Unit)
    }

    fun isLoggedIn(): Boolean = getToken() != null

    private inline fun <T> readSafe(block: SharedPreferences.() -> T?): T? {
        return try {
            prefs.block()
        } catch (_: Exception) {
            notifySessionExpired()
            null
        }
    }

    private inline fun writeSafe(block: SharedPreferences.() -> Unit) {
        try {
            prefs.block()
        } catch (_: Exception) {
            notifySessionExpired()
        }
    }

    /**
     * Non-persisted fallback used strictly when encrypted hardware-backed storage fails to initialize.
     * Never writes tokens or PII to plaintext disk storage.
     */
    private class VolatileInMemorySharedPreferences : SharedPreferences {
        private val map = ConcurrentHashMap<String, Any>()

        override fun getAll(): MutableMap<String, *> = HashMap(map)
        override fun getString(key: String?, defValue: String?): String? =
            (key?.let { map[it] } as? String) ?: defValue

        @Suppress("UNCHECKED_CAST")
        override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? {
            val existing = key?.let { map[it] } as? Set<String>
            return existing?.toMutableSet() ?: defValues
        }

        override fun getInt(key: String?, defValue: Int): Int = (key?.let { map[it] } as? Int) ?: defValue
        override fun getLong(key: String?, defValue: Long): Long = (key?.let { map[it] } as? Long) ?: defValue
        override fun getFloat(key: String?, defValue: Float): Float = (key?.let { map[it] } as? Float) ?: defValue
        override fun getBoolean(key: String?, defValue: Boolean): Boolean = (key?.let { map[it] } as? Boolean) ?: defValue
        override fun contains(key: String?): Boolean = key != null && map.containsKey(key)

        override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
            private val pending = LinkedHashMap<String, Any?>()
            private var clearRequested = false

            override fun putString(key: String?, value: String?): SharedPreferences.Editor = apply {
                if (key != null) pending[key] = value
            }

            override fun putStringSet(key: String?, values: MutableSet<String>?): SharedPreferences.Editor = apply {
                if (key != null) pending[key] = values?.toSet()
            }

            override fun putInt(key: String?, value: Int): SharedPreferences.Editor = apply {
                if (key != null) pending[key] = value
            }

            override fun putLong(key: String?, value: Long): SharedPreferences.Editor = apply {
                if (key != null) pending[key] = value
            }

            override fun putFloat(key: String?, value: Float): SharedPreferences.Editor = apply {
                if (key != null) pending[key] = value
            }

            override fun putBoolean(key: String?, value: Boolean): SharedPreferences.Editor = apply {
                if (key != null) pending[key] = value
            }

            override fun remove(key: String?): SharedPreferences.Editor = apply {
                if (key != null) pending[key] = null
            }

            override fun clear(): SharedPreferences.Editor = apply {
                clearRequested = true
                pending.clear()
            }

            override fun commit(): Boolean {
                if (clearRequested) {
                    map.clear()
                }
                for ((k, v) in pending) {
                    if (v == null) map.remove(k) else map[k] = v
                }
                return true
            }

            override fun apply() {
                commit()
            }
        }

        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}
        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}
    }
}
