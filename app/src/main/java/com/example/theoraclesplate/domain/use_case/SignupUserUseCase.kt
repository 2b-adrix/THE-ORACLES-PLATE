package com.example.theoraclesplate.domain.use_case

import com.example.theoraclesplate.domain.repository.AuthRepository

import kotlinx.coroutines.flow.Flow

class SignupUserUseCase(private val repository: AuthRepository) {

    suspend operator fun invoke(email: String, pass: String, name: String, role: String): Flow<Result<Any>> {
        return repository.signup(email, pass, name, role)
    }
}
