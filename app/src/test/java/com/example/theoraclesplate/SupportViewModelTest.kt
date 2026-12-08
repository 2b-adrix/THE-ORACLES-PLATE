package com.example.theoraclesplate

import com.example.theoraclesplate.data.local.TokenManager
import com.example.theoraclesplate.data.realtime.RealtimeEvent
import com.example.theoraclesplate.data.realtime.RealtimeEventClient
import com.example.theoraclesplate.data.repository.PlatformV1Repository
import com.example.theoraclesplate.model.SupportTicketDto
import com.example.theoraclesplate.ui.support.SupportViewModel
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
class SupportViewModelTest {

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
        every { tokenManager.isLoggedIn() } returns true
        every { realtimeEventClient.events } returns MutableSharedFlow<RealtimeEvent>()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `SupportViewModel loads tickets and submits a new ticket`() = runTest {
        val existing = SupportTicketDto(id = "t1", category = "ORDER_ISSUE", subject = "Late delivery", description = "Delayed 15m", status = "OPEN")
        val created = SupportTicketDto(id = "t2", category = "PAYMENT_ISSUE", orderId = "o9", subject = "Refund query", description = "Need status", status = "OPEN")
        coEvery { platformV1Repository.getMySupportTickets() } returns listOf(existing)
        coEvery { platformV1Repository.createSupportTicket("PAYMENT_ISSUE", "o9", "Refund query", "Need status") } returns created

        val vm = SupportViewModel(platformV1Repository, tokenManager, realtimeEventClient)
        advanceUntilIdle()
        assertEquals(1, vm.state.value.tickets.size)

        vm.submitTicket("PAYMENT_ISSUE", "o9", "Refund query", "Need status")
        advanceUntilIdle()

        coVerify(exactly = 1) { platformV1Repository.createSupportTicket("PAYMENT_ISSUE", "o9", "Refund query", "Need status") }
        assertEquals(2, vm.state.value.tickets.size)
        assertEquals("t2", vm.state.value.tickets.first().id)
        assertTrue(vm.state.value.actionMessage?.contains("submitted") == true)
    }
}
