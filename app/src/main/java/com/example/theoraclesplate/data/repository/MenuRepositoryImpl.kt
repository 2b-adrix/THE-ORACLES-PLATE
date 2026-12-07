package com.example.theoraclesplate.data.repository

import com.example.theoraclesplate.data.remote.OracleApiService
import com.example.theoraclesplate.domain.repository.MenuRepository
import com.example.theoraclesplate.model.FoodItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

class MenuRepositoryImpl @Inject constructor(
    private val api: OracleApiService
) : MenuRepository {

    override fun getMenuItems(sellerId: String): Flow<Result<List<FoodItem>>> = flow {
        try {
            emit(Result.success(api.getMenuItemsBySeller(sellerId)))
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }

    override fun getAllMenuItems(): Flow<Result<List<FoodItem>>> = flow {
        try {
            emit(Result.success(api.getAllMenuItems()))
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }

    override fun getMenuItem(foodItemId: String, sellerId: String): Flow<Result<FoodItem?>> = flow {
        try {
            emit(Result.success(api.getMenuItem(foodItemId)))
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }

    override suspend fun addMenuItem(sellerId: String, menuItem: FoodItem): Void? {
        api.addMenuItem(menuItem.copy(sellerId = sellerId))
        return null
    }

    override suspend fun deleteMenuItem(sellerId: String, menuItemId: String): Void? {
        api.deleteMenuItem(menuItemId)
        return null
    }

    override suspend fun updateMenuItem(sellerId: String, menuItemId: String, foodItem: FoodItem): Void? {
        api.updateMenuItem(menuItemId, foodItem)
        return null
    }
}
