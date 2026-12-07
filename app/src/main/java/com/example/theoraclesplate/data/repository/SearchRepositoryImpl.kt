package com.example.theoraclesplate.data.repository

import com.example.theoraclesplate.data.remote.OracleApiService
import com.example.theoraclesplate.domain.repository.SearchRepository
import com.example.theoraclesplate.model.FoodItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

class SearchRepositoryImpl @Inject constructor(
    private val api: OracleApiService
) : SearchRepository {

    override fun searchMenuItems(query: String): Flow<Result<List<FoodItem>>> = flow {
        try {
            emit(Result.success(api.searchMenuItems(query)))
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }
}
