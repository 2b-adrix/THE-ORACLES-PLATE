package com.example.theoraclesplate.data.repository

import com.example.theoraclesplate.data.local.TokenManager
import com.example.theoraclesplate.domain.repository.SearchRepository
import com.example.theoraclesplate.model.FoodItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

class SearchRepositoryImpl @Inject constructor(
    private val platformV1Repository: PlatformV1Repository,
    private val tokenManager: TokenManager
) : SearchRepository {

    override fun searchMenuItems(query: String): Flow<Result<List<FoodItem>>> = flow {
        try {
            val results = platformV1Repository.searchMenu(
                cityId = tokenManager.getSelectedCityId(),
                query = query.takeIf { it.isNotBlank() }
            )
            emit(Result.success(results))
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }
}
