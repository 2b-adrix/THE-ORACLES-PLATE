package com.example.theoraclesplate.ui.delivery.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.theoraclesplate.data.local.TokenManager
import com.example.theoraclesplate.ui.auth.presentation.DeleteAccountDialog
import com.example.theoraclesplate.ui.auth.viewmodel.SessionViewModel
import com.example.theoraclesplate.ui.delivery.viewmodel.DeliveryDashboardViewModel

@Composable
fun DeliveryProfileScreen(
    viewModel: DeliveryDashboardViewModel,
    tokenManager: TokenManager,
    onNavigateToSupport: () -> Unit = {},
    onLogout: () -> Unit,
    sessionViewModel: SessionViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val profile = state.profile
    var showCityDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    if (showDeleteDialog) {
        DeleteAccountDialog(
            userEmail = state.deliveryBoyEmail.ifBlank { tokenManager.getUserEmail() ?: "" },
            onDismiss = { showDeleteDialog = false },
            onDeleteAccount = { password, reason, onSuccess, onError ->
                sessionViewModel.deleteAccount(password, reason, onSuccess, onError)
            },
            onAccountDeleted = {
                showDeleteDialog = false
                onLogout()
            }
        )
    }

    if (showCityDialog) {
        AlertDialog(
            onDismissRequest = { showCityDialog = false },
            title = { Text("Select Service City") },
            text = {
                if (state.availableCities.isEmpty()) {
                    Text("No active service cities available.")
                } else {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        state.availableCities.forEach { city ->
                            val isSelected = city.id == profile?.cityId
                            OutlinedButton(
                                onClick = {
                                    viewModel.updateServiceCity(city.id)
                                    showCityDialog = false
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (isSelected) Color(0xFF22C55E).copy(alpha = 0.16f) else Color.Transparent
                                )
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${city.name}${if (city.state.isNotBlank()) ", ${city.state}" else ""}")
                                    if (isSelected) {
                                        Icon(Icons.Default.Check, contentDescription = "Selected", tint = Color(0xFF22C55E))
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCityDialog = false }) { Text("Close") }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF14213D))
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1F2D4D))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(80.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Person, contentDescription = "Profile Photo", tint = Color.White, modifier = Modifier.size(48.dp))
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = state.deliveryBoyName,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                Text(
                    text = "Partner ID: ${state.deliveryBoyId.take(12)}",
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.6f)
                )

                Spacer(modifier = Modifier.height(8.dp))

                val isApproved = state.kycStatus.equals("APPROVED", ignoreCase = true)
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = (if (isApproved) Color(0xFF22C55E) else Color(0xFFF59E0B)).copy(alpha = 0.2f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            if (isApproved) Icons.Default.CheckCircle else Icons.Default.HourglassTop,
                            contentDescription = "KYC Status",
                            tint = if (isApproved) Color(0xFF22C55E) else Color(0xFFF59E0B),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "KYC ${state.kycStatus}",
                            color = if (isApproved) Color(0xFF22C55E) else Color(0xFFF59E0B),
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        ProfileSectionCard(title = "PERSONAL INFORMATION") {
            ProfileInfoRow(Icons.Default.Phone, "Phone Number", profile?.phone?.takeIf { it.isNotBlank() } ?: "Not provided")
            Spacer(modifier = Modifier.height(10.dp))
            ProfileInfoRow(Icons.Default.Email, "Email Address", state.deliveryBoyEmail.ifBlank { "Not provided" })
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ProfileInfoRow(Icons.Default.LocationCity, "Service City", profile?.cityName?.takeIf { it.isNotBlank() } ?: "Unassigned")
                TextButton(onClick = { showCityDialog = true }, enabled = !state.isUpdatingCity) {
                    Text("CHANGE", color = Color(0xFF22C55E), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        ProfileSectionCard(title = "VEHICLE & LICENSE") {
            ProfileInfoRow(Icons.Default.TwoWheeler, "Vehicle", state.vehicleDetails)
            Spacer(modifier = Modifier.height(10.dp))
            ProfileInfoRow(Icons.Default.Badge, "Driving License", state.licenseNumber)
        }

        Spacer(modifier = Modifier.height(16.dp))

        ProfileSectionCard(title = "PERFORMANCE") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                ProfileStat("Total Deliveries", "${state.totalDeliveries}")
                ProfileStat("Rating", "${String.format("%.1f", state.rating)} ★")
                ProfileStat("Earnings", "₹${String.format("%.0f", state.totalEarnings)}")
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        OutlinedButton(
            onClick = onNavigateToSupport,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(14.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF22C55E))
        ) {
            Icon(Icons.Default.SupportAgent, contentDescription = "Support", tint = Color(0xFF22C55E))
            Spacer(modifier = Modifier.width(8.dp))
            Text("HELP & PARTNER SUPPORT", color = Color(0xFF22C55E), fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = {
                tokenManager.clearAll()
                onLogout()
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Logout", tint = Color.White)
            Spacer(modifier = Modifier.width(8.dp))
            Text("LOGOUT PARTNER ACCOUNT", fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedButton(
            onClick = { showDeleteDialog = true },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(14.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFEF4444))
        ) {
            Icon(Icons.Default.DeleteForever, contentDescription = "Delete Account", tint = Color(0xFFEF4444))
            Spacer(modifier = Modifier.width(8.dp))
            Text("DELETE PARTNER ACCOUNT", color = Color(0xFFEF4444), fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun ProfileSectionCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1F2D4D))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = title, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
fun ProfileInfoRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = label, tint = Color(0xFF22C55E), modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Text(label, fontSize = 10.sp, color = Color.White.copy(alpha = 0.5f))
            Text(value, fontSize = 13.sp, color = Color.White, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
fun ProfileStat(label: String, value: String) {
    Column {
        Text(label, fontSize = 10.sp, color = Color.White.copy(alpha = 0.5f))
        Text(value, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFF22C55E))
    }
}
