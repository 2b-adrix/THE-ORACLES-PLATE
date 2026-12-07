package com.example.theoraclesplate.data.remote

import com.example.theoraclesplate.model.*
import kotlinx.coroutines.delay

class MockOracleApiService : OracleApiService {

    private val mockFoodItems = mutableListOf(
        FoodItem(id = "f1", name = "Classic Burger", description = "Juicy beef patty with fresh lettuce and tomato", price = 12.99, imageUrl = "https://images.unsplash.com/photo-1568901346375-23c9450c58cd?w=500", sellerId = "seller1", category = "Burger", rating = 4.5f, reviewCount = 120),
        FoodItem(id = "f2", name = "Pepperoni Pizza", description = "Delicious cheesy pizza with pepperoni", price = 15.99, imageUrl = "https://images.unsplash.com/photo-1628840042765-356cda07504e?w=500", sellerId = "seller1", category = "Pizza", rating = 4.7f, reviewCount = 85),
        FoodItem(id = "f3", name = "Sushi Platter", description = "Fresh assorted sushi and sashimi", price = 22.50, imageUrl = "https://images.unsplash.com/photo-1579871494447-9811cf80d66c?w=500", sellerId = "seller2", category = "Sushi", rating = 4.9f, reviewCount = 200),
        FoodItem(id = "f4", name = "Chicken Tikka Masala", description = "Spicy and creamy curry", price = 14.50, imageUrl = "https://images.unsplash.com/photo-1565557623262-b51c2513a641?w=500", sellerId = "seller2", category = "Indian", rating = 4.8f, reviewCount = 150),
    )

    private val mockOrders = mutableListOf(
        Order(orderId = "o1", userId = "user1", userName = "Test Buyer", items = listOf(), totalAmount = 28.98, address = "123 Main St, New York, NY", status = "Pending", timestamp = System.currentTimeMillis()),
        Order(orderId = "o2", userId = "user2", userName = "Jane Doe", items = listOf(), totalAmount = 15.99, address = "456 Oak Ave, Brooklyn, NY", status = "Ready", timestamp = System.currentTimeMillis() - 3600000),
        Order(orderId = "o3", userId = "user3", userName = "John Smith", items = listOf(), totalAmount = 22.50, address = "Times Square, New York, NY", status = "Out for Delivery", deliveryPersonId = "delivery1", timestamp = System.currentTimeMillis() - 7200000)
    )

    private val mockCart = mutableListOf<CartItem>()

    override suspend fun login(request: Map<String, String>): AuthResponse {
        delay(500)
        val email = request["email"] ?: ""
        val role = when {
            email.contains("seller") -> "seller"
            email.contains("delivery") -> "delivery"
            email.contains("admin") -> "admin"
            else -> "buyer"
        }
        return AuthResponse(token = "mock_token", uid = "user_123", email = email, name = "Mock User", role = role)
    }

    override suspend fun signup(request: Map<String, String>): AuthResponse {
        delay(500)
        return AuthResponse(token = "mock_token", uid = "user_123", email = request["email"] ?: "", name = request["name"] ?: "", role = request["role"] ?: "buyer")
    }

    override suspend fun getCurrentUser(): User {
        return User(uid = "user_123", name = "Mock User", email = "test@test.com", role = "buyer")
    }

    override suspend fun getAllMenuItems(): List<FoodItem> {
        delay(500)
        return mockFoodItems
    }

    override suspend fun getMenuItemsBySeller(sellerId: String): List<FoodItem> {
        delay(300)
        // If testing seller, return all for ease of demo
        return mockFoodItems
    }

    override suspend fun searchMenuItems(query: String): List<FoodItem> {
        delay(300)
        return mockFoodItems.filter { it.name.contains(query, ignoreCase = true) }
    }

    override suspend fun getMenuItem(id: String): FoodItem {
        return mockFoodItems.firstOrNull { it.id == id } ?: mockFoodItems.first()
    }

    override suspend fun addMenuItem(foodItem: FoodItem): FoodItem {
        delay(500)
        val newItem = foodItem.copy(id = "f${mockFoodItems.size + 1}")
        mockFoodItems.add(newItem)
        return newItem
    }

    override suspend fun updateMenuItem(id: String, foodItem: FoodItem): FoodItem {
        val index = mockFoodItems.indexOfFirst { it.id == id }
        if (index != -1) {
            mockFoodItems[index] = foodItem
        }
        return foodItem
    }

    override suspend fun deleteMenuItem(id: String) {
        mockFoodItems.removeAll { it.id == id }
    }

    override suspend fun getAllOrders(): List<Order> {
        delay(300)
        return mockOrders
    }

    override suspend fun getOrdersByUser(userId: String): List<Order> {
        delay(300)
        return mockOrders
    }

    override suspend fun getOrdersBySeller(sellerId: String): List<Order> {
        delay(300)
        return mockOrders
    }

    override suspend fun getOrdersByDriver(driverId: String): List<Order> {
        delay(300)
        // Show all orders for the demo to the driver
        return mockOrders
    }

    override suspend fun getOrdersByStatus(status: String): List<Order> {
        delay(300)
        val mappedStatus = when (status) {
            "pickup" -> "Ready"
            "delivery" -> "Out for Delivery"
            "delivered" -> "Delivered"
            else -> status
        }
        return mockOrders.filter { it.status == mappedStatus }
    }

    override suspend fun placeOrder(order: Order): Order {
        delay(500)
        val newOrder = order.copy(orderId = "o${mockOrders.size + 1}", timestamp = System.currentTimeMillis())
        mockOrders.add(newOrder)
        mockCart.clear()
        return newOrder
    }

    override suspend fun updateOrderStatus(id: String, body: Map<String, String>): Order {
        delay(300)
        val status = body["status"] ?: "Pending"
        val index = mockOrders.indexOfFirst { it.orderId == id }
        if (index != -1) {
            mockOrders[index] = mockOrders[index].copy(status = status)
            return mockOrders[index]
        }
        return mockOrders.first()
    }

    override suspend fun deleteOrder(id: String) {
        mockOrders.removeAll { it.orderId == id }
    }

    override suspend fun getCart(userId: String): List<CartItem> {
        delay(200)
        return mockCart
    }

    override suspend fun addToCart(userId: String, cartItem: CartItem): CartItem {
        delay(200)
        val existing = mockCart.find { it.id == cartItem.id }
        if (existing != null) {
            val index = mockCart.indexOf(existing)
            mockCart[index] = existing.copy(quantity = existing.quantity + cartItem.quantity)
        } else {
            mockCart.add(cartItem)
        }
        return cartItem
    }

    override suspend fun updateCartQuantity(userId: String, itemId: String, body: Map<String, Int>): CartItem {
        val qty = body["quantity"] ?: 1
        val index = mockCart.indexOfFirst { it.id == itemId }
        if (index != -1) {
            mockCart[index] = mockCart[index].copy(quantity = qty)
            return mockCart[index]
        }
        return mockCart.first()
    }

    override suspend fun removeFromCart(userId: String, itemId: String) {
        mockCart.removeAll { it.id == itemId }
    }

    override suspend fun clearCart(userId: String) {
        mockCart.clear()
    }

    override suspend fun getAllUsers(): List<User> {
        return listOf(
            User(uid = "u1", name = "Test User", email = "test@test.com", role = "buyer"),
            User(uid = "u2", name = "Test Seller", email = "seller@test.com", role = "seller"),
            User(uid = "u3", name = "Test Delivery", email = "delivery@test.com", role = "delivery")
        )
    }

    override suspend fun getPendingSellers(): List<User> {
        return listOf(User(uid = "u4", name = "Pending Seller", email = "pending@test.com", role = "seller", status = "pending"))
    }

    override suspend fun getDeliveryUsers(): List<User> {
        return listOf(User(uid = "u3", name = "Test Delivery", email = "delivery@test.com", role = "delivery"))
    }

    override suspend fun getUserById(id: String): User {
        return User(uid = id, name = "Mock User", email = "test@test.com", role = "buyer")
    }

    override suspend fun updateUser(id: String, updates: Map<String, String>): User {
        return User(uid = id, name = updates["name"] ?: "Mock User", email = "test@test.com", role = "buyer")
    }

    override suspend fun updateUserRole(id: String, body: Map<String, String>): User {
        return User(uid = id, name = "Mock User", email = "test@test.com", role = body["role"] ?: "buyer")
    }

    override suspend fun approveSeller(id: String): User {
        return User(uid = id, name = "Mock Seller", email = "seller@test.com", role = "seller", status = "approved")
    }

    override suspend fun declineSeller(id: String): User {
        return User(uid = id, name = "Mock Seller", email = "seller@test.com", role = "seller", status = "rejected")
    }

    override suspend fun deleteUser(id: String) {}

    override suspend fun getReviews(foodItemId: String): List<Review> {
        return listOf(Review(rating = 4.5f, comment = "Great food!", userName = "Test User", timestamp = System.currentTimeMillis()))
    }

    override suspend fun addReview(foodItemId: String, review: Review): Review {
        return review
    }

    override suspend fun getAnalytics(): Map<String, Any> {
        return mapOf(
            "totalRevenue" to 1500.50,
            "totalOrders" to 45,
            "totalUsers" to 120
        )
    }
}
