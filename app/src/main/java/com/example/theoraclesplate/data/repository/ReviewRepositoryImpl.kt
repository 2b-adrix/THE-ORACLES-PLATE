package com.example.theoraclesplate.data.repository

import com.example.theoraclesplate.data.remote.OracleApiService
import com.example.theoraclesplate.domain.repository.seller.ReviewRepository
import com.example.theoraclesplate.model.Review
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

class ReviewRepositoryImpl @Inject constructor(
    private val api: OracleApiService
) : ReviewRepository {

    override fun getReviews(): Flow<List<Review>> = flow {
        // foodItemId is passed separately via the API service
        emit(emptyList())
    }

    suspend fun getReviewsForItem(foodItemId: String): List<Review> {
        return try {
            api.getReviews(foodItemId)
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun addReview(foodItemId: String, review: Review): Review {
        return api.addReview(foodItemId, review)
    }
}
