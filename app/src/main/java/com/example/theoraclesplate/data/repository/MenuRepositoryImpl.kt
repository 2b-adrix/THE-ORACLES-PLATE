package com.example.theoraclesplate.data.repository

import com.example.theoraclesplate.data.local.TokenManager
import com.example.theoraclesplate.domain.repository.MenuRepository
import com.example.theoraclesplate.model.FoodItem
import com.example.theoraclesplate.model.UpsertFoodItemRequest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

class MenuRepositoryImpl @Inject constructor(
    private val platformV1Repository: PlatformV1Repository,
    private val tokenManager: TokenManager
) : MenuRepository {

    override fun getMenuItems(sellerId: String): Flow<Result<List<FoodItem>>> = flow {
        try {
            val currentUserId = tokenManager.getUserId()
            val restaurantId = if (sellerId.isBlank() || sellerId == currentUserId) {
                tokenManager.getSelectedRestaurantId()
                    ?: platformV1Repository.getSellerRestaurants().firstOrNull()?.id?.also {
                        tokenManager.saveSelectedRestaurantId(it)
                    }
            } else {
                sellerId
            }
            if (restaurantId.isNullOrBlank()) {
                emit(Result.success(emptyList()))
            } else {
                emit(Result.success(platformV1Repository.getSellerRestaurantMenu(restaurantId).items))
            }
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }

    override fun getAllMenuItems(): Flow<Result<List<FoodItem>>> = flow {
        try {
            emit(Result.success(platformV1Repository.searchMenu(cityId = tokenManager.getSelectedCityId())))
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }

    override fun getMenuItem(foodItemId: String, sellerId: String): Flow<Result<FoodItem?>> = flow {
        try {
            emit(Result.success(platformV1Repository.getFoodItem(foodItemId)))
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }

    override suspend fun addMenuItem(sellerId: String, menuItem: FoodItem): Void? {
        val currentUserId = tokenManager.getUserId()
        val restaurantId = menuItem.restaurantId.takeIf { it.isNotBlank() }
            ?: sellerId.takeIf { it.isNotBlank() && it != currentUserId }
            ?: tokenManager.getSelectedRestaurantId()
            ?: platformV1Repository.getSellerRestaurants().firstOrNull()?.id
            ?: throw IllegalStateException("Please create and select a restaurant first")

        platformV1Repository.addSellerMenuItem(
            restaurantId = restaurantId,
            request = UpsertFoodItemRequest(
                name = menuItem.name,
                description = menuItem.description,
                price = menuItem.price,
                imageUrl = menuItem.imageUrl,
                categoryId = menuItem.categoryId,
                category = menuItem.category.ifBlank { "General" },
                isVeg = menuItem.isVeg,
                isAvailable = menuItem.isAvailable
            )
        )
        return null
    }

    override suspend fun deleteMenuItem(sellerId: String, menuItemId: String): Void? {
        platformV1Repository.deleteSellerMenuItem(menuItemId)
        return null
    }

    override suspend fun updateMenuItem(sellerId: String, menuItemId: String, foodItem: FoodItem): Void? {
        val targetId = menuItemId.ifBlank { foodItem.id }
        platformV1Repository.updateSellerMenuItem(
            foodItemId = targetId,
            request = UpsertFoodItemRequest(
                name = foodItem.name,
                description = foodItem.description,
                price = foodItem.price,
                imageUrl = foodItem.imageUrl,
                categoryId = foodItem.categoryId,
                category = foodItem.category.ifBlank { "General" },
                isVeg = foodItem.isVeg,
                isAvailable = foodItem.isAvailable
            )
        )
        return null
    }
}
