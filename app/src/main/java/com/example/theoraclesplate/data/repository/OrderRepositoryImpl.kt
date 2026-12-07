package com.example.theoraclesplate.data.repository

import com.example.theoraclesplate.data.remote.OracleApiService
import com.example.theoraclesplate.domain.repository.OrderRepository
import com.example.theoraclesplate.model.Order
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

class OrderRepositoryImpl @Inject constructor(
    private val api: OracleApiService
) : OrderRepository {

    override fun getOrdersForSeller(sellerId: String): Flow<List<Order>> = flow {
        try {
            emit(api.getOrdersBySeller(sellerId))
        } catch (e: Exception) {
            emit(emptyList())
        }
    }

    override suspend fun updateOrderStatus(orderId: String, newStatus: String): Void? {
        api.updateOrderStatus(orderId, mapOf("status" to newStatus))
        return null
    }

    override suspend fun placeOrder(order: Order): Void? {
        api.placeOrder(order)
        return null
    }
}
