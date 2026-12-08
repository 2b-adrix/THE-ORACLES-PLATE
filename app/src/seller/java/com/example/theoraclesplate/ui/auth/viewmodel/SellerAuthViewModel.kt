package com.example.theoraclesplate.ui.auth.viewmodel

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.theoraclesplate.data.repository.AuthRepositoryImpl
import com.example.theoraclesplate.domain.use_case.AuthUseCases
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SellerAuthViewModel @Inject constructor(
    private val authUseCases: AuthUseCases
) : ViewModel() {

    private val _state = mutableStateOf(SellerAuthState())
    val state: State<SellerAuthState> = _state

    private val _eventFlow = MutableSharedFlow<UiEvent>()
    val eventFlow = _eventFlow.asSharedFlow()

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
                viewModelScope.launch {
                    _state.value = state.value.copy(isLoading = true)
                    try {
                        authUseCases.loginUser(state.value.email, state.value.password)
                        _eventFlow.emit(UiEvent.AuthSuccess)
                    } catch (e: Exception) {
                        _eventFlow.emit(UiEvent.ShowSnackbar(e.message ?: "Login failed"))
                    } finally {
                        _state.value = state.value.copy(isLoading = false)
                    }
                }
            }
            is SellerAuthEvent.Signup -> {
                viewModelScope.launch {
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
                                _eventFlow.emit(UiEvent.PendingApproval("Registration submitted! Your seller account is pending admin approval."))
                            } else {
                                _eventFlow.emit(UiEvent.AuthSuccess)
                            }
                        }.onFailure { err ->
                            _eventFlow.emit(UiEvent.ShowSnackbar(err.message ?: "Signup failed"))
                        }
                    } catch (e: Exception) {
                        _eventFlow.emit(UiEvent.ShowSnackbar(e.message ?: "Unknown error"))
                    } finally {
                        _state.value = state.value.copy(isLoading = false)
                    }
                }
            }
            is SellerAuthEvent.LoginWithGoogle -> {
                viewModelScope.launch {
                    _state.value = state.value.copy(isLoading = true)
                    try {
                        val result = authUseCases.loginWithGoogle(event.idToken).first()
                        result.onSuccess {
                            _eventFlow.emit(UiEvent.AuthSuccess)
                        }.onFailure { err ->
                            _eventFlow.emit(UiEvent.ShowSnackbar(err.message ?: "Google Sign-In failed"))
                        }
                    } catch (e: Exception) {
                        _eventFlow.emit(UiEvent.ShowSnackbar(e.message ?: "Unknown error"))
                    } finally {
                        _state.value = state.value.copy(isLoading = false)
                    }
                }
            }
            is SellerAuthEvent.Logout -> {
                viewModelScope.launch {
                    authUseCases.logoutUser()
                    _eventFlow.emit(UiEvent.LogoutSuccess)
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
