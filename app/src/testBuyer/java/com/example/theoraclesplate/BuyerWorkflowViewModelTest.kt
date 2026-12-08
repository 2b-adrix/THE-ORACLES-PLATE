package com.example.theoraclesplate

import com.example.theoraclesplate.data.local.TokenManager
import com.example.theoraclesplate.data.location.LocationProviderHelper
import com.example.theoraclesplate.data.repository.PlatformV1Repository
import com.example.theoraclesplate.model.*
import com.example.theoraclesplate.ui.cart.viewmodel.CartEvent
import com.example.theoraclesplate.ui.cart.viewmodel.CartViewModel
import com.example.theoraclesplate.ui.checkout.viewmodel.CheckoutEvent
import com.example.theoraclesplate.ui.checkout.viewmodel.CheckoutViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BuyerWorkflowViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var platformV1Repository: PlatformV1Repository
    private lateinit var tokenManager: TokenManager
    private lateinit var locationProviderHelper: LocationProviderHelper
    private lateinit var cartFlow: MutableStateFlow<CartDto>

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        cartFlow = MutableStateFlow(CartDto())
        platformV1Repository = mockk(relaxed = true)
        tokenManager = mockk(relaxed = true)
        locationProviderHelper = mockk(relaxed = true)
        every { platformV1Repository.cartFlow } returns cartFlow
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `CartViewModel prompts conflict dialog and replaces cart on confirmation`() = runTest {
        val conflictMessage = "Your cart already contains items from another restaurant. Clear your existing cart and add this item?"
        coEvery { platformV1Repository.getCart() } returns CartDto(restaurantId = "r1", restaurantName = "Old Bistro")
        coEvery { platformV1Repository.addCartItem("food-2", 1, false) } throws CartConflictException(conflictMessage)
        val replacedCart = CartDto(
            cartId = "c1",
            restaurantId = "r2",
            restaurantName = "New Kitchen",
            items = listOf(CartItem(id = "ci1", foodItemId = "food-2", name = "Paneer Tikka", price = 250.0, quantity = 1)),
            totalQuantity = 1,
            itemSubtotal = 250.0
        )
        coEvery { platformV1Repository.addCartItem("food-2", 1, true) } coAnswers {
            cartFlow.value = replacedCart
            replacedCart
        }

        val vm = CartViewModel(platformV1Repository)
        advanceUntilIdle()

        vm.addToCart(FoodItem(id = "food-2", restaurantId = "r2", name = "Paneer Tikka", price = 250.0))
        advanceUntilIdle()

        val prompt = vm.cartState.value.conflictPrompt
        assertNotNull(prompt)
        assertEquals(conflictMessage, prompt?.message)
        assertEquals("food-2", prompt?.foodItemId)

        vm.onEvent(CartEvent.ConfirmReplaceCart)
        advanceUntilIdle()

        coVerify(exactly = 1) { platformV1Repository.addCartItem("food-2", 1, true) }
        assertNull(vm.cartState.value.conflictPrompt)
        assertEquals("r2", vm.cartState.value.restaurantId)
        assertEquals(250.0, vm.cartState.value.totalPrice, 0.01)
    }

    @Test
    fun `CheckoutViewModel loads server quote and reuses idempotency key on retry until success`() = runTest {
        val addr = BuyerAddressDto(id = "addr-1", cityId = "city-udr", cityName = "Udaipur", label = "Home", addressLine = "12 Lake Road", lat = 24.58, lng = 73.71, isDefault = true)
        val cart = CartDto(
            cartId = "c1",
            restaurantId = "r1",
            restaurantName = "Lakeview Spice",
            items = listOf(CartItem(id = "ci1", foodItemId = "f1", name = "Dal Baati", price = 200.0, quantity = 1)),
            totalQuantity = 1,
            itemSubtotal = 200.0
        )
        val quote = CheckoutQuoteDto(
            restaurantId = "r1",
            restaurantName = "Lakeview Spice",
            itemCount = 1,
            itemSubtotal = 200.0,
            taxAmount = 10.0,
            deliveryFee = 25.0,
            totalAmount = 235.0
        )
        coEvery { platformV1Repository.getCart() } returns cart
        coEvery { platformV1Repository.getBuyerAddresses() } returns listOf(addr)
        coEvery { platformV1Repository.getActiveCities() } returns listOf(CityDto(id = "city-udr", name = "Udaipur"))
        coEvery { platformV1Repository.getCheckoutQuote("addr-1") } returns quote

        val capturedKeys = mutableListOf<String>()
        var attempts = 0
        coEvery { platformV1Repository.placeOrder(capture(capturedKeys), any()) } coAnswers {
            attempts++
            if (attempts == 1) {
                throw IllegalStateException("Temporary network glitch")
            }
            Order(orderId = "ord-1", orderNumber = "OP-1001", totalAmount = 235.0, status = "AWAITING_SELLER")
        }

        val vm = CheckoutViewModel(platformV1Repository, tokenManager, locationProviderHelper)
        val events = mutableListOf<CheckoutViewModel.UiEvent>()
        val job = launch { vm.eventFlow.collect { events.add(it) } }
        advanceUntilIdle()

        assertEquals(235.0, vm.state.value.totalAmount, 0.01)

        // First attempt fails -> keeps same idempotency key
        vm.onEvent(CheckoutEvent.PlaceOrder)
        advanceUntilIdle()
        assertFalse(vm.state.value.orderPlaced)

        // Retry succeeds -> reuses exact same key
        vm.onEvent(CheckoutEvent.PlaceOrder)
        advanceUntilIdle()
        assertTrue(vm.state.value.orderPlaced)
        assertEquals(2, capturedKeys.size)
        assertEquals(capturedKeys[0], capturedKeys[1])
        assertTrue(events.any { it is CheckoutViewModel.UiEvent.OrderPlaced && it.order.orderId == "ord-1" })

        // Subsequent order after success gets a fresh key
        vm.onEvent(CheckoutEvent.PlaceOrder)
        advanceUntilIdle()
        assertEquals(3, capturedKeys.size)
        assertNotEquals(capturedKeys[1], capturedKeys[2])
        job.cancel()
    }

    @Test
    fun `CheckoutViewModel disables RAZORPAY when unconfigured and verifies signature when configured`() = runTest {
        val addr = BuyerAddressDto(id = "addr-1", cityId = "city-udr", label = "Home", addressLine = "12 Lake Road", isDefault = true)
        val cart = CartDto(
            cartId = "c1",
            restaurantId = "r1",
            items = listOf(CartItem(id = "ci1", foodItemId = "f1", name = "Thali", price = 200.0, quantity = 1)),
            totalQuantity = 1,
            itemSubtotal = 200.0
        )
        coEvery { platformV1Repository.getCart() } returns cart
        coEvery { platformV1Repository.getBuyerAddresses() } returns listOf(addr)
        coEvery { platformV1Repository.getActiveCities() } returns listOf(CityDto(id = "city-udr", name = "Udaipur"))
        coEvery { platformV1Repository.getCheckoutQuote("addr-1") } returns CheckoutQuoteDto(totalAmount = 235.0)

        // Case 1: Unconfigured backend -> blocks RAZORPAY selection
        coEvery { platformV1Repository.getPaymentConfig() } returns PaymentConfigDto(onlinePaymentsEnabled = false, mode = "UNCONFIGURED")
        val unconfiguredVm = CheckoutViewModel(platformV1Repository, tokenManager, locationProviderHelper)
        advanceUntilIdle()
        unconfiguredVm.onEvent(CheckoutEvent.PaymentMethodChanged("RAZORPAY"))
        advanceUntilIdle()
        assertEquals("COD", unconfiguredVm.state.value.paymentMethod)

        // Case 2: Configured backend -> creates Razorpay order and verifies signature
        coEvery { platformV1Repository.getPaymentConfig() } returns PaymentConfigDto(onlinePaymentsEnabled = true, keyId = "rzp_test_1", mode = "TEST")
        coEvery { platformV1Repository.placeOrder(any(), any()) } returns Order(orderId = "ord-rzp", orderNumber = "OP-2002", paymentMethod = "RAZORPAY", paymentStatus = "PENDING", totalAmount = 235.0)
        coEvery { platformV1Repository.createRazorpayOrder("ord-rzp") } returns RazorpayOrderResponse(
            paymentId = "pay-1",
            orderId = "ord-rzp",
            gatewayOrderId = "order_rzp_1",
            amount = 235.0,
            amountPaise = 23500L,
            keyId = "rzp_test_1",
            status = "CREATED"
        )
        coEvery { platformV1Repository.verifyRazorpayPayment("ord-rzp", "order_rzp_1", "pay_rzp_1", "sig_1") } returns PaymentStatusDto(
            id = "pay-1",
            orderId = "ord-rzp",
            status = "CAPTURED"
        )

        val configuredVm = CheckoutViewModel(platformV1Repository, tokenManager, locationProviderHelper)
        advanceUntilIdle()
        configuredVm.onEvent(CheckoutEvent.PaymentMethodChanged("RAZORPAY"))
        assertEquals("RAZORPAY", configuredVm.state.value.paymentMethod)

        configuredVm.onEvent(CheckoutEvent.PlaceOrder)
        advanceUntilIdle()
        assertEquals("order_rzp_1", configuredVm.state.value.pendingRazorpayOrder?.gatewayOrderId)

        configuredVm.onEvent(CheckoutEvent.VerifyRazorpayPayment("order_rzp_1", "pay_rzp_1", "sig_1"))
        advanceUntilIdle()
        assertTrue(configuredVm.state.value.orderPlaced)
        assertNull(configuredVm.state.value.pendingRazorpayOrder)
        coVerify(exactly = 1) { platformV1Repository.verifyRazorpayPayment("ord-rzp", "order_rzp_1", "pay_rzp_1", "sig_1") }
    }

    @Test
    fun `HistoryViewModel submits delivered order review and marks order reviewed`() = runTest {
        every { tokenManager.isLoggedIn() } returns true
        val deliveredOrder = Order(orderId = "ord-del", restaurantName = "Lakeview", status = "DELIVERED", totalAmount = 320.0)
        coEvery { platformV1Repository.getMyOrders() } returns listOf(deliveredOrder)
        coEvery { platformV1Repository.submitOrderReview("ord-del", 5.0f, "Great food!", null) } returns OrderReviewDto(
            id = "rev-1",
            orderId = "ord-del",
            rating = 5.0f,
            comment = "Great food!"
        )
        val realtime = mockk<com.example.theoraclesplate.data.realtime.RealtimeEventClient>(relaxed = true)
        every { realtime.events } returns kotlinx.coroutines.flow.MutableSharedFlow()

        val vm = com.example.theoraclesplate.ui.history.viewmodel.HistoryViewModel(
            platformV1Repository,
            tokenManager,
            realtime
        )
        advanceUntilIdle()

        vm.onEvent(com.example.theoraclesplate.ui.history.viewmodel.HistoryEvent.SubmitReview("ord-del", 5.0f, "Great food!"))
        advanceUntilIdle()

        coVerify(exactly = 1) { platformV1Repository.submitOrderReview("ord-del", 5.0f, "Great food!", null) }
        assertTrue("ord-del" in vm.state.value.reviewedOrderIds)
    }
}
