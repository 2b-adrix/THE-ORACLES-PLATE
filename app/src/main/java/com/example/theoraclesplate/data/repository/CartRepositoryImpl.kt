package com.example.theoraclesplate.data.repository

import com.example.theoraclesplate.domain.repository.CartRepository
import com.example.theoraclesplate.model.CartItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

class CartRepositoryImpl @Inject constructor(
    private val platformV1Repository: PlatformV1Repository
) : CartRepository {

    override fun getCartItems(userId: String): Flow<List<CartItem>> = flow {
        emit(platformV1Repository.getCart().items)
    }

    override suspend fun addToCart(userId: String, cartItem: CartItem): Void? {
        val foodId = cartItem.foodItemId.ifBlank { cartItem.id }
        platformV1Repository.addCartItem(
            foodItemId = foodId,
            quantity = cartItem.quantity.coerceAtLeast(1),
            replaceCart = false
        )
        return null
    }

    override suspend fun removeFromCart(userId: String, cartItemId: String): Void? {
        platformV1Repository.removeCartItem(cartItemId)
        return null
    }

    override suspend fun updateQuantity(userId: String, cartItemId: String, newQuantity: Int): Void? {
        platformV1Repository.updateCartItem(cartItemId, newQuantity)
        return null
    }

    override suspend fun getCartItem(userId: String, foodItemId: String): CartItem? {
        val items = platformV1Repository.getCart().items
        return items.find { it.foodItemId == foodItemId || it.id == foodItemId }
    }

    override suspend fun clearCart(userId: String): Void? {
        platformV1Repository.clearCart()
        return null
    }
}
