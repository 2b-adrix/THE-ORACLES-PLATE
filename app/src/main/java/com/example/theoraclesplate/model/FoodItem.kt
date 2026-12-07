package com.example.theoraclesplate.model

data class FoodItem(
    var id: String = "",
    val name: String = "",
    val description: String = "",
    val price: Double = 0.0,
    val imageUrl: String = "",
    val sellerId: String = "",
    val category: String = "",
    val rating: Float = 0f,
    val reviewCount: Int = 0
)
