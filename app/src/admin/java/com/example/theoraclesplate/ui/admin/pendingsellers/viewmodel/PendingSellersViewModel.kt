package com.example.theoraclesplate.ui.admin.pendingsellers.viewmodel

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.theoraclesplate.data.repository.PlatformV1Repository
import com.example.theoraclesplate.model.RestaurantDto
import com.example.theoraclesplate.model.User
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PendingSellersState(
    val pendingSellers: List<User> = emptyList(),
    val pendingRestaurants: List<RestaurantDto> = emptyList(),
    val isLoading: Boolean = true,
    val error: String? = null
)

sealed class PendingSellersEvent {
    data class ApproveSeller(val userId: String) : PendingSellersEvent()
    data class DeclineSeller(val userId: String) : PendingSellersEvent()
    data class ApproveRestaurant(val restaurantId: String) : PendingSellersEvent()
    data class DeclineRestaurant(val restaurantId: String) : PendingSellersEvent()
    object Refresh : PendingSellersEvent()
}

@HiltViewModel
class PendingSellersViewModel @Inject constructor(
    private val platformV1Repository: PlatformV1Repository
) : ViewModel() {

    private val _state = mutableStateOf(PendingSellersState())
    val state: State<PendingSellersState> = _state

    init {
        loadPendingApprovals()
    }

    fun loadPendingApprovals() {
        viewModelScope.launch {
            _state.value = state.value.copy(isLoading = true, error = null)
            try {
                val sellers = platformV1Repository.adminListUsers(role = "SELLER", status = "PENDING")
                val restaurants = platformV1Repository.adminListRestaurants(status = "PENDING")
                _state.value = state.value.copy(
                    pendingSellers = sellers,
                    pendingRestaurants = restaurants,
                    isLoading = false
                )
            } catch (e: Exception) {
                _state.value = state.value.copy(isLoading = false, error = e.message)
            }
        }
    }

    fun onEvent(event: PendingSellersEvent) {
        viewModelScope.launch {
            try {
                when (event) {
                    is PendingSellersEvent.Refresh -> Unit
                    is PendingSellersEvent.ApproveSeller -> platformV1Repository.adminApproveRole(event.userId, "SELLER")
                    is PendingSellersEvent.DeclineSeller -> platformV1Repository.adminRejectRole(event.userId, "SELLER")
                    is PendingSellersEvent.ApproveRestaurant -> platformV1Repository.adminApproveRestaurant(event.restaurantId)
                    is PendingSellersEvent.DeclineRestaurant -> platformV1Repository.adminRejectRestaurant(event.restaurantId)
                }
                loadPendingApprovals()
            } catch (e: Exception) {
                _state.value = state.value.copy(error = e.message)
            }
        }
    }
}
