package com.example.theoraclesplate.data.repository

import com.example.theoraclesplate.domain.repository.DeliveryRepository
import com.example.theoraclesplate.model.DeliveryAssignmentDto
import com.example.theoraclesplate.model.Order
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

class DeliveryRepositoryImpl @Inject constructor(
    private val platformV1Repository: PlatformV1Repository
) : DeliveryRepository {

    override fun getReadyForPickupOrders(): Flow<List<Order>> = flow {
        emit(platformV1Repository.getDeliveryOffers().map { it.toOrder() })
    }

    override fun getOutForDeliveryOrders(): Flow<List<Order>> = flow {
        emit(platformV1Repository.getActiveAssignments().map { it.toOrder() })
    }

    override fun getDeliveredOrders(): Flow<List<Order>> = flow {
        emit(platformV1Repository.getAssignmentHistory().map { it.toOrder() })
    }

    override suspend fun acceptOrder(order: Order) {
        val targetAssignmentId = platformV1Repository.getDeliveryOffers()
            .firstOrNull { it.orderId == order.orderId || it.id == order.orderId }
            ?.id
            ?: order.orderId
        platformV1Repository.acceptAssignment(targetAssignmentId)
    }

    private fun DeliveryAssignmentDto.toOrder(): Order = Order(
        orderId = orderId,
        orderNumber = orderNumber.orEmpty(),
        restaurantId = restaurantId,
        restaurantName = restaurantName,
        userName = buyerName,
        items = items,
        totalAmount = orderTotal,
        address = deliveryAddress,
        deliveryLat = deliveryLat,
        deliveryLng = deliveryLng,
        pickupLat = pickupLat,
        pickupLng = pickupLng,
        status = orderStatus.ifBlank { status },
        paymentMethod = paymentMethod
    )
}
