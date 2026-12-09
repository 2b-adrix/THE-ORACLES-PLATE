package com.example.theoraclesplate.ui.seller.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import com.example.theoraclesplate.ui.auth.presentation.DeleteAccountDialog
import com.example.theoraclesplate.ui.auth.viewmodel.SessionViewModel
import com.example.theoraclesplate.ui.common.PremiumBackground
import com.example.theoraclesplate.ui.theme.THEORACLESPLATETheme

@Composable
fun SellerProfileScreen(
    navController: NavController,
    sessionViewModel: SessionViewModel = androidx.hilt.navigation.compose.hiltViewModel()
) {
    val tokenManager = sessionViewModel.tokenManager
    val userName = tokenManager.getUserName() ?: "Unknown"
    val userEmail = tokenManager.getUserEmail() ?: "Unknown"
    var showDeleteDialog by remember { mutableStateOf(false) }

    if (showDeleteDialog) {
        DeleteAccountDialog(
            userEmail = userEmail,
            onDismiss = { showDeleteDialog = false },
            onDeleteAccount = { password, reason, onSuccess, onError ->
                sessionViewModel.deleteAccount(password, reason, onSuccess, onError)
            },
            onAccountDeleted = {
                showDeleteDialog = false
                navController.navigate("seller_login") {
                    popUpTo(0) { inclusive = true }
                }
            }
        )
    }

    SellerProfileScreenContent(
        userName = userName,
        userEmail = userEmail,
        onBack = { navController.popBackStack() },
        onRequestDeleteAccount = { showDeleteDialog = true }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SellerProfileScreenContent(
    userName: String,
    userEmail: String,
    onBack: () -> Unit,
    onRequestDeleteAccount: () -> Unit = {}
) {
    PremiumBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = { Text("My Profile", color = Color.White, fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp)
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.1f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(text = "Name: $userName", color = Color.White, style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = "Email: $userEmail", color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.bodyMedium)
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                OutlinedButton(
                    onClick = onRequestDeleteAccount,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFEF4444)),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFEF4444))
                ) {
                    Icon(Icons.Default.DeleteForever, contentDescription = "Delete Account")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Delete Seller Account", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Preview
@Composable
fun SellerProfileScreenPreview() {
    THEORACLESPLATETheme {
        SellerProfileScreenContent(
            userName = "Gordon Ramsay",
            userEmail = "gordon@kitchen.com",
            onBack = {}
        )
    }
}
