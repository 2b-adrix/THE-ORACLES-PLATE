package com.example.theoraclesplate.ui.auth.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

@Composable
fun ForgotPasswordDialog(
    initialEmail: String = "",
    onDismiss: () -> Unit,
    onRequestReset: suspend (String) -> String,
    onConfirmReset: suspend (String, String) -> String
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    var stepTwo by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf(initialEmail) }
    var token by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        title = {
            Text(
                text = if (stepTwo) "Reset Password" else "Forgot Password",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!stepTwo) {
                    Text(
                        text = "Enter your registered email address and we will send password reset instructions.",
                        fontSize = 13.sp
                    )
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it; errorMessage = null },
                        label = { Text("Registered Email") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Text(
                        text = "Paste the reset token from your email and choose a new password (min 8 characters).",
                        fontSize = 13.sp
                    )
                    OutlinedTextField(
                        value = token,
                        onValueChange = { token = it; errorMessage = null },
                        label = { Text("Reset Token") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newPassword,
                        onValueChange = { newPassword = it; errorMessage = null },
                        label = { Text("New Password") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                feedbackMessage?.let {
                    Text(text = it, color = Color(0xFF15803D), fontSize = 12.sp)
                }
                errorMessage?.let {
                    Text(text = it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                }

                TextButton(
                    onClick = {
                        stepTwo = !stepTwo
                        errorMessage = null
                    },
                    enabled = !isLoading
                ) {
                    Text(if (stepTwo) "Need to request a token?" else "Already have a reset token?")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    keyboardController?.hide()
                    focusManager.clearFocus()
                    scope.launch {
                        isLoading = true
                        errorMessage = null
                        feedbackMessage = null
                        try {
                            if (!stepTwo) {
                                if (email.isBlank() || !email.contains("@")) {
                                    errorMessage = "Please enter a valid email address"
                                } else {
                                    val msg = onRequestReset(email.trim())
                                    feedbackMessage = msg
                                    stepTwo = true
                                }
                            } else {
                                if (token.isBlank()) {
                                    errorMessage = "Reset token is required"
                                } else if (newPassword.length < 8) {
                                    errorMessage = "New password must be at least 8 characters"
                                } else {
                                    val msg = onConfirmReset(token.trim(), newPassword)
                                    feedbackMessage = msg
                                    onDismiss()
                                }
                            }
                        } catch (e: Exception) {
                            errorMessage = e.message ?: "Request failed"
                        } finally {
                            isLoading = false
                        }
                    }
                },
                enabled = !isLoading
            ) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Text(if (stepTwo) "Update Password" else "Send Reset Link")
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    keyboardController?.hide()
                    focusManager.clearFocus()
                    onDismiss()
                },
                enabled = !isLoading
            ) {
                Text("Close")
            }
        }
    )
}

@Composable
fun DeleteAccountDialog(
    userEmail: String,
    onDismiss: () -> Unit,
    onDeleteAccount: (password: String, reason: String, onSuccess: () -> Unit, onError: (String) -> Unit) -> Unit,
    onAccountDeleted: () -> Unit
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    var password by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }
    var isDeleting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isDeleting) onDismiss() },
        title = {
            Text(
                text = "Delete Account Permanently?",
                fontWeight = FontWeight.Bold,
                color = Color(0xFFDC2626)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "This permanently deletes and anonymizes your personal profile ($userEmail), saved addresses, carts, and active sessions. Completed order invoices and financial ledger records are retained for legal and tax compliance.",
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it; errorMessage = null },
                    label = { Text("Confirm Password") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Reason (optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                errorMessage?.let {
                    Text(text = it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    keyboardController?.hide()
                    focusManager.clearFocus()
                    if (password.isBlank()) {
                        errorMessage = "Please enter your password to confirm deletion"
                        return@Button
                    }
                    isDeleting = true
                    errorMessage = null
                    onDeleteAccount(
                        password,
                        reason,
                        {
                            isDeleting = false
                            onAccountDeleted()
                        },
                        { err ->
                            isDeleting = false
                            errorMessage = err
                        }
                    )
                },
                enabled = !isDeleting,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
            ) {
                if (isDeleting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = Color.White
                    )
                } else {
                    Text("Delete Permanently", color = Color.White)
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    keyboardController?.hide()
                    focusManager.clearFocus()
                    onDismiss()
                },
                enabled = !isDeleting
            ) {
                Text("Cancel")
            }
        }
    )
}
