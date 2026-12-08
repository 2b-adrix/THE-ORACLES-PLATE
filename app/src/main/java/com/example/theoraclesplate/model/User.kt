package com.example.theoraclesplate.model

import com.google.gson.annotations.SerializedName

data class UserRoleDto(
    val role: String = "",
    val approvalStatus: String = "APPROVED"
)

data class User(
    @SerializedName("uid", alternate = ["id"])
    var uid: String = "",
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val role: String = "buyer",   // buyer, seller, delivery, admin
    val profileImage: String = "",
    val status: String = "approved", // pending, approved, rejected
    val accountStatus: String = "ACTIVE",
    val roles: List<UserRoleDto> = emptyList()
)
