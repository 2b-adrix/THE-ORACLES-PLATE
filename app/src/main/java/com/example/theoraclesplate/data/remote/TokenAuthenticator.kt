package com.example.theoraclesplate.data.remote

import androidx.annotation.VisibleForTesting
import com.example.theoraclesplate.BuildConfig
import com.example.theoraclesplate.data.local.TokenManager
import com.example.theoraclesplate.model.AuthResponse
import com.google.gson.Gson
import okhttp3.Authenticator
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.Route
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TokenAuthenticator @VisibleForTesting internal constructor(
    private val tokenManager: TokenManager,
    private val baseUrl: String
) : Authenticator {

    @Inject
    constructor(tokenManager: TokenManager) : this(tokenManager, BuildConfig.API_BASE_URL)

    private val refreshClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val gson = Gson()

    override fun authenticate(route: Route?, response: Response): Request? {
        val path = response.request.url.encodedPath
        if (path.endsWith("/auth/login") || path.endsWith("/auth/register")
            || path.endsWith("/auth/signup") || path.endsWith("/auth/refresh")
        ) {
            return null
        }

        if (responseCount(response) >= 2) {
            tokenManager.notifySessionExpired()
            return null
        }

        val requestToken = response.request.header("Authorization")?.removePrefix("Bearer ")?.trim()

        synchronized(this) {
            val currentToken = tokenManager.getToken()
            // Another thread already refreshed the token while we waited
            if (!currentToken.isNullOrBlank() && currentToken != requestToken) {
                return response.request.newBuilder()
                    .header("Authorization", "Bearer $currentToken")
                    .build()
            }

            val refreshToken = tokenManager.getRefreshToken()
            if (refreshToken.isNullOrBlank()) {
                tokenManager.notifySessionExpired()
                return null
            }

            val refreshUrl = baseUrl.trimEnd('/') + "/api/v1/auth/refresh"
            val jsonPayload = gson.toJson(mapOf("refreshToken" to refreshToken))
            val refreshRequest = Request.Builder()
                .url(refreshUrl)
                .post(jsonPayload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()

            return try {
                refreshClient.newCall(refreshRequest).execute().use { refreshResp ->
                    if (!refreshResp.isSuccessful) {
                        tokenManager.notifySessionExpired()
                        return null
                    }
                    val bodyStr = refreshResp.body?.string() ?: run {
                        tokenManager.notifySessionExpired()
                        return null
                    }
                    val auth = gson.fromJson(bodyStr, AuthResponse::class.java)
                    val newAccess = auth.effectiveAccessToken()
                    if (newAccess.isBlank()) {
                        tokenManager.notifySessionExpired()
                        return null
                    }
                    tokenManager.saveToken(newAccess)
                    val newRefresh = auth.safeRefreshToken()
                    if (newRefresh.isNotBlank()) {
                        tokenManager.saveRefreshToken(newRefresh)
                    }
                    val refreshedRoles = auth.safeRoles()
                    if (refreshedRoles.isNotEmpty()) {
                        tokenManager.saveRoles(refreshedRoles)
                    }
                    response.request.newBuilder()
                        .header("Authorization", "Bearer $newAccess")
                        .build()
                }
            } catch (_: Exception) {
                tokenManager.notifySessionExpired()
                null
            }
        }
    }

    private fun responseCount(response: Response): Int {
        var count = 1
        var prior = response.priorResponse
        while (prior != null) {
            count++
            prior = prior.priorResponse
        }
        return count
    }
}
