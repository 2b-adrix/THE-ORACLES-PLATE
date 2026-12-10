package com.example.theoraclesplate.ui.auth.viewmodel

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.theoraclesplate.data.repository.AuthRepositoryImpl
import com.example.theoraclesplate.domain.use_case.AuthUseCases
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SellerAuthViewModel @Inject constructor(
    private val authUseCases: AuthUseCases
) : ViewModel() {

    private val _state = mutableStateOf(SellerAuthState())
    val state: State<SellerAuthState> = _state

    private val _eventChannel = Channel<UiEvent>(Channel.BUFFERED)
    val eventFlow = _eventChannel.receiveAsFlow()

    fun onEvent(event: SellerAuthEvent) {
        when (event) {
            is SellerAuthEvent.EnteredEmail -> {
                _state.value = state.value.copy(email = event.value)
            }
            is SellerAuthEvent.EnteredPassword -> {
                _state.value = state.value.copy(password = event.value)
            }
            is SellerAuthEvent.EnteredName -> {
                _state.value = state.value.copy(name = event.value)
            }
            is SellerAuthEvent.Login -> {
                if (state.value.isLoading) return
                viewModelScope.launch {
                    if (state.value.email.isBlank() || state.value.password.isBlank()) {
                        _eventChannel.send(UiEvent.ShowSnackbar("Please enter email and password"))
                        return@launch
                    }
                    _state.value = state.value.copy(isLoading = true)
                    try {
                        authUseCases.loginUser(state.value.email, state.value.password)
                        _eventChannel.send(UiEvent.AuthSuccess)
                    } catch (e: Exception) {
                        _eventChannel.send(UiEvent.ShowSnackbar(e.message ?: "Login failed"))
                    } finally {
                        _state.value = state.value.copy(isLoading = false)
                    }
                }
            }
            is SellerAuthEvent.Signup -> {
                if (state.value.isLoading) return
                viewModelScope.launch {
                    if (state.value.name.isBlank() || state.value.email.isBlank() || state.value.password.length < 6) {
                        _eventChannel.send(UiEvent.ShowSnackbar("Enter full name, email, and a password of at least 6 characters"))
                        return@launch
                    }
                    _state.value = state.value.copy(isLoading = true)
                    try {
                        val result = authUseCases.signupUser(
                            state.value.email,
                            state.value.password,
                            state.value.name,
                            "seller"
                        ).first()
                        result.onSuccess { value ->
                            if (value == AuthRepositoryImpl.PENDING_APPROVAL_RESULT) {
                                _eventChannel.send(UiEvent.PendingApproval("Registration submitted! Your seller account is pending admin approval."))
                            } else {
                                _eventChannel.send(UiEvent.AuthSuccess)
                            }
                        }.onFailure { err ->
                            _eventChannel.send(UiEvent.ShowSnackbar(err.message ?: "Signup failed"))
                        }
                    } catch (e: Exception) {
                        _eventChannel.send(UiEvent.ShowSnackbar(e.message ?: "Unknown error"))
                    } finally {
                        _state.value = state.value.copy(isLoading = false)
                    }
                }
            }
            is SellerAuthEvent.LoginWithGoogle -> {
                if (state.value.isLoading) return
                viewModelScope.launch {
                    _state.value = state.value.copy(isLoading = true)
                    try {
                        val result = authUseCases.loginWithGoogle(event.idToken).first()
                        result.onSuccess {
                            _eventChannel.send(UiEvent.AuthSuccess)
                        }.onFailure { err ->
                            _eventChannel.send(UiEvent.ShowSnackbar(err.message ?: "Google Sign-In failed"))
                        }
                    } catch (e: Exception) {
                        _eventChannel.send(UiEvent.ShowSnackbar(e.message ?: "Unknown error"))
                    } finally {
                        _state.value = state.value.copy(isLoading = false)
                    }
                }
            }
            is SellerAuthEvent.Logout -> {
                viewModelScope.launch {
                    authUseCases.logoutUser()
                    _eventChannel.send(UiEvent.LogoutSuccess)
                }
            }
        }
    }

    sealed class UiEvent {
        data class ShowSnackbar(val message: String) : UiEvent()
        data class PendingApproval(val message: String) : UiEvent()
        object AuthSuccess : UiEvent()
        object LogoutSuccess : UiEvent()
    }
}

data class SellerAuthState(
    val name: String = "",
    val email: String = "",
    val password: String = "",
    val isLoading: Boolean = false
)

sealed class SellerAuthEvent {
    data class EnteredName(val value: String) : SellerAuthEvent()
    data class EnteredEmail(val value: String) : SellerAuthEvent()
    data class EnteredPassword(val value: String) : SellerAuthEvent()
    data class LoginWithGoogle(val idToken: String) : SellerAuthEvent()
    object Login : SellerAuthEvent()
    object Signup : SellerAuthEvent()
    object Logout : SellerAuthEvent()
}
