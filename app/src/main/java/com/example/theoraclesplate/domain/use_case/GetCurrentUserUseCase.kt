package com.example.theoraclesplate.domain.use_case

import com.example.theoraclesplate.domain.repository.AuthRepository


class GetCurrentUserUseCase(private val repository: AuthRepository) {

    operator fun invoke(): String? {
        return repository.getCurrentUser()
    }
}
