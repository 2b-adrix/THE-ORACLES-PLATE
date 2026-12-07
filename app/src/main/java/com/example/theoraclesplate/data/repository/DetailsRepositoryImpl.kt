package com.example.theoraclesplate.data.repository

import com.example.theoraclesplate.data.remote.OracleApiService
import com.example.theoraclesplate.domain.repository.DetailsRepository
import com.example.theoraclesplate.model.FoodItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

class DetailsRepositoryImpl @Inject constructor(
    private val api: OracleApiService
) : DetailsRepository {

    override fun getFoodItemDetails(foodItemName: String): Flow<FoodItem?> = flow {
        try {
            // foodItemName is actually used as the ID in this app
            emit(api.getMenuItem(foodItemName))
        } catch (e: Exception) {
            emit(null)
        }
    }
}
