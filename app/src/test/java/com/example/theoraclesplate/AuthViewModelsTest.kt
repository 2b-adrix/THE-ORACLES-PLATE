package com.example.theoraclesplate

import com.example.theoraclesplate.domain.repository.AuthRepository
import com.example.theoraclesplate.domain.use_case.*
import com.example.theoraclesplate.ui.auth.viewmodel.LoginEvent
import com.example.theoraclesplate.ui.auth.viewmodel.LoginViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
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
class AuthViewModelsTest {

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
    fun `buyer signup collects flow and emits SignupSuccess on success`() = runTest {
        coEvery { authRepo.signup("buyer@test.com", "secret123", "Buyer", "buyer") } returns flowOf(Result.success("u1"))

        val vm = LoginViewModel(authUseCases)
        val events = mutableListOf<LoginViewModel.UiEvent>()
        val job = launch { vm.eventFlow.collect { events.add(it) } }

        vm.onEvent(LoginEvent.EnteredName("Buyer"))
        vm.onEvent(LoginEvent.EnteredEmail("buyer@test.com"))
        vm.onEvent(LoginEvent.EnteredPassword("secret123"))
        vm.onEvent(LoginEvent.Signup)
        advanceUntilIdle()

        coVerify(exactly = 1) { authRepo.signup("buyer@test.com", "secret123", "Buyer", "buyer") }
        assertTrue(events.any { it is LoginViewModel.UiEvent.SignupSuccess })
        job.cancel()
    }

    @Test
    fun `buyer signup emits ShowSnackbar on failure`() = runTest {
        coEvery { authRepo.signup(any(), any(), any(), any()) } returns flowOf(Result.failure(RuntimeException("Email in use")))

        val vm = LoginViewModel(authUseCases)
        val events = mutableListOf<LoginViewModel.UiEvent>()
        val job = launch { vm.eventFlow.collect { events.add(it) } }

        vm.onEvent(LoginEvent.EnteredName("Buyer"))
        vm.onEvent(LoginEvent.EnteredEmail("dup@test.com"))
        vm.onEvent(LoginEvent.EnteredPassword("secret123"))
        vm.onEvent(LoginEvent.Signup)
        advanceUntilIdle()

        assertTrue(events.any { it is LoginViewModel.UiEvent.ShowSnackbar && it.message.contains("Email in use") })
        job.cancel()
    }
}
