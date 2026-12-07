package com.example.theoraclesplate.data.repository

import com.example.theoraclesplate.data.local.TokenManager
import com.example.theoraclesplate.data.remote.OracleApiService
import com.example.theoraclesplate.domain.repository.AuthRepository
import com.example.theoraclesplate.model.User
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

class AuthRepositoryImpl @Inject constructor(
    private val api: OracleApiService,
    private val tokenManager: TokenManager
) : AuthRepository {

    override fun getCurrentUser(): String? {
        return tokenManager.getUserId()
    }

    override suspend fun login(email: String, pass: String): Any {
        val response = api.login(mapOf("email" to email, "password" to pass))
        tokenManager.saveToken(response.token)
        tokenManager.saveUserId(response.uid)
        tokenManager.saveUserRole(response.role)
        tokenManager.saveUserName(response.name)
        tokenManager.saveUserEmail(response.email)
        tokenManager.saveProfileImage(response.profileImage)
        return response.uid
    }

    override suspend fun signup(email: String, pass: String, name: String, role: String): Flow<Result<Any>> = flow {
        try {
            val response = api.signup(
                mapOf(
                    "email" to email,
                    "password" to pass,
                    "name" to name,
                    "role" to role
                )
            )
            tokenManager.saveToken(response.token)
            tokenManager.saveUserId(response.uid)
            tokenManager.saveUserRole(response.role)
            tokenManager.saveUserName(response.name)
            tokenManager.saveUserEmail(response.email)
            tokenManager.saveProfileImage(response.profileImage)
            emit(Result.success(response.uid))
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }

    override suspend fun logout() {
        tokenManager.clearAll()
    }

    override suspend fun loginWithGoogle(idToken: String): Flow<Result<Any>> = flow {
        // Google sign-in can be integrated later; for now emit failure
        emit(Result.failure(UnsupportedOperationException("Google sign-in requires Firebase integration")))
    }

    override suspend fun createUser(user: User, userId: String): Void? {
        // User is created as part of signup in the backend
        return null
    }

    override suspend fun getUserRole(userId: String): String? {
        return tokenManager.getUserRole()
    }
}
