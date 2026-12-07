package com.example.theoraclesplate.domain.repository

import com.example.theoraclesplate.model.User


import kotlinx.coroutines.flow.Flow

interface AuthRepository {

    fun getCurrentUser(): String?

    suspend fun login(email: String, pass: String): Any

    suspend fun signup(email: String, pass: String, name: String, role: String): Flow<Result<Any>> // Added role

    suspend fun logout()

    suspend fun loginWithGoogle(idToken: String): Flow<Result<Any>>

    suspend fun createUser(user: User, userId: String): Void?

    suspend fun getUserRole(userId: String): String?
}
