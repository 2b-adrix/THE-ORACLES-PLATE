package com.example.theoraclesplate

import com.example.theoraclesplate.data.repository.AuthRepositoryImpl
import com.example.theoraclesplate.domain.repository.AuthRepository
import com.example.theoraclesplate.domain.use_case.*
import com.example.theoraclesplate.ui.auth.viewmodel.SellerAuthEvent
import com.example.theoraclesplate.ui.auth.viewmodel.SellerAuthViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SellerAuthViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var authRepo: AuthRepository
    private lateinit var authUseCases: AuthUseCases

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        authRepo = mockk(relaxed = true)
        authUseCases = AuthUseCases(
            loginUser = LoginUserUseCase(authRepo),
            signupUser = SignupUserUseCase(authRepo),
            logoutUser = LogoutUserUseCase(authRepo),
            getCurrentUser = GetCurrentUserUseCase(authRepo),
            loginWithGoogle = LoginWithGoogleUseCase(authRepo),
            createUser = CreateUserUseCase(authRepo),
            getUserRole = GetUserRoleUseCase(authRepo)
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `seller signup buffers and delivers PendingApproval navigation event`() = runTest {
        coEvery {
            authRepo.signup("seller@test.com", "secret123", "Seller One", "seller")
        } returns flowOf(Result.success(AuthRepositoryImpl.PENDING_APPROVAL_RESULT))

        val vm = SellerAuthViewModel(authUseCases)
        vm.onEvent(SellerAuthEvent.EnteredName("Seller One"))
        vm.onEvent(SellerAuthEvent.EnteredEmail("seller@test.com"))
        vm.onEvent(SellerAuthEvent.EnteredPassword("secret123"))
        vm.onEvent(SellerAuthEvent.Signup)
        advanceUntilIdle()

        coVerify(exactly = 1) { authRepo.signup("seller@test.com", "secret123", "Seller One", "seller") }
        val event = vm.eventFlow.first()
        assertTrue(event is SellerAuthViewModel.UiEvent.PendingApproval)
    }

    @Test
    fun `seller signup delivers AuthSuccess when immediately approved`() = runTest {
        coEvery {
            authRepo.signup("seller@test.com", "secret123", "Seller One", "seller")
        } returns flowOf(Result.success("usr-seller"))

        val vm = SellerAuthViewModel(authUseCases)
        vm.onEvent(SellerAuthEvent.EnteredName("Seller One"))
        vm.onEvent(SellerAuthEvent.EnteredEmail("seller@test.com"))
        vm.onEvent(SellerAuthEvent.EnteredPassword("secret123"))
        vm.onEvent(SellerAuthEvent.Signup)
        advanceUntilIdle()

        val event = vm.eventFlow.first()
        assertTrue(event is SellerAuthViewModel.UiEvent.AuthSuccess)
    }
}
