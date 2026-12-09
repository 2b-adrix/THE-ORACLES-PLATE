package com.example.theoraclesplate.data.repository

import com.example.theoraclesplate.BuildConfig
import com.example.theoraclesplate.data.local.TokenManager
import com.example.theoraclesplate.data.remote.OracleApiService
import com.example.theoraclesplate.domain.repository.AuthRepository
import com.example.theoraclesplate.model.User
import com.example.theoraclesplate.notifications.PushNotificationManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import javax.inject.Inject

class AuthRepositoryImpl @Inject constructor(
    private val api: OracleApiService,
    private val tokenManager: TokenManager,
    private val pushNotificationManager: PushNotificationManager
) : AuthRepository {

    companion object {
        const val PENDING_APPROVAL_RESULT = "PENDING_APPROVAL"
    }

    override fun getCurrentUser(): String? {
        return tokenManager.getUserId()
    }

    override suspend fun login(email: String, pass: String): Any = withContext(Dispatchers.IO) {
        val response = api.loginV1(
            mapOf(
                "email" to email.trim(),
                "password" to pass,
                "role" to BuildConfig.FLAVOR
            )
        )
        val accessToken = response.effectiveAccessToken()
        if (accessToken.isBlank()) {
            throw IllegalStateException("Missing access token in login response")
        }
        tokenManager.saveToken(accessToken)
        if (response.refreshToken.isNotBlank()) {
            tokenManager.saveRefreshToken(response.refreshToken)
        }
        tokenManager.saveUserId(response.uid)
        tokenManager.saveUserRole(response.role)
        val rolesToSave = response.roles.ifEmpty { listOf(response.role) }
        tokenManager.saveRoles(rolesToSave)
        tokenManager.saveUserName(response.name)
        tokenManager.saveUserEmail(response.email)
        tokenManager.saveProfileImage(response.profileImage)
        pushNotificationManager.syncCurrentTokenIfLoggedIn()
        return@withContext response.uid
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
            val isPending = response.status.equals("pending", ignoreCase = true) || accessToken.isBlank()
            if (isPending) {
                emit(Result.success(PENDING_APPROVAL_RESULT))
            } else {
                tokenManager.saveToken(accessToken)
                if (response.refreshToken.isNotBlank()) {
                    tokenManager.saveRefreshToken(response.refreshToken)
                }
                tokenManager.saveUserId(response.uid)
                tokenManager.saveUserRole(response.role)
                val rolesToSave = response.roles.ifEmpty { listOf(response.role) }
                tokenManager.saveRoles(rolesToSave)
                tokenManager.saveUserName(response.name)
                tokenManager.saveUserEmail(response.email)
                tokenManager.saveProfileImage(response.profileImage)
                pushNotificationManager.syncCurrentTokenIfLoggedIn()
                emit(Result.success(response.uid))
            }
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }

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
            val response = withContext(Dispatchers.IO) {
                api.loginWithGoogleV1(
                    mapOf(
                        "idToken" to idToken,
                        "role" to BuildConfig.FLAVOR
                    )
                )
            }
            val accessToken = response.effectiveAccessToken()
            if (accessToken.isBlank()) {
                emit(Result.failure(IllegalStateException("Missing access token in Google login response")))
                return@flow
            }
            tokenManager.saveToken(accessToken)
            if (response.refreshToken.isNotBlank()) {
                tokenManager.saveRefreshToken(response.refreshToken)
            }
            tokenManager.saveUserId(response.uid)
            tokenManager.saveUserRole(response.role)
            val rolesToSave = response.roles.ifEmpty { listOf(response.role) }
            tokenManager.saveRoles(rolesToSave)
            tokenManager.saveUserName(response.name)
            tokenManager.saveUserEmail(response.email)
            tokenManager.saveProfileImage(response.profileImage)
            pushNotificationManager.syncCurrentTokenIfLoggedIn()
            emit(Result.success(response.uid))
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }

    override suspend fun createUser(user: User, userId: String): Void? {
        return null
    }

    override suspend fun getUserRole(userId: String): String? {
        return tokenManager.getUserRole()
    }
}
