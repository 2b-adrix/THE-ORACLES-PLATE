package com.example.theoraclesplate

import android.content.SharedPreferences
import com.example.theoraclesplate.data.local.TokenManager
import com.example.theoraclesplate.data.remote.TokenAuthenticator
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.*
import org.junit.Test
import java.net.InetAddress
import java.net.ServerSocket
import java.security.GeneralSecurityException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread

class TokenManagerSecurityTest {

    @Test
    fun `stores and retrieves tokens and roles cleanly when encrypted storage succeeds`() {
        val prefs = InMemoryPrefs()
        val tokenManager = TokenManager(prefsFactory = { prefs })

        assertTrue(tokenManager.isEncryptedStorageActive)
        assertFalse(tokenManager.isLoggedIn())

        tokenManager.saveToken("access-jwt-1")
        tokenManager.saveRefreshToken("refresh-opaque-1")
        tokenManager.saveUserId("user-123")
        tokenManager.saveRoles(listOf("buyer", "seller"))

        assertTrue(tokenManager.isLoggedIn())
        assertEquals("access-jwt-1", tokenManager.getToken())
        assertEquals("refresh-opaque-1", tokenManager.getRefreshToken())
        assertEquals("user-123", tokenManager.getUserId())
        assertTrue(tokenManager.hasRoleForFlavor("BUYER"))
        assertTrue(tokenManager.hasRoleForFlavor("SELLER"))
        assertFalse(tokenManager.hasRoleForFlavor("ADMIN"))
    }

    @Test
    fun `encryption failure wipes corrupted storage and recovers with empty encrypted store requiring reauth`() = runBlocking {
        val attempts = AtomicInteger(0)
        var wiped = false
        val freshPrefs = InMemoryPrefs()

        val tokenManager = TokenManager(
            prefsFactory = {
                if (attempts.incrementAndGet() == 1) {
                    throw GeneralSecurityException("Keystore AEADBadTagException")
                }
                freshPrefs
            },
            wipeCorruptedStorage = { wiped = true }
        )

        assertTrue(wiped)
        assertEquals(2, attempts.get())
        assertTrue(tokenManager.isEncryptedStorageActive)
        assertFalse(tokenManager.isLoggedIn())
        assertNull(tokenManager.getToken())
        tokenManager.sessionExpiredFlow.first()
    }

    @Test
    fun `persistent encryption failure never writes plaintext disk prefs and uses volatile memory while invalidating session`() = runBlocking {
        var wiped = false
        val tokenManager = TokenManager(
            prefsFactory = { throw GeneralSecurityException("Hardware keystore unavailable") },
            wipeCorruptedStorage = { wiped = true }
        )

        assertTrue(wiped)
        assertFalse(tokenManager.isEncryptedStorageActive)
        assertFalse(tokenManager.isLoggedIn())
        tokenManager.sessionExpiredFlow.first()

        // In-memory storage still functions within current process without disk persistence
        tokenManager.saveToken("ephemeral-token")
        assertEquals("ephemeral-token", tokenManager.getToken())
        tokenManager.clearAll()
        assertFalse(tokenManager.isLoggedIn())
    }

    @Test
    fun `runtime decryption exception invalidates local session and clears credentials`() {
        val failingPrefs = mockk<SharedPreferences>(relaxed = true)
        val editor = mockk<SharedPreferences.Editor>(relaxed = true)
        every { failingPrefs.edit() } returns editor
        every { editor.clear() } returns editor
        every { editor.commit() } returns true
        every { failingPrefs.getString("jwt_token", null) } throws GeneralSecurityException("Decryption failed")

        val tokenManager = TokenManager(prefsFactory = { failingPrefs })

        assertNull(tokenManager.getToken())
        verify { editor.clear() }
    }

    @Test
    fun `authenticator rotates refresh token on 401 and invalidates session on refresh failure`() {
        val server = ServerSocket(0, 5, InetAddress.getByName("127.0.0.1"))
        val refreshMode = AtomicInteger(0) // 0 = success rotation, 1 = 401 rejected
        val serverThread = thread(isDaemon = true) {
            while (!server.isClosed) {
                runCatching {
                    server.accept().use { socket ->
                        val reader = socket.getInputStream().bufferedReader()
                        var line = reader.readLine()
                        while (!line.isNullOrEmpty()) {
                            line = reader.readLine()
                        }
                        val (status, json) = if (refreshMode.get() == 0) {
                            "200 OK" to """{"accessToken":"new-access-2","refreshToken":"new-refresh-2","roles":["BUYER"]}"""
                        } else {
                            "401 Unauthorized" to """{"error":"INVALID_REFRESH_TOKEN"}"""
                        }
                        val response = "HTTP/1.1 $status\r\n" +
                            "Content-Type: application/json\r\n" +
                            "Content-Length: ${json.toByteArray().size}\r\n" +
                            "Connection: close\r\n\r\n$json"
                        socket.getOutputStream().write(response.toByteArray())
                        socket.getOutputStream().flush()
                    }
                }
            }
        }

        try {
            val baseUrl = "http://127.0.0.1:${server.localPort}/"
            val tokenManager = TokenManager(prefsFactory = { InMemoryPrefs() })
            tokenManager.saveToken("expired-access-1")
            tokenManager.saveRefreshToken("old-refresh-1")

            val authenticator = TokenAuthenticator(tokenManager, baseUrl)

            val failedRequest = Request.Builder()
                .url("${baseUrl}api/v1/orders/my")
                .header("Authorization", "Bearer expired-access-1")
                .build()
            val unauthorizedResponse = Response.Builder()
                .request(failedRequest)
                .protocol(Protocol.HTTP_1_1)
                .code(401)
                .message("Unauthorized")
                .body("".toResponseBody(null))
                .build()

            val retried = authenticator.authenticate(null, unauthorizedResponse)
            assertNotNull(retried)
            assertEquals("Bearer new-access-2", retried?.header("Authorization"))
            assertEquals("new-access-2", tokenManager.getToken())
            assertEquals("new-refresh-2", tokenManager.getRefreshToken())

            // Simulate revoked/reused refresh token -> must clear local session
            refreshMode.set(1)
            val failedRequest2 = Request.Builder()
                .url("${baseUrl}api/v1/orders/my")
                .header("Authorization", "Bearer new-access-2")
                .build()
            val unauthorizedResponse2 = Response.Builder()
                .request(failedRequest2)
                .protocol(Protocol.HTTP_1_1)
                .code(401)
                .message("Unauthorized")
                .body("".toResponseBody(null))
                .build()

            val retried2 = authenticator.authenticate(null, unauthorizedResponse2)
            assertNull(retried2)
            assertFalse(tokenManager.isLoggedIn())
            assertNull(tokenManager.getToken())
            assertNull(tokenManager.getRefreshToken())
        } finally {
            server.close()
            serverThread.interrupt()
        }
    }

    private class InMemoryPrefs : SharedPreferences {
        private val data = ConcurrentHashMap<String, Any>()

        override fun getAll(): MutableMap<String, *> = HashMap(data)
        override fun getString(key: String?, defValue: String?): String? =
            (key?.let { data[it] } as? String) ?: defValue

        @Suppress("UNCHECKED_CAST")
        override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
            (key?.let { data[it] } as? Set<String>)?.toMutableSet() ?: defValues

        override fun getInt(key: String?, defValue: Int): Int = (key?.let { data[it] } as? Int) ?: defValue
        override fun getLong(key: String?, defValue: Long): Long = (key?.let { data[it] } as? Long) ?: defValue
        override fun getFloat(key: String?, defValue: Float): Float = (key?.let { data[it] } as? Float) ?: defValue
        override fun getBoolean(key: String?, defValue: Boolean): Boolean = (key?.let { data[it] } as? Boolean) ?: defValue
        override fun contains(key: String?): Boolean = key != null && data.containsKey(key)

        override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
            private val pending = LinkedHashMap<String, Any?>()
            private var clear = false
            override fun putString(key: String?, value: String?) = apply { if (key != null) pending[key] = value }
            override fun putStringSet(key: String?, values: MutableSet<String>?) = apply { if (key != null) pending[key] = values?.toSet() }
            override fun putInt(key: String?, value: Int) = apply { if (key != null) pending[key] = value }
            override fun putLong(key: String?, value: Long) = apply { if (key != null) pending[key] = value }
            override fun putFloat(key: String?, value: Float) = apply { if (key != null) pending[key] = value }
            override fun putBoolean(key: String?, value: Boolean) = apply { if (key != null) pending[key] = value }
            override fun remove(key: String?) = apply { if (key != null) pending[key] = null }
            override fun clear() = apply { clear = true; pending.clear() }
            override fun commit(): Boolean {
                if (clear) data.clear()
                pending.forEach { (k, v) -> if (v == null) data.remove(k) else data[k] = v }
                return true
            }
            override fun apply() { commit() }
        }

        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}
        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}
    }
}
