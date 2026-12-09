package com.example.theoraclesplate

import com.example.theoraclesplate.data.local.TokenManager
import com.example.theoraclesplate.data.location.LocationProviderHelper
import com.example.theoraclesplate.data.realtime.RealtimeEvent
import com.example.theoraclesplate.data.realtime.RealtimeEventClient
import com.example.theoraclesplate.data.repository.PlatformV1Repository
import com.example.theoraclesplate.model.DeliveryAssignmentDto
import com.example.theoraclesplate.model.DeliveryEarningsDto
import com.example.theoraclesplate.model.DeliveryProfileDto
import com.example.theoraclesplate.model.Order
import com.example.theoraclesplate.ui.delivery.viewmodel.DeliveryDashboardViewModel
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DeliveryDashboardViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var platformV1Repository: PlatformV1Repository
    private lateinit var tokenManager: TokenManager
    private lateinit var realtimeEventClient: RealtimeEventClient
    private lateinit var locationProviderHelper: LocationProviderHelper

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        platformV1Repository = mockk(relaxed = true)
        tokenManager = mockk(relaxed = true)
        realtimeEventClient = mockk(relaxed = true)
        locationProviderHelper = mockk(relaxed = true)
        every { realtimeEventClient.events } returns MutableSharedFlow<RealtimeEvent>()
        every { locationProviderHelper.hasLocationPermission() } returns false
        every { tokenManager.getUserName() } returns "Vikram Rider"
        every { tokenManager.getUserEmail() } returns "vikram@test.com"
        every { tokenManager.getUserId() } returns "driver-1"
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `acceptOffer and completeDelivery pass COD cash amount and refresh metrics`() = runTest {
        val profile = DeliveryProfileDto(
            userId = "driver-1",
            name = "Vikram Rider",
            kycStatus = "APPROVED",
            isOnline = true,
            vehicleType = "Bike",
            vehicleNumber = "RJ27-AB-1234",
            licenseNumber = "DL-9988"
        )
        val offer = DeliveryAssignmentDto(
            id = "asg-1",
            orderId = "ord-1",
            orderNumber = "OP-500",
            restaurantName = "Mewar Spice",
            paymentMethod = "COD",
            orderTotal = 320.0,
            status = "OFFERED"
        )
        val earnings = DeliveryEarningsDto(
            completedDeliveries = 4,
            grossEarnings = 180.0,
            codCashCollected = 950.0,
            pendingPayout = 180.0
        )

        coEvery { platformV1Repository.getDeliveryProfile() } returns profile
        coEvery { platformV1Repository.getDeliveryOffers() } returns listOf(offer)
        coEvery { platformV1Repository.getActiveAssignments() } returns emptyList()
        coEvery { platformV1Repository.getAssignmentHistory() } returns emptyList()
        coEvery { platformV1Repository.getDeliveryEarnings() } returns earnings
        coEvery { platformV1Repository.acceptAssignment("asg-1") } returns offer.copy(status = "ACCEPTED")
        coEvery { platformV1Repository.completeDelivery("ord-1", "482910", 320.0) } returns Order(orderId = "ord-1", status = "DELIVERED")

        val vm = DeliveryDashboardViewModel(
            platformV1Repository,
            tokenManager,
            realtimeEventClient,
            locationProviderHelper
        )
        advanceUntilIdle()

        assertTrue(vm.state.value.isOnline)
        assertEquals(1, vm.state.value.offers.size)
        assertEquals(950.0, vm.state.value.cashCollectedToday, 0.01)

        vm.acceptOffer("asg-1")
        advanceUntilIdle()
        coVerify(exactly = 1) { platformV1Repository.acceptAssignment("asg-1") }

        // Blank or non-6-digit OTP must be rejected client-side without calling repository
        vm.completeDelivery("ord-1", "", 320.0)
        advanceUntilIdle()
        coVerify(exactly = 0) { platformV1Repository.completeDelivery(any(), any(), any()) }
        assertTrue(vm.state.value.errorMessage?.contains("6-digit delivery OTP") == true)

        vm.completeDelivery("ord-1", "482910", 320.0)
        advanceUntilIdle()
        coVerify(exactly = 1) { platformV1Repository.completeDelivery("ord-1", "482910", 320.0) }
    }
}
