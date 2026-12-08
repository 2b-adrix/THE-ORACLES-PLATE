package com.example.theoraclesplate

import com.example.theoraclesplate.data.local.TokenManager
import com.example.theoraclesplate.ui.splash.viewmodel.SplashViewModel
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
class SplashViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var tokenManager: TokenManager

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        tokenManager = mockk(relaxed = true)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `logged out routes each flavor to its login screen`() = runTest {
        every { tokenManager.isLoggedIn() } returns false

        val vmBuyer = SplashViewModel(tokenManager)
        vmBuyer.checkUserStatus("buyer")
        advanceUntilIdle()
        assertEquals("login_screen", vmBuyer.navigationRoute.value)

        val vmSeller = SplashViewModel(tokenManager)
        vmSeller.checkUserStatus("seller")
        advanceUntilIdle()
        assertEquals("seller_login", vmSeller.navigationRoute.value)

        val vmDelivery = SplashViewModel(tokenManager)
        vmDelivery.checkUserStatus("delivery")
        advanceUntilIdle()
        assertEquals("delivery_login", vmDelivery.navigationRoute.value)

        val vmAdmin = SplashViewModel(tokenManager)
        vmAdmin.checkUserStatus("admin")
        advanceUntilIdle()
        assertEquals("admin_login", vmAdmin.navigationRoute.value)
    }

    @Test
    fun `logged in with matching role routes to flavor dashboard`() = runTest {
        every { tokenManager.isLoggedIn() } returns true
        every { tokenManager.hasRoleForFlavor("seller") } returns true

        val vm = SplashViewModel(tokenManager)
        vm.checkUserStatus("seller")
        advanceUntilIdle()

        assertEquals("seller_dashboard", vm.navigationRoute.value)
    }

    @Test
    fun `logged in with mismatched role clears tokens and routes to flavor login`() = runTest {
        every { tokenManager.isLoggedIn() } returns true
        every { tokenManager.hasRoleForFlavor("admin") } returns false

        val vm = SplashViewModel(tokenManager)
        vm.checkUserStatus("admin")
        advanceUntilIdle()

        verify { tokenManager.clearAll() }
        assertEquals("admin_login", vm.navigationRoute.value)
    }
}
