package com.example.theoraclesplate.data.repository

import com.example.theoraclesplate.data.remote.OracleApiService
import com.example.theoraclesplate.domain.repository.HomeRepository
import com.example.theoraclesplate.model.FoodItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

class HomeRepositoryImpl @Inject constructor(
    private val api: OracleApiService
) : HomeRepository {

    override fun getBanners(): Flow<Result<List<String>>> = flow {
        // Banners are static/curated images for now
        emit(Result.success(listOf(
            "https://images.unsplash.com/photo-1504674900247-0877df9cc836?w=800",
            "https://images.unsplash.com/photo-1546069901-ba9599a7e63c?w=800",
            "https://images.unsplash.com/photo-1565299624946-b28f40a0ae38?w=800"
        )))
    }

    override fun getPopularFood(): Flow<Result<List<FoodItem>>> = flow {
        try {
            val all = api.getAllMenuItems()
            // Sort by rating descending and take top 10
            val popular = all.sortedByDescending { it.rating }.take(10)
            emit(Result.success(popular))
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }
}
