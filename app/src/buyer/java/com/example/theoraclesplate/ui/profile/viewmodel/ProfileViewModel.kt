package com.example.theoraclesplate.ui.profile.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.theoraclesplate.data.local.TokenManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProfileState(
    val userId: String = "",
    val userName: String = "",
    val userEmail: String = "",
    val userRole: String = "buyer",
    val profileImage: String = ""
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val tokenManager: TokenManager
) : ViewModel() {

    private val _state = MutableStateFlow(ProfileState())
    val state = _state.asStateFlow()

    init {
        loadProfile()
    }

    private fun loadProfile() {
        _state.value = ProfileState(
            userId = tokenManager.getUserId() ?: "",
            userName = tokenManager.getUserName() ?: "Buyer User",
            userEmail = tokenManager.getUserEmail() ?: "buyer@example.com",
            userRole = tokenManager.getUserRole() ?: "buyer",
            profileImage = tokenManager.getProfileImage() ?: ""
        )
    }

    fun logout() {
        viewModelScope.launch {
            tokenManager.clearAll()
        }
    }
}
