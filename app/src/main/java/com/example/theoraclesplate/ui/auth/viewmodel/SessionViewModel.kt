package com.example.theoraclesplate.ui.auth.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.theoraclesplate.data.local.TokenManager
import com.example.theoraclesplate.data.repository.PlatformV1Repository
import com.example.theoraclesplate.notifications.PushNotificationManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SessionViewModel @Inject constructor(
    val tokenManager: TokenManager,
    val pushNotificationManager: PushNotificationManager,
    private val platformV1Repository: PlatformV1Repository
) : ViewModel() {

    suspend fun requestPasswordReset(email: String): String {
        return platformV1Repository.forgotPassword(email)
    }

    suspend fun confirmPasswordReset(token: String, newPassword: String): String {
        return platformV1Repository.resetPassword(token, newPassword)
    }

    fun deleteAccount(
        password: String,
        reason: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                platformV1Repository.deleteAccount(password, reason)
                runCatching { pushNotificationManager.unregisterCurrentToken() }
                tokenManager.clearAll()
                onSuccess()
            } catch (e: Exception) {
                onError(e.message ?: "Unable to delete account")
            }
        }
    }
}
