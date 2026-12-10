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
class LoginViewModel @Inject constructor(
    private val authUseCases: AuthUseCases
) : ViewModel() {

    private val _state = mutableStateOf(LoginState())
    val state: State<LoginState> = _state

    private val _eventChannel = Channel<UiEvent>(Channel.BUFFERED)
    val eventFlow = _eventChannel.receiveAsFlow()

    fun onEvent(event: LoginEvent) {
        when (event) {
            is LoginEvent.EnteredEmail -> {
                _state.value = state.value.copy(email = event.value)
            }
            is LoginEvent.EnteredPassword -> {
                _state.value = state.value.copy(password = event.value)
            }
            is LoginEvent.EnteredName -> {
                _state.value = state.value.copy(name = event.value)
            }
            is LoginEvent.EnteredRole -> {
                _state.value = state.value.copy(role = event.value)
            }
            is LoginEvent.Login -> {
                if (state.value.isLoading) return
                viewModelScope.launch {
                    if (state.value.email.isBlank() || state.value.password.isBlank()) {
                        _eventChannel.send(UiEvent.ShowSnackbar("Please enter email and password"))
                        return@launch
                    }
                    _state.value = state.value.copy(isLoading = true)
                    try {
                        val authResult = authUseCases.loginUser(state.value.email, state.value.password)
                        val userId = authResult.toString()
                        val role = authUseCases.getUserRole(userId) ?: "buyer"
                        _eventChannel.send(UiEvent.LoginSuccess(role))
                    } catch (e: Exception) {
                        _eventChannel.send(UiEvent.ShowSnackbar(e.message ?: "Login failed"))
                    } finally {
                        _state.value = state.value.copy(isLoading = false)
                    }
                }
            }
            is LoginEvent.LoginWithGoogle -> {
                if (state.value.isLoading) return
                viewModelScope.launch {
                    _state.value = state.value.copy(isLoading = true)
                    try {
                        val result = authUseCases.loginWithGoogle(event.idToken).first()
                        result.onSuccess {
                            val userId = authUseCases.getCurrentUser()
                            if (userId != null) {
                                val role = authUseCases.getUserRole(userId) ?: "buyer"
                                _eventChannel.send(UiEvent.LoginSuccess(role))
                            } else {
                                _eventChannel.send(UiEvent.ShowSnackbar("Could not get user ID"))
                            }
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
            is LoginEvent.Signup -> {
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
                            "buyer"
                        ).first()
                        result.onSuccess { value ->
                            if (value == AuthRepositoryImpl.PENDING_APPROVAL_RESULT) {
                                _eventChannel.send(UiEvent.PendingApproval("Registration submitted! Your account is pending approval."))
                            } else {
                                _eventChannel.send(UiEvent.SignupSuccess)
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
        }
    }

    sealed class UiEvent {
        data class ShowSnackbar(val message: String) : UiEvent()
        data class PendingApproval(val message: String) : UiEvent()
        data class LoginSuccess(val role: String) : UiEvent()
        object SignupSuccess : UiEvent()
    }
}

data class LoginState(
    val name: String = "",
    val email: String = "",
    val password: String = "",
    val role: String = "buyer",
    val isLoading: Boolean = false
)

sealed class LoginEvent {
    data class EnteredEmail(val value: String) : LoginEvent()
    data class EnteredPassword(val value: String) : LoginEvent()
    data class EnteredName(val value: String) : LoginEvent()
    data class EnteredRole(val value: String) : LoginEvent()
    object Login : LoginEvent()
    object Signup : LoginEvent()
    data class LoginWithGoogle(val idToken: String) : LoginEvent()
}
