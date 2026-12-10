package com.example.theoraclesplate.data.repository

import com.example.theoraclesplate.BuildConfig
import com.example.theoraclesplate.data.local.TokenManager
import com.example.theoraclesplate.data.remote.OracleApiService
import com.example.theoraclesplate.domain.repository.AuthRepository
import com.example.theoraclesplate.model.ApiErrorResponse
import com.example.theoraclesplate.model.AuthResponse
import com.example.theoraclesplate.model.User
import com.example.theoraclesplate.notifications.PushNotificationManager
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import javax.inject.Inject

class AuthRepositoryImpl @Inject constructor(
    private val api: OracleApiService,
    private val tokenManager: TokenManager,
    private val pushNotificationManager: PushNotificationManager
) : AuthRepository {

    companion object {
        const val PENDING_APPROVAL_RESULT = "PENDING_APPROVAL"
    }

    private val gson = Gson()

    override fun getCurrentUser(): String? {
        return tokenManager.getUserId()
    }

    override suspend fun login(email: String, pass: String): Any = withContext(Dispatchers.IO) {
        try {
            val response = api.loginV1(
                mapOf(
                    "email" to email.trim(),
                    "password" to pass,
                    "role" to BuildConfig.FLAVOR
                )
            )
            val uid = persistSession(response)
            return@withContext uid
        } catch (e: Exception) {
            throw IllegalStateException(extractErrorMessage(e, "Login failed"), e)
        }
    }

    override suspend fun signup(email: String, pass: String, name: String, role: String): Flow<Result<Any>> = flow {
        try {
            val response = api.registerV1(
                mapOf(
                    "email" to email.trim(),
                    "password" to pass,
                    "name" to name.trim(),
                    "role" to role
                )
            )
            val accessToken = response.effectiveAccessToken()
            val isPending = response.safeStatus().equals("pending", ignoreCase = true) || accessToken.isBlank()
            if (isPending) {
                emit(Result.success(PENDING_APPROVAL_RESULT))
            } else {
                val uid = persistSession(response)
                emit(Result.success(uid))
            }
        } catch (e: Exception) {
            emit(Result.failure(IllegalStateException(extractErrorMessage(e, "Signup failed"), e)))
        }
    }.flowOn(Dispatchers.IO)

    override suspend fun logout() {
        try {
            pushNotificationManager.unregisterCurrentToken()
            val refresh = tokenManager.getRefreshToken() ?: ""
            api.logoutV1(mapOf("refreshToken" to refresh))
        } catch (_: Exception) {
            // Always clear local credentials even if network call fails
        } finally {
            tokenManager.clearAll()
        }
    }

    override suspend fun loginWithGoogle(idToken: String): Flow<Result<Any>> = flow {
        try {
            val response = api.loginWithGoogleV1(
                mapOf(
                    "idToken" to idToken,
                    "role" to BuildConfig.FLAVOR
                )
            )
            val uid = persistSession(response)
            emit(Result.success(uid))
        } catch (e: Exception) {
            emit(Result.failure(IllegalStateException(extractErrorMessage(e, "Google Sign-In failed"), e)))
        }
    }.flowOn(Dispatchers.IO)

    override suspend fun createUser(user: User, userId: String): Void? {
        return null
    }

    override suspend fun getUserRole(userId: String): String? {
        return tokenManager.getUserRole()
    }

    private fun persistSession(response: AuthResponse): String {
        val accessToken = response.effectiveAccessToken()
        if (accessToken.isBlank()) {
            throw IllegalStateException("Missing access token in authentication response")
        }
        tokenManager.saveToken(accessToken)
        val refreshToken = response.safeRefreshToken()
        if (refreshToken.isNotBlank()) {
            tokenManager.saveRefreshToken(refreshToken)
        }
        val uid = response.safeUid()
        val role = response.safeRole()
        val rolesToSave = response.safeRoles().ifEmpty { listOf(role) }
        tokenManager.saveUserId(uid)
        tokenManager.saveUserRole(role)
        tokenManager.saveRoles(rolesToSave)
        tokenManager.saveUserName(response.safeName())
        tokenManager.saveUserEmail(response.safeEmail())
        tokenManager.saveProfileImage(response.safeProfileImage())
        pushNotificationManager.syncCurrentTokenIfLoggedIn()
        return uid
    }

    private fun extractErrorMessage(throwable: Throwable, fallback: String): String {
        if (throwable is HttpException) {
            val raw = runCatching { throwable.response()?.errorBody()?.string() }.getOrNull()
            if (!raw.isNullOrBlank()) {
                val parsed = runCatching { gson.fromJson(raw, ApiErrorResponse::class.java) }.getOrNull()
                val msg = parsed?.message
                if (!msg.isNullOrBlank()) {
                    return msg
                }
            }
            return "$fallback (HTTP ${throwable.code()})"
        }
        return throwable.message?.takeIf { it.isNotBlank() } ?: fallback
    }
}
