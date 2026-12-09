package com.example.theoraclesplate.ui.profile.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.example.theoraclesplate.R
import com.example.theoraclesplate.ui.common.PremiumBackground
import com.example.theoraclesplate.ui.profile.viewmodel.ProfileViewModel

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.example.theoraclesplate.ui.auth.presentation.DeleteAccountDialog
import com.example.theoraclesplate.ui.auth.viewmodel.SessionViewModel

@Composable
fun ProfileScreen(
    navController: NavController,
    viewModel: ProfileViewModel = hiltViewModel(),
    sessionViewModel: SessionViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    var showDeleteDialog by remember { mutableStateOf(false) }

    if (showDeleteDialog) {
        DeleteAccountDialog(
            userEmail = state.userEmail,
            onDismiss = { showDeleteDialog = false },
            onDeleteAccount = { password, reason, onSuccess, onError ->
                sessionViewModel.deleteAccount(password, reason, onSuccess, onError)
            },
            onAccountDeleted = {
                showDeleteDialog = false
                navController.navigate("login_screen") {
                    popUpTo(0) { inclusive = true }
                }
            }
        )
    }

    PremiumBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(40.dp))

            Box(
                modifier = Modifier
                    .size(120.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.1f))
            ) {
                AsyncImage(
                    model = state.profileImage.ifEmpty { null } ?: R.drawable.logo,
                    contentDescription = "Profile Picture",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = state.userName.ifEmpty { "User Name" },
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            Text(
                text = state.userEmail.ifEmpty { "user@example.com" },
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.6f)
            )

            Spacer(modifier = Modifier.height(40.dp))

            ProfileMenuItem(Icons.Default.Edit, "Edit Profile") { navController.navigate("edit_profile") }
            ProfileMenuItem(Icons.Default.History, "Order History") { navController.navigate("history") }
            ProfileMenuItem(Icons.Default.SupportAgent, "Help & Support") { navController.navigate("support_tickets") }
            ProfileMenuItem(Icons.AutoMirrored.Filled.ExitToApp, "Logout") {
                viewModel.logout()
                navController.navigate("login_screen") {
                    popUpTo(0) { inclusive = true }
                }
            }
            ProfileMenuItem(
                icon = Icons.Default.DeleteForever,
                title = "Delete Account",
                tint = Color(0xFFEF4444)
            ) {
                showDeleteDialog = true
            }
        }
    }
}

@Composable
fun ProfileMenuItem(
    icon: ImageVector,
    title: String,
    tint: Color = Color.White,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.1f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = title, tint = tint)
            Spacer(modifier = Modifier.width(16.dp))
            Text(text = title, color = tint, fontSize = 16.sp, fontWeight = FontWeight.Medium)
        }
    }
}
