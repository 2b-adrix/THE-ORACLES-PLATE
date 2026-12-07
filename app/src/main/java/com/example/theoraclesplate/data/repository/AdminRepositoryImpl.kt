package com.example.theoraclesplate.data.repository

import com.example.theoraclesplate.data.remote.OracleApiService
import com.example.theoraclesplate.domain.repository.AdminRepository
import com.example.theoraclesplate.model.FoodItem
import com.example.theoraclesplate.model.Order
import com.example.theoraclesplate.model.User
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

class AdminRepositoryImpl @Inject constructor(
    private val api: OracleApiService
) : AdminRepository {

    override fun getPendingSellers(): Flow<Result<List<User>>> = flow {
        try {
            emit(Result.success(api.getPendingSellers()))
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }

    override suspend fun approveSeller(userId: String) {
        api.approveSeller(userId)
    }

    override suspend fun declineSeller(userId: String) {
        api.declineSeller(userId)
    }

    override fun getAllUsers(): Flow<Result<List<User>>> = flow {
        try {
            emit(Result.success(api.getAllUsers()))
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }

    override fun getAllOrders(): Flow<Result<List<Order>>> = flow {
        try {
            emit(Result.success(api.getAllOrders()))
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }

    override fun getAnalyticsData(): Flow<Result<Map<String, Any>>> = flow {
        try {
            emit(Result.success(api.getAnalytics()))
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }

    override fun getDeliveryUsers(): Flow<Result<List<User>>> = flow {
        try {
            emit(Result.success(api.getDeliveryUsers()))
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }

    override fun getAllMenuItems(): Flow<Result<List<Pair<String, FoodItem>>>> = flow {
        try {
            val items = api.getAllMenuItems()
            emit(Result.success(items.map { it.sellerId to it }))
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }

    override suspend fun deleteOrder(orderId: String) {
        api.deleteOrder(orderId)
    }

    override suspend fun deleteUser(userId: String) {
        api.deleteUser(userId)
    }

    override suspend fun deleteMenuItem(sellerId: String, menuItemId: String) {
        api.deleteMenuItem(menuItemId)
    }

    override suspend fun updateUserRole(userId: String, role: String) {
        api.updateUserRole(userId, mapOf("role" to role))
    }
}
