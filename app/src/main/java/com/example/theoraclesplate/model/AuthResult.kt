package com.example.theoraclesplate.model

data class AuthResult(val user: AppUser?)
data class AppUser(val uid: String, val email: String?)
