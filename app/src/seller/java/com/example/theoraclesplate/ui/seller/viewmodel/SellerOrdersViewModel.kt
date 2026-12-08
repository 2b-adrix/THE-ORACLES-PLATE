package com.example.theoraclesplate.ui.seller.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.theoraclesplate.data.local.TokenManager
import com.example.theoraclesplate.data.repository.PlatformV1Repository
import com.example.theoraclesplate.model.Order
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

data class SellerOrdersState(
    val orders: List<Order> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)

sealed class SellerOrdersEvent {
    data class UpdateOrderStatus(val orderId: String, val newStatus: String) : SellerOrdersEvent()
    object Refresh : SellerOrdersEvent()
}

@HiltViewModel
class SellerOrdersViewModel @Inject constructor(
    private val platformV1Repository: PlatformV1Repository,
    private val tokenManager: TokenManager
) : ViewModel() {

    private val _state = MutableStateFlow(SellerOrdersState())
    val state = _state.asStateFlow()

    init {
        getOrders()
    }

    fun getOrders() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            try {
                val orders = platformV1Repository.getSellerOrders(
                    restaurantId = tokenManager.getSelectedRestaurantId()
                )
                _state.value = _state.value.copy(orders = orders, isLoading = false)
            } catch (e: Exception) {
                _state.value = _state.value.copy(isLoading = false, error = e.message)
            }
        }
    }

    fun onEvent(event: SellerOrdersEvent) {
        when (event) {
            is SellerOrdersEvent.Refresh -> getOrders()
            is SellerOrdersEvent.UpdateOrderStatus -> {
                viewModelScope.launch {
                    try {
                        when (event.newStatus.trim().uppercase(Locale.ROOT).replace(" ", "_")) {
                            "ACCEPTED" -> platformV1Repository.sellerAcceptOrder(event.orderId)
                            "PREPARING" -> platformV1Repository.sellerMarkPreparing(event.orderId)
                            "READY", "READY_FOR_PICKUP" -> platformV1Repository.sellerMarkReady(event.orderId)
                            "REJECTED", "CANCELLED" -> platformV1Repository.sellerRejectOrder(event.orderId, "Rejected by seller")
                        }
                        getOrders()
                    } catch (e: Exception) {
                        _state.value = _state.value.copy(error = e.message)
                    }
                }
            }
        }
    }
}
