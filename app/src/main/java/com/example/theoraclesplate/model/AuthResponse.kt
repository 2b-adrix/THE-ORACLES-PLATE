package com.example.theoraclesplate.model

import com.google.gson.annotations.SerializedName

data class AuthResponse(
    val token: String = "",
    val accessToken: String = "",
    val refreshToken: String = "",
    @SerializedName("uid", alternate = ["id"])
    val uid: String = "",
    val email: String = "",
    val name: String = "",
    val role: String = "buyer",
    val status: String = "approved",
    val profileImage: String = "",
    val roles: List<String> = emptyList(),
    val user: User? = null
) {
    fun effectiveAccessToken(): String = accessToken.ifBlank { token }
}
