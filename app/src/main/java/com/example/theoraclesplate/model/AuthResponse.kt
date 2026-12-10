package com.example.theoraclesplate.model

import com.google.gson.annotations.SerializedName

data class AuthResponse(
    val token: String? = "",
    val accessToken: String? = "",
    val refreshToken: String? = "",
    @SerializedName("uid", alternate = ["id"])
    val uid: String? = "",
    val email: String? = "",
    val name: String? = "",
    val role: String? = "buyer",
    val status: String? = "approved",
    val profileImage: String? = "",
    val roles: List<String>? = emptyList(),
    val user: User? = null
) {
    fun effectiveAccessToken(): String = accessToken.orEmpty().ifBlank { token.orEmpty() }
    fun safeRefreshToken(): String = refreshToken.orEmpty()
    fun safeUid(): String = uid.orEmpty().ifBlank { user?.uid.orEmpty() }
    fun safeEmail(): String = email.orEmpty().ifBlank { user?.email.orEmpty() }
    fun safeName(): String = name.orEmpty().ifBlank { user?.name.orEmpty() }
    fun safeRole(): String = role.orEmpty().ifBlank { user?.role.orEmpty().ifBlank { "buyer" } }
    fun safeStatus(): String = status.orEmpty().ifBlank { user?.status.orEmpty().ifBlank { "approved" } }
    fun safeProfileImage(): String = profileImage.orEmpty().ifBlank { user?.profileImage.orEmpty() }
    fun safeRoles(): List<String> = roles.orEmpty().filter { it.isNotBlank() }
}
