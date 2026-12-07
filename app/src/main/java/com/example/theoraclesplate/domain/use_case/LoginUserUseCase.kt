package com.example.theoraclesplate.domain.use_case

import com.example.theoraclesplate.domain.repository.AuthRepository


class LoginUserUseCase(private val repository: AuthRepository) {

    suspend operator fun invoke(email: String, pass: String): Any {
        return repository.login(email, pass)
    }
}
