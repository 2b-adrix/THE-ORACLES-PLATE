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
    private val platformV1Repository: PlatformV1Repository,
    private val api: OracleApiService
) : AdminRepository {

    override fun getPendingSellers(): Flow<Result<List<User>>> = flow {
        try {
            emit(Result.success(platformV1Repository.adminListUsers(role = "SELLER", status = "PENDING")))
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }

    override suspend fun approveSeller(userId: String) {
        platformV1Repository.adminApproveRole(userId, "SELLER")
    }

    override suspend fun declineSeller(userId: String) {
        platformV1Repository.adminRejectRole(userId, "SELLER")
    }

    override fun getAllUsers(): Flow<Result<List<User>>> = flow {
        try {
            emit(Result.success(platformV1Repository.adminListUsers()))
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }

    override fun getAllOrders(): Flow<Result<List<Order>>> = flow {
        try {
            emit(Result.success(platformV1Repository.adminListOrders()))
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }

    override fun getAnalyticsData(): Flow<Result<Map<String, Any>>> = flow {
        try {
            val users = platformV1Repository.adminListUsers()
            val orders = platformV1Repository.adminListOrders()
            val restaurants = platformV1Repository.adminListRestaurants()
            val totalRevenue = orders.filter { it.status == "DELIVERED" }.sumOf { it.totalAmount }
            emit(
                Result.success(
                    mapOf(
                        "totalUsers" to users.size,
                        "totalOrders" to orders.size,
                        "totalRestaurants" to restaurants.size,
                        "totalRevenue" to totalRevenue
                    )
                )
            )
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }

    override fun getDeliveryUsers(): Flow<Result<List<User>>> = flow {
        try {
            emit(Result.success(platformV1Repository.adminListUsers(role = "DELIVERY")))
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }

    override fun getAllMenuItems(): Flow<Result<List<Pair<String, FoodItem>>>> = flow {
        try {
            val items = platformV1Repository.searchMenu()
            emit(Result.success(items.map { (it.restaurantName.ifBlank { it.restaurantId }) to it }))
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }

    override suspend fun deleteOrder(orderId: String) {
        platformV1Repository.adminCancelOrder(orderId, "Cancelled by administrator")
    }

    override suspend fun deleteUser(userId: String) {
        api.deleteUser(userId)
    }

    override suspend fun deleteMenuItem(sellerId: String, menuItemId: String) {
        platformV1Repository.deleteSellerMenuItem(menuItemId)
    }

    override suspend fun updateUserRole(userId: String, role: String) {
        platformV1Repository.adminApproveRole(userId, role.uppercase())
    }
}
