package com.example.theoraclesplate.model

import com.google.gson.annotations.SerializedName

data class OrderItem(
    val id: String = "",
    val foodItemId: String = "",
    val restaurantId: String = "",
    val name: String = "",
    @SerializedName("unitPrice", alternate = ["price"])
    val price: Double = 0.0,
    val lineTotal: Double = 0.0,
    val imageUrl: String = "",
    val quantity: Int = 1,
    val sellerId: String = ""
)
