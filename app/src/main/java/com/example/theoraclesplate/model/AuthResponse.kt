package com.example.theoraclesplate.model

data class AuthResponse(
    val token: String = "",
    val uid: String = "",
    val email: String = "",
    val name: String = "",
    val role: String = "buyer",
    val status: String = "approved",
    val profileImage: String = ""
)
