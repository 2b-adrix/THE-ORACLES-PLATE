package com.example.theoraclesplate.delivery.ui.auth.presentation

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.theoraclesplate.BuildConfig
import com.example.theoraclesplate.R
import com.example.theoraclesplate.ui.common.AnimatedCircleBackground
import com.example.theoraclesplate.ui.auth.viewmodel.DeliveryAuthEvent
import com.example.theoraclesplate.ui.auth.viewmodel.DeliveryAuthState
import com.example.theoraclesplate.ui.auth.viewmodel.DeliveryAuthViewModel
import com.example.theoraclesplate.ui.theme.THEORACLESPLATETheme
import kotlinx.coroutines.flow.collectLatest

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeliverySignupScreen(navController: NavController, viewModel: DeliveryAuthViewModel = hiltViewModel()) {
    val state = viewModel.state.value
    val context = LocalContext.current

    LaunchedEffect(viewModel) {
        viewModel.eventFlow.collect { event ->
            when (event) {
                is DeliveryAuthViewModel.UiEvent.AuthSuccess -> {
                    navController.navigate("delivery_dashboard") {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                }
                is DeliveryAuthViewModel.UiEvent.PendingApproval -> {
                    Toast.makeText(context, event.message, Toast.LENGTH_LONG).show()
                    if (!navController.popBackStack("delivery_login", inclusive = false)) {
                        navController.navigate("delivery_login") {
                            popUpTo("delivery_signup") { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                }
                is DeliveryAuthViewModel.UiEvent.ShowSnackbar -> {
                    Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
                }
                is DeliveryAuthViewModel.UiEvent.LogoutSuccess -> {
                    navController.navigate("delivery_login") {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = "Delivery Signup") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        DeliverySignupScreenContent(
            state = state,
            onEvent = viewModel::onEvent,
            onSignInWithGoogle = {
                Toast.makeText(context, "Google Sign-In is not configured for this build", Toast.LENGTH_SHORT).show()
            },
            modifier = Modifier.padding(padding)
        )
    }
}

@Composable
fun DeliverySignupScreenContent(
    state: DeliveryAuthState,
    onEvent: (DeliveryAuthEvent) -> Unit,
    onSignInWithGoogle: () -> Unit,
    modifier: Modifier = Modifier
) {
    var passwordVisible by remember { mutableStateOf(false) }
    val isPasswordValid = state.password.length >= 6
    val canSubmit = state.name.isNotBlank() && state.email.isNotBlank() && isPasswordValid && !state.isLoading

    Box(
        modifier = modifier
            .fillMaxSize()
    ) {
        AnimatedCircleBackground(modifier = Modifier.fillMaxSize())
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {

            OutlinedTextField(
                value = state.name,
                onValueChange = { onEvent(DeliveryAuthEvent.EnteredName(it)) },
                label = { Text("Full Name") },
                leadingIcon = { Icon(Icons.Default.Person, contentDescription = "Name Icon") },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = state.email,
                onValueChange = { onEvent(DeliveryAuthEvent.EnteredEmail(it)) },
                label = { Text("Email") },
                leadingIcon = { Icon(Icons.Default.Email, contentDescription = "Email Icon") },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = state.password,
                onValueChange = { onEvent(DeliveryAuthEvent.EnteredPassword(it)) },
                label = { Text("Password") },
                isError = state.password.isNotEmpty() && !isPasswordValid,
                supportingText = { if (state.password.isNotEmpty() && !isPasswordValid) Text("Password must be at least 6 characters long") else null },
                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = "Password Icon") },
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    val image = if (passwordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(image, "toggle password visibility")
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(32.dp))

            Button(
                onClick = { onEvent(DeliveryAuthEvent.Signup) },
                enabled = canSubmit,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = "Sign Up")
            }

            if (BuildConfig.GOOGLE_SIGN_IN_ENABLED) {
                Spacer(modifier = Modifier.height(16.dp))

                OutlinedButton(
                    onClick = onSignInWithGoogle,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(painter = painterResource(id = R.drawable.google_icon_1), contentDescription = "Google sign in", tint = Color.Unspecified)
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(text = "Sign in with Google")
                    }
                }
            }
        }
        if (state.isLoading) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
        }
    }
}

@Preview(showBackground = true)
@Composable
fun DeliverySignupScreenPreview() {
    THEORACLESPLATETheme {
        DeliverySignupScreenContent(
            state = DeliveryAuthState(),
            onEvent = {},
            onSignInWithGoogle = {}
        )
    }
}
