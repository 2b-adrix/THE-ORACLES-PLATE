package com.example.theoraclesplate.data.local

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TokenManager @Inject constructor(
    @ApplicationContext context: Context
) {
    private val prefs: SharedPreferences = createEncryptedPrefs(context)

    private val _sessionExpiredFlow = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val sessionExpiredFlow = _sessionExpiredFlow.asSharedFlow()

    companion object {
        private const val ENCRYPTED_PREFS_NAME = "oracle_secure_prefs"
        private const val LEGACY_PREFS_NAME = "oracle_prefs"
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
    }

    @Suppress("DEPRECATION")
    private fun createEncryptedPrefs(context: Context): SharedPreferences {
        return try {
            val masterKey = MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            val securePrefs = EncryptedSharedPreferences.create(
                context,
                ENCRYPTED_PREFS_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
            // Migrate any legacy unencrypted preferences once and wipe legacy storage
            val legacy = context.getSharedPreferences(LEGACY_PREFS_NAME, Context.MODE_PRIVATE)
            if (legacy.all.isNotEmpty()) {
                val editor = securePrefs.edit()
                legacy.getString(KEY_TOKEN, null)?.let { editor.putString(KEY_TOKEN, it) }
                legacy.getString(KEY_USER_ID, null)?.let { editor.putString(KEY_USER_ID, it) }
                legacy.getString(KEY_USER_ROLE, null)?.let { editor.putString(KEY_USER_ROLE, it) }
                legacy.getString(KEY_USER_NAME, null)?.let { editor.putString(KEY_USER_NAME, it) }
                legacy.getString(KEY_USER_EMAIL, null)?.let { editor.putString(KEY_USER_EMAIL, it) }
                legacy.getString(KEY_PROFILE_IMAGE, null)?.let { editor.putString(KEY_PROFILE_IMAGE, it) }
                editor.apply()
                legacy.edit().clear().apply()
            }
            securePrefs
        } catch (_: Exception) {
            // Fallback only for JVM/test environments where AndroidKeyStore is unavailable
            context.getSharedPreferences(ENCRYPTED_PREFS_NAME, Context.MODE_PRIVATE)
        }
    }

    fun saveToken(token: String) = prefs.edit().putString(KEY_TOKEN, token).apply()
    fun getToken(): String? = prefs.getString(KEY_TOKEN, null)?.takeIf { it.isNotBlank() }

    fun saveRefreshToken(refreshToken: String) = prefs.edit().putString(KEY_REFRESH_TOKEN, refreshToken).apply()
    fun getRefreshToken(): String? = prefs.getString(KEY_REFRESH_TOKEN, null)?.takeIf { it.isNotBlank() }

    fun saveUserId(uid: String) = prefs.edit().putString(KEY_USER_ID, uid).apply()
    fun getUserId(): String? = prefs.getString(KEY_USER_ID, null)?.takeIf { it.isNotBlank() }

    fun saveUserRole(role: String) = prefs.edit().putString(KEY_USER_ROLE, role).apply()
    fun getUserRole(): String? = prefs.getString(KEY_USER_ROLE, null)?.takeIf { it.isNotBlank() }

    fun saveRoles(roles: List<String>) {
        val normalized = roles.map { it.trim().uppercase(Locale.ROOT) }.filter { it.isNotEmpty() }.toSet()
        prefs.edit().putStringSet(KEY_USER_ROLES, normalized).apply()
    }

    fun getRoles(): Set<String> {
        val stored = prefs.getStringSet(KEY_USER_ROLES, null)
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

    fun saveUserName(name: String) = prefs.edit().putString(KEY_USER_NAME, name).apply()
    fun getUserName(): String? = prefs.getString(KEY_USER_NAME, null)

    fun saveUserEmail(email: String) = prefs.edit().putString(KEY_USER_EMAIL, email).apply()
    fun getUserEmail(): String? = prefs.getString(KEY_USER_EMAIL, null)

    fun saveProfileImage(url: String) = prefs.edit().putString(KEY_PROFILE_IMAGE, url).apply()
    fun getProfileImage(): String? = prefs.getString(KEY_PROFILE_IMAGE, null)

    fun saveSelectedRestaurantId(restaurantId: String) =
        prefs.edit().putString(KEY_SELECTED_RESTAURANT_ID, restaurantId).apply()
    fun getSelectedRestaurantId(): String? =
        prefs.getString(KEY_SELECTED_RESTAURANT_ID, null)?.takeIf { it.isNotBlank() }

    fun saveSelectedCityId(cityId: String) =
        prefs.edit().putString(KEY_SELECTED_CITY_ID, cityId).apply()
    fun getSelectedCityId(): String? =
        prefs.getString(KEY_SELECTED_CITY_ID, null)?.takeIf { it.isNotBlank() }

    fun clearAll() = prefs.edit().clear().apply()

    fun notifySessionExpired() {
        clearAll()
        _sessionExpiredFlow.tryEmit(Unit)
    }

    fun isLoggedIn(): Boolean = getToken() != null
}
