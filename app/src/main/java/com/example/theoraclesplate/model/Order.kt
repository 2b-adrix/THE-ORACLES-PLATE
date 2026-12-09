package com.example.theoraclesplate.model

import com.google.gson.annotations.SerializedName

data class Order(
    @SerializedName("id", alternate = ["orderId"])
    val orderId: String = "",
    val orderNumber: String = "",
    val userId: String = "",
    val userName: String = "",
    val restaurantId: String? = null,
    val restaurantName: String = "",
    val cityId: String? = null,
    val items: List<OrderItem> = emptyList(),
    val itemSubtotal: Double = 0.0,
    val taxAmount: Double = 0.0,
    val discountAmount: Double = 0.0,
    val deliveryFee: Double = 0.0,
    val totalAmount: Double = 0.0,
    val address: String = "",
    val deliveryLat: Double? = null,
    val deliveryLng: Double? = null,
    val pickupLat: Double? = null,
    val pickupLng: Double? = null,
    val paymentMethod: String = "COD",
    val paymentStatus: String = "PENDING",
    val codCollectionStatus: String? = null,
    val status: String = "AWAITING_SELLER",
    val timestamp: Long = 0,
    val placedAt: String? = null,
    val deliveredAt: String? = null,
    val deliveryPersonId: String? = null,
    val deliveryPersonName: String? = null,
    val estimatedPrepMinutes: Int? = null,
    val rejectionReason: String? = null,
    val dispatchAlert: Boolean = false,
    val timeline: List<OrderStatusHistoryDto> = emptyList(),
    val deliveryOtp: String? = null
)
