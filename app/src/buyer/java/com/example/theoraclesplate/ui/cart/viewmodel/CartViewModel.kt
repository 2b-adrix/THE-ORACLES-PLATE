package com.example.theoraclesplate.ui.cart.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.theoraclesplate.data.repository.PlatformV1Repository
import com.example.theoraclesplate.model.CartConflictException
import com.example.theoraclesplate.model.CartItem
import com.example.theoraclesplate.model.FoodItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CartConflictPrompt(
    val foodItemId: String,
    val quantity: Int,
    val message: String
)

data class CartState(
    val restaurantId: String? = null,
    val restaurantName: String? = null,
    val cartItems: List<CartItem> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val totalPrice: Double = 0.0,
    val conflictPrompt: CartConflictPrompt? = null,
    val toastMessage: String? = null
)

sealed class CartEvent {
    data class RemoveFromCart(val cartItemId: String) : CartEvent()
    data class UpdateQuantity(val cartItemId: String, val newQuantity: Int) : CartEvent()
    object ClearCart : CartEvent()
    object Refresh : CartEvent()
    object ConfirmReplaceCart : CartEvent()
    object DismissConflict : CartEvent()
    object ConsumeToast : CartEvent()
}

@HiltViewModel
class CartViewModel @Inject constructor(
    private val platformV1Repository: PlatformV1Repository
) : ViewModel() {

    private val _cartState = MutableStateFlow(CartState())
    val cartState = _cartState.asStateFlow()

    init {
        viewModelScope.launch {
            platformV1Repository.cartFlow.collectLatest { dto ->
                _cartState.value = _cartState.value.copy(
                    restaurantId = dto.restaurantId,
                    restaurantName = dto.restaurantName,
                    cartItems = dto.items,
                    totalPrice = dto.itemSubtotal
                )
            }
        }
        refreshCart()
    }

    fun refreshCart() {
        viewModelScope.launch {
            _cartState.value = _cartState.value.copy(isLoading = true, error = null)
            try {
                platformV1Repository.getCart()
                _cartState.value = _cartState.value.copy(isLoading = false)
            } catch (e: Exception) {
                _cartState.value = _cartState.value.copy(
                    isLoading = false,
                    error = e.message ?: "Failed to load cart"
                )
            }
        }
    }

    fun onEvent(event: CartEvent) {
        viewModelScope.launch {
            when (event) {
                is CartEvent.Refresh -> refreshCart()
                is CartEvent.UpdateQuantity -> {
                    try {
                        _cartState.value = _cartState.value.copy(error = null)
                        platformV1Repository.updateCartItem(event.cartItemId, event.newQuantity)
                    } catch (e: Exception) {
                        _cartState.value = _cartState.value.copy(error = e.message)
                    }
                }
                is CartEvent.RemoveFromCart -> {
                    try {
                        _cartState.value = _cartState.value.copy(error = null)
                        platformV1Repository.removeCartItem(event.cartItemId)
                    } catch (e: Exception) {
                        _cartState.value = _cartState.value.copy(error = e.message)
                    }
                }
                is CartEvent.ClearCart -> {
                    try {
                        _cartState.value = _cartState.value.copy(error = null)
                        platformV1Repository.clearCart()
                    } catch (e: Exception) {
                        _cartState.value = _cartState.value.copy(error = e.message)
                    }
                }
                is CartEvent.ConfirmReplaceCart -> {
                    val prompt = _cartState.value.conflictPrompt ?: return@launch
                    _cartState.value = _cartState.value.copy(conflictPrompt = null, error = null)
                    try {
                        platformV1Repository.addCartItem(
                            foodItemId = prompt.foodItemId,
                            quantity = prompt.quantity,
                            replaceCart = true
                        )
                        _cartState.value = _cartState.value.copy(toastMessage = "Cart replaced and item added")
                    } catch (e: Exception) {
                        _cartState.value = _cartState.value.copy(error = e.message ?: "Failed to replace cart")
                    }
                }
                is CartEvent.DismissConflict -> {
                    _cartState.value = _cartState.value.copy(conflictPrompt = null)
                }
                is CartEvent.ConsumeToast -> {
                    _cartState.value = _cartState.value.copy(toastMessage = null)
                }
            }
        }
    }

    fun addToCart(foodItem: FoodItem, quantity: Int = 1) {
        viewModelScope.launch {
            try {
                _cartState.value = _cartState.value.copy(error = null)
                platformV1Repository.addCartItem(
                    foodItemId = foodItem.id,
                    quantity = quantity,
                    replaceCart = false
                )
                _cartState.value = _cartState.value.copy(toastMessage = "${foodItem.name} added to cart")
            } catch (conflict: CartConflictException) {
                _cartState.value = _cartState.value.copy(
                    conflictPrompt = CartConflictPrompt(
                        foodItemId = foodItem.id,
                        quantity = quantity,
                        message = conflict.message
                    )
                )
            } catch (e: Exception) {
                _cartState.value = _cartState.value.copy(
                    error = e.message ?: "Failed to add item",
                    toastMessage = e.message ?: "Failed to add item"
                )
            }
        }
    }

    fun getCartItemsCount(): Int = _cartState.value.cartItems.sumOf { it.quantity }
}
