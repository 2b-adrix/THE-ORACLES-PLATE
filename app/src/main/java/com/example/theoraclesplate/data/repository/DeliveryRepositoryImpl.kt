package com.example.theoraclesplate.data.repository

import com.example.theoraclesplate.data.local.TokenManager
import com.example.theoraclesplate.data.remote.OracleApiService
import com.example.theoraclesplate.domain.repository.DeliveryRepository
import com.example.theoraclesplate.model.Order
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

class DeliveryRepositoryImpl @Inject constructor(
    private val api: OracleApiService,
    private val tokenManager: TokenManager
) : DeliveryRepository {

    override fun getReadyForPickupOrders(): Flow<List<Order>> = flow {
        try {
            emit(api.getOrdersByStatus("Ready for Pickup"))
        } catch (e: Exception) {
            emit(emptyList())
        }
    }

    override fun getOutForDeliveryOrders(): Flow<List<Order>> = flow {
        try {
            val driverId = tokenManager.getUserId() ?: return@flow
            emit(api.getOrdersByDriver(driverId).filter { it.status == "Out for Delivery" })
        } catch (e: Exception) {
            emit(emptyList())
        }
    }

    override fun getDeliveredOrders(): Flow<List<Order>> = flow {
        try {
            val driverId = tokenManager.getUserId() ?: return@flow
            emit(api.getOrdersByDriver(driverId).filter { it.status == "Delivered" })
        } catch (e: Exception) {
            emit(emptyList())
        }
    }

    override suspend fun acceptOrder(order: Order) {
        val driverId = tokenManager.getUserId() ?: return
        api.updateOrderStatus(
            order.orderId,
            mapOf("status" to "Out for Delivery", "deliveryPersonId" to driverId)
        )
    }
}
