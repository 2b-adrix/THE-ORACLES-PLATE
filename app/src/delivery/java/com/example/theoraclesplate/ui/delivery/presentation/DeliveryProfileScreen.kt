package com.example.theoraclesplate.ui.delivery.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.theoraclesplate.data.local.TokenManager
import com.example.theoraclesplate.ui.delivery.viewmodel.DeliveryDashboardViewModel

@Composable
fun DeliveryProfileScreen(
    viewModel: DeliveryDashboardViewModel,
    tokenManager: TokenManager,
    onLogout: () -> Unit
) {
    val state by viewModel.state.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF14213D))
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        // ─── Delivery Partner Profile Header ────────────────────────────────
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
                        Icon(
                            Icons.Default.Person,
                            contentDescription = "Profile Photo",
                            tint = Color.White,
                            modifier = Modifier.size(48.dp)
                        )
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
                    text = "Partner ID: ${state.deliveryBoyId}",
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.6f)
                )

                Spacer(modifier = Modifier.height(8.dp))

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFF22C55E).copy(alpha = 0.2f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = "Verified", tint = Color(0xFF22C55E), modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "VERIFIED PARTNER",
                            color = Color(0xFF22C55E),
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // ─── Personal Information ────────────────────────────────────────────
        ProfileSectionCard(title = "PERSONAL INFORMATION") {
            ProfileInfoRow(Icons.Default.Phone, "Phone Number", "+91 98210-38491")
            Spacer(modifier = Modifier.height(10.dp))
            ProfileInfoRow(Icons.Default.Email, "Email Address", "aditya.mishra@oracle.com")
            Spacer(modifier = Modifier.height(10.dp))
            ProfileInfoRow(Icons.Default.Home, "Address", "Main City, Gangrar")
        }

        Spacer(modifier = Modifier.height(16.dp))

        // ─── Vehicle & License Details ───────────────────────────────────────
        ProfileSectionCard(title = "DELIVERY INFORMATION") {
            ProfileInfoRow(Icons.Default.TwoWheeler, "Vehicle Type", state.vehicleDetails)
            Spacer(modifier = Modifier.height(10.dp))
            ProfileInfoRow(Icons.Default.Badge, "Driving License", "${state.licenseNumber} (Verified)")
        }

        Spacer(modifier = Modifier.height(16.dp))

        // ─── Performance & Rating Metrics ────────────────────────────────────
        ProfileSectionCard(title = "PERFORMANCE & RATINGS") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ProfileStat("Total Deliveries", "${state.totalDeliveries}")
                ProfileStat("Rating", "${state.rating} ★")
                ProfileStat("Success Rate", "99.2%")
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Logout Button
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
            Icon(Icons.Default.Logout, contentDescription = "Logout", tint = Color.White)
            Spacer(modifier = Modifier.width(8.dp))
            Text("LOGOUT PARTNER ACCOUNT", fontWeight = FontWeight.Bold)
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
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = title,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White.copy(alpha = 0.5f)
            )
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
