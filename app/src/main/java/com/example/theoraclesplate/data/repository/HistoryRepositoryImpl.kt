package com.example.theoraclesplate.data.repository

import com.example.theoraclesplate.data.remote.OracleApiService
import com.example.theoraclesplate.domain.repository.HistoryRepository
import com.example.theoraclesplate.model.Order
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

class HistoryRepositoryImpl @Inject constructor(
    private val api: OracleApiService
) : HistoryRepository {

    override fun getOrderHistory(userId: String): Flow<List<Order>> = flow {
        try {
            emit(api.getOrdersByUser(userId))
        } catch (e: Exception) {
            emit(emptyList())
        }
    }
}
