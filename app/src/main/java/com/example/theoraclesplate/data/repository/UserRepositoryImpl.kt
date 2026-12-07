package com.example.theoraclesplate.data.repository

import com.example.theoraclesplate.data.remote.OracleApiService
import com.example.theoraclesplate.domain.repository.UserRepository
import com.example.theoraclesplate.model.User
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

class UserRepositoryImpl @Inject constructor(
    private val api: OracleApiService
) : UserRepository {

    override fun getAllUsers(): Flow<List<User>> = flow {
        try {
            emit(api.getAllUsers())
        } catch (e: Exception) {
            emit(emptyList())
        }
    }
}
