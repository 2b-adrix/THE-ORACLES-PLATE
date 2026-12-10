package com.example.theoraclesplate.ui.auth.viewmodel

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.theoraclesplate.domain.use_case.AuthUseCases
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AdminAuthViewModel @Inject constructor(
    private val authUseCases: AuthUseCases
) : ViewModel() {

    private val _state = mutableStateOf(AdminAuthState())
    val state: State<AdminAuthState> = _state

    private val _eventChannel = Channel<UiEvent>(Channel.BUFFERED)
    val eventFlow = _eventChannel.receiveAsFlow()

    fun onEvent(event: AdminAuthEvent) {
        when (event) {
            is AdminAuthEvent.EnteredEmail -> {
                _state.value = state.value.copy(email = event.value)
            }

            is AdminAuthEvent.EnteredPassword -> {
                _state.value = state.value.copy(password = event.value)
            }

            is AdminAuthEvent.Login -> {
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
                        val role = authUseCases.getUserRole(userId)
                        if (role.equals("admin", ignoreCase = true)) {
                            _eventChannel.send(UiEvent.AuthSuccess)
                        } else {
                            authUseCases.logoutUser()
                            _eventChannel.send(UiEvent.ShowSnackbar("Access denied: Not an admin"))
                        }
                    } catch (e: Exception) {
                        _eventChannel.send(UiEvent.ShowSnackbar(e.message ?: "Unknown error"))
                    } finally {
                        _state.value = state.value.copy(isLoading = false)
                    }
                }
            }

            is AdminAuthEvent.Logout -> {
                viewModelScope.launch {
                    authUseCases.logoutUser()
                    _eventChannel.send(UiEvent.LogoutSuccess)
                }
            }
        }
    }

    sealed class UiEvent {
        data class ShowSnackbar(val message: String) : UiEvent()
        object AuthSuccess : UiEvent()
        object LogoutSuccess : UiEvent()
    }
}

data class AdminAuthState(
    val email: String = "",
    val password: String = "",
    val isLoading: Boolean = false
)

sealed class AdminAuthEvent {
    data class EnteredEmail(val value: String) : AdminAuthEvent()
    data class EnteredPassword(val value: String) : AdminAuthEvent()
    object Login : AdminAuthEvent()
    object Logout : AdminAuthEvent()
}
