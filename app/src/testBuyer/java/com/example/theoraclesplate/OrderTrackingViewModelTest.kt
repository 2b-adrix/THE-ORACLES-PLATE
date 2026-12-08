package com.example.theoraclesplate

import com.example.theoraclesplate.buyer.ui.tracking.OrderTrackingViewModel
import com.example.theoraclesplate.data.realtime.RealtimeConnectionState
import com.example.theoraclesplate.data.realtime.RealtimeEvent
import com.example.theoraclesplate.data.realtime.RealtimeEventClient
import com.example.theoraclesplate.data.repository.PlatformV1Repository
import com.example.theoraclesplate.model.Order
import com.example.theoraclesplate.model.OrderTrackingDto
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OrderTrackingViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `OrderTrackingViewModel updates driver coordinates immediately from WS DRIVER_LOCATION event`() = runTest {
        val repo = mockk<PlatformV1Repository>(relaxed = true)
        val wsClient = mockk<RealtimeEventClient>(relaxed = true)
        val eventsFlow = MutableSharedFlow<RealtimeEvent>(extraBufferCapacity = 8)
        val connFlow = MutableStateFlow(RealtimeConnectionState.CONNECTED)

        every { wsClient.events } returns eventsFlow
        every { wsClient.connectionState } returns connFlow

        val terminalOrder = Order(
            orderId = "ord-99",
            orderNumber = "OP-99",
            status = "DELIVERED",
            restaurantName = "Lakeview Spice",
            deliveryPersonId = "drv-1"
        )
        val initialTracking = OrderTrackingDto(
            orderId = "ord-99",
            orderNumber = "OP-99",
            status = "OUT_FOR_DELIVERY",
            restaurantName = "Lakeview Spice",
            pickupLat = 24.5800,
            pickupLng = 73.7100,
            deliveryLat = 24.5900,
            deliveryLng = 73.7200,
            deliveryPersonId = "drv-1",
            driverLat = 24.5810,
            driverLng = 73.7110
        )

        coEvery { repo.getOrderById("ord-99") } returns terminalOrder
        coEvery { repo.getOrderTracking("ord-99") } returns initialTracking

        val vm = OrderTrackingViewModel(repo, wsClient)
        vm.startTracking("ord-99")
        runCurrent()

        assertEquals(24.5810, vm.state.value.tracking?.driverLat ?: 0.0, 0.0001)

        eventsFlow.emit(
            RealtimeEvent(
                eventId = "e1",
                eventType = "DRIVER_LOCATION",
                aggregateId = "drv-1",
                payload = mapOf(
                    "driverUserId" to "drv-1",
                    "lat" to 24.5877,
                    "lng" to 73.7188,
                    "activeOrderIds" to listOf("ord-99")
                )
            )
        )
        runCurrent()

        assertEquals(24.5877, vm.state.value.tracking?.driverLat ?: 0.0, 0.0001)
        assertEquals(73.7188, vm.state.value.tracking?.driverLng ?: 0.0, 0.0001)
        advanceUntilIdle()
    }
}
