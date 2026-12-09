package com.example.theoraclesplate.ui.seller.viewmodel

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.theoraclesplate.data.local.TokenManager
import com.example.theoraclesplate.data.repository.PlatformV1Repository
import com.example.theoraclesplate.model.FoodItem
import com.example.theoraclesplate.model.UpsertFoodItemRequest
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SellerMenuState(
    val restaurantId: String = "",
    val restaurantName: String = "",
    val name: String = "",
    val description: String = "",
    val price: String = "",
    val category: String = "General",
    val isVeg: Boolean = true,
    val menuItems: List<FoodItem> = emptyList(),
    val isLoading: Boolean = false,
    val isAddingItem: Boolean = false,
    val isDeletingItem: Boolean = false,
    val error: String? = null
)

sealed class SellerMenuEvent {
    data class EnteredName(val value: String) : SellerMenuEvent()
    data class EnteredDescription(val value: String) : SellerMenuEvent()
    data class EnteredPrice(val value: String) : SellerMenuEvent()
    data class EnteredCategory(val value: String) : SellerMenuEvent()
    data class VegChanged(val isVeg: Boolean) : SellerMenuEvent()
    data class AddMenuItem(val imageUrl: String?) : SellerMenuEvent()
    data class EditMenuItem(val menuItemId: String, val foodItem: FoodItem) : SellerMenuEvent()
    data class DeleteMenuItem(val menuItemId: String) : SellerMenuEvent()
    data class ToggleAvailability(val menuItemId: String, val isAvailable: Boolean) : SellerMenuEvent()
    object Refresh : SellerMenuEvent()
}

@HiltViewModel
class SellerMenuViewModel @Inject constructor(
    private val platformV1Repository: PlatformV1Repository,
    private val tokenManager: TokenManager,
    @ApplicationContext private val appContext: Context
) : ViewModel() {

    private val _state = mutableStateOf(SellerMenuState())
    val state: State<SellerMenuState> = _state

    private val _eventFlow = MutableSharedFlow<UiEvent>()
    val eventFlow = _eventFlow.asSharedFlow()

    init {
        loadMenuForSelectedRestaurant()
    }

    fun loadMenuForSelectedRestaurant() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            try {
                val restaurants = platformV1Repository.getSellerRestaurants()
                val savedId = tokenManager.getSelectedRestaurantId()
                val active = restaurants.firstOrNull { it.id == savedId } ?: restaurants.firstOrNull()
                if (active == null) {
                    _state.value = _state.value.copy(
                        isLoading = false,
                        restaurantId = "",
                        restaurantName = "",
                        menuItems = emptyList()
                    )
                    return@launch
                }
                tokenManager.saveSelectedRestaurantId(active.id)
                val detail = platformV1Repository.getSellerRestaurantMenu(active.id)
                _state.value = _state.value.copy(
                    restaurantId = active.id,
                    restaurantName = active.name,
                    menuItems = detail.items,
                    isLoading = false
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isLoading = false,
                    error = e.message ?: "Failed to load menu"
                )
            }
        }
    }

    fun onEvent(event: SellerMenuEvent) {
        when (event) {
            is SellerMenuEvent.Refresh -> loadMenuForSelectedRestaurant()
            is SellerMenuEvent.EnteredName -> _state.value = state.value.copy(name = event.value)
            is SellerMenuEvent.EnteredDescription -> _state.value = state.value.copy(description = event.value)
            is SellerMenuEvent.EnteredPrice -> _state.value = state.value.copy(price = event.value)
            is SellerMenuEvent.EnteredCategory -> _state.value = state.value.copy(category = event.value)
            is SellerMenuEvent.VegChanged -> _state.value = state.value.copy(isVeg = event.isVeg)

            is SellerMenuEvent.AddMenuItem -> {
                viewModelScope.launch {
                    val restaurantId = state.value.restaurantId.ifBlank {
                        tokenManager.getSelectedRestaurantId().orEmpty()
                    }
                    if (restaurantId.isBlank()) {
                        _eventFlow.emit(UiEvent.ShowSnackbar("Create and select a restaurant first"))
                        return@launch
                    }
                    val parsedPrice = state.value.price.toDoubleOrNull()
                    if (state.value.name.isBlank() || parsedPrice == null || parsedPrice <= 0.0) {
                        _eventFlow.emit(UiEvent.ShowSnackbar("Enter a valid dish name and positive price"))
                        return@launch
                    }
                    _state.value = state.value.copy(isAddingItem = true)
                    try {
                        val rawImage = event.imageUrl?.trim().orEmpty()
                        val resolvedImageUrl = if (rawImage.startsWith("content://") || rawImage.startsWith("file://")) {
                            platformV1Repository.uploadMenuImage(appContext, Uri.parse(rawImage))
                        } else {
                            rawImage
                        }
                        platformV1Repository.addSellerMenuItem(
                            restaurantId = restaurantId,
                            request = UpsertFoodItemRequest(
                                name = state.value.name.trim(),
                                description = state.value.description.trim(),
                                price = parsedPrice,
                                imageUrl = resolvedImageUrl,
                                category = state.value.category.ifBlank { "General" },
                                isVeg = state.value.isVeg,
                                isAvailable = true
                            )
                        )
                        _state.value = state.value.copy(
                            isAddingItem = false,
                            name = "",
                            description = "",
                            price = ""
                        )
                        loadMenuForSelectedRestaurant()
                        _eventFlow.emit(UiEvent.ShowSnackbar("Menu item added!"))
                        _eventFlow.emit(UiEvent.NavigateUp)
                    } catch (e: Exception) {
                        _state.value = state.value.copy(isAddingItem = false)
                        _eventFlow.emit(UiEvent.ShowSnackbar(e.message ?: "Error adding item"))
                    }
                }
            }

            is SellerMenuEvent.ToggleAvailability -> {
                viewModelScope.launch {
                    try {
                        val updated = platformV1Repository.setMenuItemAvailability(event.menuItemId, event.isAvailable)
                        _state.value = state.value.copy(
                            menuItems = state.value.menuItems.map { if (it.id == updated.id) updated else it }
                        )
                    } catch (e: Exception) {
                        _eventFlow.emit(UiEvent.ShowSnackbar(e.message ?: "Failed to update availability"))
                    }
                }
            }

            is SellerMenuEvent.DeleteMenuItem -> {
                viewModelScope.launch {
                    try {
                        _state.value = state.value.copy(isDeletingItem = true)
                        platformV1Repository.deleteSellerMenuItem(event.menuItemId)
                        _state.value = state.value.copy(isDeletingItem = false)
                        loadMenuForSelectedRestaurant()
                        _eventFlow.emit(UiEvent.ShowSnackbar("Menu item deleted!"))
                    } catch (e: Exception) {
                        _state.value = state.value.copy(isDeletingItem = false)
                        _eventFlow.emit(UiEvent.ShowSnackbar(e.message ?: "Error deleting item"))
                    }
                }
            }

            is SellerMenuEvent.EditMenuItem -> {
                viewModelScope.launch {
                    try {
                        platformV1Repository.updateSellerMenuItem(
                            foodItemId = event.menuItemId,
                            request = UpsertFoodItemRequest(
                                name = event.foodItem.name,
                                description = event.foodItem.description,
                                price = event.foodItem.price,
                                imageUrl = event.foodItem.imageUrl,
                                category = event.foodItem.category.ifBlank { "General" },
                                isVeg = event.foodItem.isVeg,
                                isAvailable = event.foodItem.isAvailable
                            )
                        )
                        loadMenuForSelectedRestaurant()
                        _eventFlow.emit(UiEvent.ShowSnackbar("Menu item updated!"))
                    } catch (e: Exception) {
                        _eventFlow.emit(UiEvent.ShowSnackbar(e.message ?: "Error updating item"))
                    }
                }
            }
        }
    }

    sealed class UiEvent {
        data class ShowSnackbar(val message: String) : UiEvent()
        object NavigateUp : UiEvent()
    }
}
