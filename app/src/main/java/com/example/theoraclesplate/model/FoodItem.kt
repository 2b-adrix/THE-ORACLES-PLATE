package com.example.theoraclesplate.model

data class FoodItem(
    var id: String = "",
    val restaurantId: String = "",
    val restaurantName: String = "",
    val categoryId: String? = null,
    val name: String = "",
    val description: String = "",
    val price: Double = 0.0,
    val imageUrl: String = "",
    val sellerId: String = "",
    val category: String = "",
    val isVeg: Boolean = true,
    val isAvailable: Boolean = true,
    val rating: Float = 0f,
    val reviewCount: Int = 0
)
