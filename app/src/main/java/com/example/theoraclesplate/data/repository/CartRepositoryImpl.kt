package com.example.theoraclesplate.data.repository

import com.example.theoraclesplate.data.remote.OracleApiService
import com.example.theoraclesplate.domain.repository.CartRepository
import com.example.theoraclesplate.model.CartItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

class CartRepositoryImpl @Inject constructor(
    private val api: OracleApiService
) : CartRepository {

    override fun getCartItems(userId: String): Flow<List<CartItem>> = flow {
        try {
            emit(api.getCart(userId))
        } catch (e: Exception) {
            emit(emptyList())
        }
    }

    override suspend fun addToCart(userId: String, cartItem: CartItem): Void? {
        api.addToCart(userId, cartItem)
        return null
    }

    override suspend fun removeFromCart(userId: String, cartItemId: String): Void? {
        api.removeFromCart(userId, cartItemId)
        return null
    }

    override suspend fun updateQuantity(userId: String, cartItemId: String, newQuantity: Int): Void? {
        api.updateCartQuantity(userId, cartItemId, mapOf("quantity" to newQuantity))
        return null
    }

    override suspend fun getCartItem(userId: String, foodItemId: String): CartItem? {
        return try {
            val items = api.getCart(userId)
            items.find { it.id == foodItemId }
        } catch (e: Exception) {
            null
        }
    }

    override suspend fun clearCart(userId: String): Void? {
        api.clearCart(userId)
        return null
    }
}
