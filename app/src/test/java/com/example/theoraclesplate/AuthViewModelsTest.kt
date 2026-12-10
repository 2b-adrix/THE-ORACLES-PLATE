package com.example.theoraclesplate

import com.example.theoraclesplate.data.local.TokenManager
import com.example.theoraclesplate.data.remote.OracleApiService
import com.example.theoraclesplate.data.repository.AuthRepositoryImpl
import com.example.theoraclesplate.domain.repository.AuthRepository
import com.example.theoraclesplate.domain.use_case.*
import com.example.theoraclesplate.model.AuthResponse
import com.example.theoraclesplate.notifications.PushNotificationManager
import com.example.theoraclesplate.ui.auth.viewmodel.LoginEvent
import com.example.theoraclesplate.ui.auth.viewmodel.LoginViewModel
import com.google.gson.Gson
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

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
    fun `buyer signup buffered channel delivers SignupSuccess even if emitted before collector subscribes`() = runTest {
        coEvery { authRepo.signup("buyer@test.com", "secret123", "Buyer", "buyer") } returns flowOf(Result.success("u1"))

        val vm = LoginViewModel(authUseCases)
        vm.onEvent(LoginEvent.EnteredName("Buyer"))
        vm.onEvent(LoginEvent.EnteredEmail("buyer@test.com"))
        vm.onEvent(LoginEvent.EnteredPassword("secret123"))
        vm.onEvent(LoginEvent.Signup)
        advanceUntilIdle()

        val firstEvent = vm.eventFlow.first()
        assertTrue(firstEvent is LoginViewModel.UiEvent.SignupSuccess)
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

    @Test
    fun `buyer signup validates blank name or email without hitting repo`() = runTest {
        val vm = LoginViewModel(authUseCases)
        val events = mutableListOf<LoginViewModel.UiEvent>()
        val job = launch { vm.eventFlow.collect { events.add(it) } }

        vm.onEvent(LoginEvent.EnteredName("   "))
        vm.onEvent(LoginEvent.EnteredEmail("buyer@test.com"))
        vm.onEvent(LoginEvent.EnteredPassword("secret123"))
        vm.onEvent(LoginEvent.Signup)
        advanceUntilIdle()

        coVerify(exactly = 0) { authRepo.signup(any(), any(), any(), any()) }
        assertTrue(events.any { it is LoginViewModel.UiEvent.ShowSnackbar })
        job.cancel()
    }

    @Test
    fun `AuthRepositoryImpl signup handles nullable Gson fields cleanly for buyer and pending seller`() = runTest {
        val gson = Gson()
        val buyerJson = """
            {
              "token": "jwt-123",
              "accessToken": "jwt-123",
              "refreshToken": null,
              "uid": "usr-1",
              "id": "usr-1",
              "email": "b@test.com",
              "name": "Buyer",
              "role": "buyer",
              "status": null,
              "profileImage": null,
              "roles": null
            }
        """.trimIndent()
        val buyerAuth = gson.fromJson(buyerJson, AuthResponse::class.java)

        val api = mockk<OracleApiService>()
        val tokenManager = mockk<TokenManager>(relaxed = true)
        val pushManager = mockk<PushNotificationManager>(relaxed = true)
        coEvery { api.registerV1(any()) } returns buyerAuth

        val repo = AuthRepositoryImpl(api, tokenManager, pushManager)
        val buyerResult = repo.signup("b@test.com", "secret123", "Buyer", "buyer").first()
        assertTrue(buyerResult.isSuccess)
        assertEquals("usr-1", buyerResult.getOrNull())
        verify { tokenManager.saveToken("jwt-123") }
        verify { tokenManager.saveRoles(listOf("buyer")) }

        val pendingSellerJson = """
            {
              "token": "",
              "accessToken": "",
              "refreshToken": null,
              "uid": "usr-2",
              "id": "usr-2",
              "email": "s@test.com",
              "name": "Seller",
              "role": "seller",
              "status": "pending",
              "profileImage": null,
              "roles": []
            }
        """.trimIndent()
        coEvery { api.registerV1(any()) } returns gson.fromJson(pendingSellerJson, AuthResponse::class.java)
        val sellerResult = repo.signup("s@test.com", "secret123", "Seller", "seller").first()
        assertTrue(sellerResult.isSuccess)
        assertEquals(AuthRepositoryImpl.PENDING_APPROVAL_RESULT, sellerResult.getOrNull())
    }

    @Test
    fun `AuthRepositoryImpl signup parses server error message from HttpException`() = runTest {
        val api = mockk<OracleApiService>()
        val tokenManager = mockk<TokenManager>(relaxed = true)
        val pushManager = mockk<PushNotificationManager>(relaxed = true)
        val errBody = """{"status":409,"error":"EMAIL_IN_USE","message":"Email is already registered"}"""
            .toResponseBody("application/json".toMediaType())
        coEvery { api.registerV1(any()) } throws HttpException(Response.error<AuthResponse>(409, errBody))

        val repo = AuthRepositoryImpl(api, tokenManager, pushManager)
        val result = repo.signup("dup@test.com", "secret123", "Dup", "buyer").first()
        assertTrue(result.isFailure)
        assertEquals("Email is already registered", result.exceptionOrNull()?.message)
    }
}
