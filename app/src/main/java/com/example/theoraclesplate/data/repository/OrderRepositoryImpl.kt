package com.example.theoraclesplate.data.repository

import com.example.theoraclesplate.data.local.TokenManager
import com.example.theoraclesplate.domain.repository.OrderRepository
import com.example.theoraclesplate.model.Order
import com.example.theoraclesplate.model.PlaceOrderRequest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

class OrderRepositoryImpl @Inject constructor(
    private val platformV1Repository: PlatformV1Repository,
    private val tokenManager: TokenManager
) : OrderRepository {

    override fun getOrdersForSeller(sellerId: String): Flow<List<Order>> = flow {
        val currentUserId = tokenManager.getUserId()
        val restaurantFilter = if (sellerId.isBlank() || sellerId == currentUserId) {
            tokenManager.getSelectedRestaurantId()
        } else {
            sellerId
        }
        emit(platformV1Repository.getSellerOrders(restaurantId = restaurantFilter))
    }

    override suspend fun updateOrderStatus(orderId: String, newStatus: String): Void? {
        when (newStatus.trim().uppercase(Locale.ROOT).replace(" ", "_")) {
            "ACCEPTED" -> platformV1Repository.sellerAcceptOrder(orderId)
            "REJECTED" -> platformV1Repository.sellerRejectOrder(orderId, "Rejected by seller")
            "PREPARING" -> platformV1Repository.sellerMarkPreparing(orderId)
            "READY", "READY_FOR_PICKUP" -> platformV1Repository.sellerMarkReady(orderId)
            "PICKED_UP", "OUT_FOR_DELIVERY" -> platformV1Repository.confirmPickup(orderId)
            "DELIVERED", "COMPLETED" -> throw IllegalArgumentException(
                "Customer delivery OTP is required to complete delivery"
            )
            "CANCELLED" -> platformV1Repository.cancelOrder(orderId)
            else -> throw IllegalArgumentException("Unsupported order status transition: $newStatus")
        }
        return null
    }

    override suspend fun placeOrder(order: Order): Void? {
        val key = order.orderId.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
        platformV1Repository.placeOrder(
            idempotencyKey = key,
            request = PlaceOrderRequest(
                addressLine = order.address.takeIf { it.isNotBlank() },
                cityId = order.cityId ?: tokenManager.getSelectedCityId(),
                deliveryLat = order.deliveryLat,
                deliveryLng = order.deliveryLng,
                paymentMethod = order.paymentMethod.ifBlank { "COD" }
            )
        )
        return null
    }
}
