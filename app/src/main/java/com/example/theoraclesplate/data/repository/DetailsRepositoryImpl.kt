package com.example.theoraclesplate.data.repository

import com.example.theoraclesplate.domain.repository.DetailsRepository
import com.example.theoraclesplate.model.FoodItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

class DetailsRepositoryImpl @Inject constructor(
    private val platformV1Repository: PlatformV1Repository
) : DetailsRepository {

    override fun getFoodItemDetails(foodItemName: String): Flow<FoodItem?> = flow {
        emit(platformV1Repository.getFoodItem(foodItemName))
    }
}
