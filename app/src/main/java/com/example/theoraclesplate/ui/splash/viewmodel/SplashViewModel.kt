package com.example.theoraclesplate.ui.splash.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.theoraclesplate.BuildConfig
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

    fun checkUserStatus(flavor: String = BuildConfig.FLAVOR) {
        viewModelScope.launch {
            val loggedIn = tokenManager.isLoggedIn()
            if (loggedIn && tokenManager.hasRoleForFlavor(flavor)) {
                _navigationRoute.value = when (flavor) {
                    "admin" -> "admin_dashboard"
                    "seller" -> "seller_dashboard"
                    "delivery" -> "delivery_dashboard"
                    else -> "home"
                }
            } else {
                if (loggedIn) {
                    tokenManager.clearAll()
                }
                _navigationRoute.value = when (flavor) {
                    "admin" -> "admin_login"
                    "seller" -> "seller_login"
                    "delivery" -> "delivery_login"
                    else -> "login_screen"
                }
            }
        }
    }
}
