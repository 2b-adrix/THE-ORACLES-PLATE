package com.example.theoraclesplate

import com.example.theoraclesplate.data.local.TokenManager
import com.example.theoraclesplate.data.realtime.RealtimeEvent
import com.example.theoraclesplate.data.realtime.RealtimeEventClient
import com.example.theoraclesplate.data.repository.PlatformV1Repository
import com.example.theoraclesplate.model.CityDto
import com.example.theoraclesplate.model.Order
import com.example.theoraclesplate.model.RestaurantDto
import com.example.theoraclesplate.ui.seller.viewmodel.SellerDashboardViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SellerDashboardViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var platformV1Repository: PlatformV1Repository
    private lateinit var tokenManager: TokenManager
    private lateinit var realtimeEventClient: RealtimeEventClient

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        platformV1Repository = mockk(relaxed = true)
        tokenManager = mockk(relaxed = true)
        realtimeEventClient = mockk(relaxed = true)
        every { realtimeEventClient.events } returns MutableSharedFlow<RealtimeEvent>()
        every { tokenManager.getUserName() } returns "Meera Kitchen Owner"
        every { tokenManager.getUserId() } returns "seller-1"
        every { tokenManager.getSelectedRestaurantId() } returns null
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `loadSellerDashboard groups orders and calculates real commission and net earnings`() = runTest {
        val restaurant = RestaurantDto(
            id = "rest-1",
            ownerUserId = "seller-1",
            cityId = "city-udr",
            cityName = "Udaipur",
            name = "Mewar Spice",
            approvalStatus = "APPROVED",
            isOnline = true,
            commissionRate = 15.0
        )
        val orders = listOf(
            Order(orderId = "o1", status = "AWAITING_SELLER", totalAmount = 300.0),
            Order(orderId = "o2", status = "PREPARING", totalAmount = 400.0),
            Order(orderId = "o3", status = "READY_FOR_PICKUP", totalAmount = 500.0),
            Order(orderId = "o4", status = "DELIVERED", totalAmount = 1000.0)
        )
        coEvery { platformV1Repository.getActiveCities() } returns listOf(CityDto(id = "city-udr", name = "Udaipur"))
        coEvery { platformV1Repository.getSellerRestaurants() } returns listOf(restaurant)
        coEvery { platformV1Repository.getSellerOrders("rest-1", null) } returns orders

        val vm = SellerDashboardViewModel(platformV1Repository, tokenManager, realtimeEventClient)
        advanceUntilIdle()

        val state = vm.state.value
        assertEquals("rest-1", state.selectedRestaurant?.id)
        assertEquals(1, state.incomingOrders.size)
        assertEquals(1, state.preparingOrders.size)
        assertEquals(1, state.readyOrders.size)
        assertEquals(1, state.completedOrders.size)
        assertEquals(1000.0, state.grossOrderValue, 0.01)
        assertEquals(150.0, state.platformCommission, 0.01)
        assertEquals(850.0, state.netEarnings, 0.01)

        coEvery { platformV1Repository.sellerAcceptOrder("o1", 25) } returns orders[0].copy(status = "ACCEPTED")
        coEvery { platformV1Repository.sellerMarkPreparing("o1") } returns orders[0].copy(status = "PREPARING")
        coEvery { platformV1Repository.sellerMarkReady("o1") } returns orders[0].copy(status = "READY_FOR_PICKUP")

        vm.acceptOrder("o1", 25)
        advanceUntilIdle()
        vm.markPreparing("o1")
        advanceUntilIdle()
        vm.markReady("o1")
        advanceUntilIdle()

        coVerify(exactly = 1) { platformV1Repository.sellerAcceptOrder("o1", 25) }
        coVerify(exactly = 1) { platformV1Repository.sellerMarkPreparing("o1") }
        coVerify(exactly = 1) { platformV1Repository.sellerMarkReady("o1") }
    }
}
