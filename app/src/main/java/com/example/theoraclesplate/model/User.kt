package com.example.theoraclesplate.model

data class User(
    var uid: String = "",
    val name: String = "",
    val email: String = "",
    val role: String = "buyer",   // buyer, seller, delivery, admin
    val profileImage: String = "",
    val status: String = "approved" // pending, approved, rejected
)
