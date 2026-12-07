package com.example.theoraclesplate.ui.seller.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.theoraclesplate.domain.use_case.OrderUseCases
import com.example.theoraclesplate.domain.use_case.AuthUseCases
import com.example.theoraclesplate.model.Order
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SellerOrdersViewModel @Inject constructor(
    private val orderUseCases: OrderUseCases,
    private val authUseCases: AuthUseCases
) : ViewModel() {

    private val _state = MutableStateFlow(SellerOrdersState())
    val state = _state.asStateFlow()

    init {
        getOrders()
    }

    private fun getOrders() {
        viewModelScope.launch {
            val sellerId = authUseCases.getCurrentUser()
            if (sellerId != null) {
                orderUseCases.getOrdersForSeller(sellerId).collectLatest { orders ->
                    _state.value = _state.value.copy(orders = orders)
                }
            }
        }
    }

    fun onEvent(event: SellerOrdersEvent) {
        viewModelScope.launch {
            when (event) {
                is SellerOrdersEvent.UpdateOrderStatus -> {
                    orderUseCases.updateOrderStatus(event.orderId, event.newStatus)
                }
            }
        }
    }
}

data class SellerOrdersState(
    val orders: List<Order> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)

sealed class SellerOrdersEvent {
    data class UpdateOrderStatus(val orderId: String, val newStatus: String) : SellerOrdersEvent()
}
