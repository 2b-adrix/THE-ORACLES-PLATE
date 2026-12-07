package com.example.theoraclesplate.ui.splash.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.theoraclesplate.data.local.TokenManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SplashViewModel @Inject constructor(
    private val tokenManager: TokenManager
) : ViewModel() {

    private val _navigationRoute = MutableStateFlow<String?>(null)
    val navigationRoute = _navigationRoute.asStateFlow()

    fun checkUserStatus() {
        viewModelScope.launch {
            if (tokenManager.isLoggedIn()) {
                // Navigate to appropriate dashboard based on role
                when (tokenManager.getUserRole()) {
                    "admin"    -> _navigationRoute.value = "admin_dashboard"
                    "seller"   -> _navigationRoute.value = "seller_dashboard"
                    "delivery" -> _navigationRoute.value = "delivery_dashboard"
                    else       -> _navigationRoute.value = "home"
                }
            } else {
                _navigationRoute.value = "start"
            }
        }
    }
}
