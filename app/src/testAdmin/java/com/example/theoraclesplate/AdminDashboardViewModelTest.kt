package com.example.theoraclesplate

import com.example.theoraclesplate.data.local.TokenManager
import com.example.theoraclesplate.data.realtime.RealtimeConnectionState
import com.example.theoraclesplate.data.realtime.RealtimeEvent
import com.example.theoraclesplate.data.realtime.RealtimeEventClient
import com.example.theoraclesplate.data.repository.PlatformV1Repository
import com.example.theoraclesplate.domain.use_case.AdminUseCases
import com.example.theoraclesplate.model.CityDto
import com.example.theoraclesplate.model.DeliveryProfileDto
import com.example.theoraclesplate.model.Order
import com.example.theoraclesplate.model.RestaurantDto
import com.example.theoraclesplate.model.User
import com.example.theoraclesplate.model.UserRoleDto
import com.example.theoraclesplate.ui.admin.viewmodel.AdminDashboardViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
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
class AdminDashboardViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var platformV1Repository: PlatformV1Repository
    private lateinit var adminUseCases: AdminUseCases
    private lateinit var tokenManager: TokenManager
    private lateinit var realtimeEventClient: RealtimeEventClient

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        platformV1Repository = mockk(relaxed = true)
        adminUseCases = mockk(relaxed = true)
        tokenManager = mockk(relaxed = true)
        realtimeEventClient = mockk(relaxed = true)
        every { realtimeEventClient.events } returns MutableSharedFlow<RealtimeEvent>()
        every { realtimeEventClient.connectionState } returns MutableStateFlow(RealtimeConnectionState.DISCONNECTED)
        every { tokenManager.getUserName() } returns "Platform Admin"
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `loadDashboard computes real city metrics dispatch alerts and assigns driver`() = runTest {
        val cities = listOf(CityDto(id = "c1", name = "Udaipur", state = "Rajasthan", isActive = true))
        val restaurants = listOf(
            RestaurantDto(id = "r1", cityId = "c1", cityName = "Udaipur", name = "Spice Hub", approvalStatus = "APPROVED", isOnline = true),
            RestaurantDto(id = "r2", cityId = "c1", cityName = "Udaipur", name = "New Cafe", approvalStatus = "PENDING", isOnline = false)
        )
        val users = listOf(
            User(uid = "u1", name = "Buyer 1", role = "BUYER"),
            User(uid = "u2", name = "Seller 1", role = "SELLER", status = "pending", roles = listOf(UserRoleDto("SELLER", "PENDING")))
        )
        val orders = listOf(
            Order(orderId = "o1", cityId = "c1", status = "READY_FOR_PICKUP", dispatchAlert = true, totalAmount = 400.0),
            Order(orderId = "o2", cityId = "c1", status = "DELIVERED", totalAmount = 600.0)
        )
        val partners = listOf(
            DeliveryProfileDto(userId = "d1", name = "Driver One", cityId = "c1", kycStatus = "APPROVED", isOnline = true)
        )
        val tickets = listOf(
            com.example.theoraclesplate.model.SupportTicketDto(id = "t1", subject = "Help", status = "OPEN")
        )
        val logs = listOf(
            com.example.theoraclesplate.model.AuditLogDto(id = "a1", action = "CITY_CREATED", actorRole = "ADMIN")
        )

        coEvery { platformV1Repository.adminListCities() } returns cities
        coEvery { platformV1Repository.adminListSupportTickets(null) } returns tickets
        coEvery { platformV1Repository.adminListAuditLogs(null, null) } returns logs
        coEvery { platformV1Repository.adminListRestaurants(null, null) } returns restaurants
        coEvery { platformV1Repository.adminListUsers(null, null) } returns users
        coEvery { platformV1Repository.adminListOrders(null, null) } returns orders
        coEvery { platformV1Repository.adminListDeliveryPartners(null, null) } returns partners
        coEvery { platformV1Repository.adminAssignDriver("o1", "d1", "Manual override") } returns orders[0].copy(deliveryPersonId = "d1")
        coEvery { platformV1Repository.adminCreateCity(any()) } returns CityDto(id = "c2", name = "Jaipur", state = "Rajasthan", isActive = true)
        coEvery { platformV1Repository.adminToggleCityStatus("c1", false) } returns cities[0].copy(isActive = false)
        coEvery { platformV1Repository.adminUpdateSupportTicketStatus("t1", "RESOLVED", null) } returns tickets[0].copy(status = "RESOLVED")

        val vm = AdminDashboardViewModel(
            platformV1Repository,
            adminUseCases,
            tokenManager,
            realtimeEventClient
        )
        advanceUntilIdle()

        val state = vm.state.value
        assertEquals(1, state.dispatchAlertsCount)
        assertEquals(600.0, state.totalRevenue, 0.01)
        assertEquals(1, state.pendingRestaurants.size)
        assertEquals(1, state.cities.size)
        assertEquals(2, state.cities[0].totalOrdersCount)
        assertEquals(1, state.openSupportTicketsCount)
        assertEquals(1, state.auditLogs.size)

        vm.assignDriver("o1", "d1", "Manual override")
        advanceUntilIdle()
        coVerify(exactly = 1) { platformV1Repository.adminAssignDriver("o1", "d1", "Manual override") }

        coEvery { platformV1Repository.adminGenerateSettlements(any()) } returns emptyList()
        vm.generateSellerSettlements()
        advanceUntilIdle()
        coVerify(exactly = 1) { platformV1Repository.adminGenerateSettlements(any()) }

        vm.createCity("Jaipur", "Rajasthan", "India", 26.91, 75.78, true)
        advanceUntilIdle()
        coVerify(exactly = 1) { platformV1Repository.adminCreateCity(any()) }

        vm.toggleCityStatus("c1", false)
        advanceUntilIdle()
        coVerify(exactly = 1) { platformV1Repository.adminToggleCityStatus("c1", false) }

        vm.updateSupportTicketStatus("t1", "RESOLVED")
        advanceUntilIdle()
        coVerify(exactly = 1) { platformV1Repository.adminUpdateSupportTicketStatus("t1", "RESOLVED", null) }
    }
}
