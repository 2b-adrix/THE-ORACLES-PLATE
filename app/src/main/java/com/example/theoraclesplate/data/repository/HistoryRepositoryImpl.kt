package com.example.theoraclesplate.data.repository

import com.example.theoraclesplate.domain.repository.HistoryRepository
import com.example.theoraclesplate.model.Order
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

class HistoryRepositoryImpl @Inject constructor(
    private val platformV1Repository: PlatformV1Repository
) : HistoryRepository {

    override fun getOrderHistory(userId: String): Flow<List<Order>> = flow {
        emit(platformV1Repository.getMyOrders())
    }
}
