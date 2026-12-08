package com.example.theoraclesplate.ui.admin.allorders.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.theoraclesplate.data.repository.PlatformV1Repository
import com.example.theoraclesplate.model.DeliveryProfileDto
import com.example.theoraclesplate.model.Order
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AllOrdersState(
    val orders: List<Order> = emptyList(),
    val partners: List<DeliveryProfileDto> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)

sealed class AllOrdersEvent {
    data class DeleteOrder(val orderId: String) : AllOrdersEvent()
    data class AssignDriver(val orderId: String, val driverId: String) : AllOrdersEvent()
    object Refresh : AllOrdersEvent()
}

@HiltViewModel
class AllOrdersViewModel @Inject constructor(
    private val platformV1Repository: PlatformV1Repository
) : ViewModel() {

    private val _state = MutableStateFlow(AllOrdersState())
    val state = _state.asStateFlow()

    init {
        getAllOrders()
    }

    fun getAllOrders() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            try {
                val orders = platformV1Repository.adminListOrders()
                val partners = platformV1Repository.adminListDeliveryPartners()
                _state.value = _state.value.copy(orders = orders, partners = partners, isLoading = false)
            } catch (e: Exception) {
                _state.value = _state.value.copy(error = e.message, isLoading = false)
            }
        }
    }

    fun onEvent(event: AllOrdersEvent) {
        viewModelScope.launch {
            try {
                when (event) {
                    is AllOrdersEvent.Refresh -> Unit
                    is AllOrdersEvent.DeleteOrder -> platformV1Repository.adminCancelOrder(event.orderId, "Cancelled by admin")
                    is AllOrdersEvent.AssignDriver -> platformV1Repository.adminAssignDriver(event.orderId, event.driverId, "Manual admin assignment")
                }
                getAllOrders()
            } catch (e: Exception) {
                _state.value = _state.value.copy(error = e.message)
            }
        }
    }
}
