package com.example.theoraclesplate.ui.details.viewmodel

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.theoraclesplate.data.local.TokenManager
import com.example.theoraclesplate.data.repository.PlatformV1Repository
import com.example.theoraclesplate.model.CartConflictException
import com.example.theoraclesplate.model.FoodItem
import com.example.theoraclesplate.model.RestaurantReviewsSummaryDto
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DetailsState(
    val foodItem: FoodItem? = null,
    val restaurantReviews: RestaurantReviewsSummaryDto? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
    val conflictMessage: String? = null
)

sealed class DetailsEvent {
    data class AddToCart(val foodItem: FoodItem, val replaceCart: Boolean = false) : DetailsEvent()
    object DismissConflict : DetailsEvent()
}

@HiltViewModel
class DetailsViewModel @Inject constructor(
    private val platformV1Repository: PlatformV1Repository,
    private val tokenManager: TokenManager,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val _state = mutableStateOf(DetailsState())
    val state: State<DetailsState> = _state

    private val _eventFlow = MutableSharedFlow<UiEvent>()
    val eventFlow = _eventFlow.asSharedFlow()

    init {
        savedStateHandle.get<String>("foodItemId")?.let { foodItemId ->
            loadMenuItem(foodItemId)
        }
    }

    private fun loadMenuItem(foodItemId: String) {
        viewModelScope.launch {
            _state.value = state.value.copy(isLoading = true, error = null)
            try {
                val item = platformV1Repository.getFoodItem(foodItemId)
                val reviewsSummary = if (item.restaurantId.isNotBlank()) {
                    runCatching { platformV1Repository.getRestaurantReviews(item.restaurantId) }.getOrNull()
                } else null
                _state.value = state.value.copy(
                    foodItem = item,
                    restaurantReviews = reviewsSummary,
                    isLoading = false
                )
            } catch (e: Exception) {
                _state.value = state.value.copy(
                    error = e.message ?: "Failed to load food item",
                    isLoading = false
                )
            }
        }
    }

    fun onEvent(event: DetailsEvent) {
        when (event) {
            is DetailsEvent.AddToCart -> {
                viewModelScope.launch {
                    if (!tokenManager.isLoggedIn()) {
                        _eventFlow.emit(UiEvent.ShowToast("Please login to add items to cart"))
                        return@launch
                    }
                    try {
                        _state.value = state.value.copy(conflictMessage = null)
                        platformV1Repository.addCartItem(
                            foodItemId = event.foodItem.id,
                            quantity = 1,
                            replaceCart = event.replaceCart
                        )
                        _eventFlow.emit(UiEvent.ShowToast("${event.foodItem.name} added to cart"))
                    } catch (conflict: CartConflictException) {
                        _state.value = state.value.copy(conflictMessage = conflict.message)
                    } catch (e: Exception) {
                        _eventFlow.emit(UiEvent.ShowToast(e.message ?: "Failed to add to cart"))
                    }
                }
            }
            is DetailsEvent.DismissConflict -> {
                _state.value = state.value.copy(conflictMessage = null)
            }
        }
    }

    sealed class UiEvent {
        data class ShowToast(val message: String) : UiEvent()
    }
}
