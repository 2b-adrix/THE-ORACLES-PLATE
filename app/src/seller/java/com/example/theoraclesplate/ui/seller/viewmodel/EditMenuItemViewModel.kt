package com.example.theoraclesplate.ui.seller.viewmodel

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.theoraclesplate.data.repository.PlatformV1Repository
import com.example.theoraclesplate.model.FoodItem
import com.example.theoraclesplate.model.UpsertFoodItemRequest
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class EditMenuItemState(
    val menuItem: FoodItem? = null,
    val name: String = "",
    val description: String = "",
    val price: String = "",
    val category: String = "General",
    val imageUrl: String = "",
    val isVeg: Boolean = true,
    val isAvailable: Boolean = true,
    val isSaving: Boolean = false,
    val error: String? = null
)

sealed class EditMenuItemEvent {
    data class NameChanged(val name: String) : EditMenuItemEvent()
    data class DescriptionChanged(val description: String) : EditMenuItemEvent()
    data class PriceChanged(val price: String) : EditMenuItemEvent()
    data class CategoryChanged(val category: String) : EditMenuItemEvent()
    data class ImageUrlChanged(val imageUrl: String) : EditMenuItemEvent()
    data class VegChanged(val isVeg: Boolean) : EditMenuItemEvent()
    object SaveChanges : EditMenuItemEvent()
}

@HiltViewModel
class EditMenuItemViewModel @Inject constructor(
    private val platformV1Repository: PlatformV1Repository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val _state = mutableStateOf(EditMenuItemState())
    val state: State<EditMenuItemState> = _state

    private val _savedFlow = MutableSharedFlow<Unit>()
    val savedFlow = _savedFlow.asSharedFlow()

    private val menuItemId: String = savedStateHandle.get<String>("menuItemId") ?: ""

    init {
        getMenuItem()
    }

    private fun getMenuItem() {
        viewModelScope.launch {
            try {
                val menuItem = platformV1Repository.getFoodItem(menuItemId)
                _state.value = state.value.copy(
                    menuItem = menuItem,
                    name = menuItem.name,
                    description = menuItem.description,
                    price = menuItem.price.toString(),
                    category = menuItem.category.ifBlank { "General" },
                    imageUrl = menuItem.imageUrl,
                    isVeg = menuItem.isVeg,
                    isAvailable = menuItem.isAvailable
                )
            } catch (e: Exception) {
                _state.value = state.value.copy(error = e.message)
            }
        }
    }

    fun onEvent(event: EditMenuItemEvent) {
        when (event) {
            is EditMenuItemEvent.NameChanged -> _state.value = state.value.copy(name = event.name)
            is EditMenuItemEvent.DescriptionChanged -> _state.value = state.value.copy(description = event.description)
            is EditMenuItemEvent.PriceChanged -> _state.value = state.value.copy(price = event.price)
            is EditMenuItemEvent.CategoryChanged -> _state.value = state.value.copy(category = event.category)
            is EditMenuItemEvent.ImageUrlChanged -> _state.value = state.value.copy(imageUrl = event.imageUrl)
            is EditMenuItemEvent.VegChanged -> _state.value = state.value.copy(isVeg = event.isVeg)
            is EditMenuItemEvent.SaveChanges -> saveChanges()
        }
    }

    private fun saveChanges() {
        viewModelScope.launch {
            val parsedPrice = state.value.price.toDoubleOrNull()
            if (state.value.name.isBlank() || parsedPrice == null || parsedPrice <= 0.0) {
                _state.value = state.value.copy(error = "Valid name and positive price required")
                return@launch
            }
            _state.value = state.value.copy(isSaving = true, error = null)
            try {
                platformV1Repository.updateSellerMenuItem(
                    foodItemId = menuItemId,
                    request = UpsertFoodItemRequest(
                        name = state.value.name.trim(),
                        description = state.value.description.trim(),
                        price = parsedPrice,
                        imageUrl = state.value.imageUrl.trim(),
                        category = state.value.category.ifBlank { "General" },
                        isVeg = state.value.isVeg,
                        isAvailable = state.value.isAvailable
                    )
                )
                _state.value = state.value.copy(isSaving = false)
                _savedFlow.emit(Unit)
            } catch (e: Exception) {
                _state.value = state.value.copy(isSaving = false, error = e.message)
            }
        }
    }
}
