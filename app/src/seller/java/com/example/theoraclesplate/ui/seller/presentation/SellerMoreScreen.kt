package com.example.theoraclesplate.ui.seller.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.theoraclesplate.data.local.TokenManager
import com.example.theoraclesplate.ui.seller.viewmodel.SellerDashboardState

@Composable
fun SellerMoreScreen(
    tokenManager: TokenManager,
    dashboardState: SellerDashboardState,
    onNavigateToProfile: () -> Unit,
    onNavigateToAnalytics: () -> Unit,
    onNavigateToRestaurants: () -> Unit,
    onNavigateToEarnings: () -> Unit,
    onNavigateToSupport: () -> Unit,
    onLogout: () -> Unit
) {
    var infoDialogTitle by remember { mutableStateOf<String?>(null) }
    var infoDialogBody by remember { mutableStateOf("") }

    val sellerName = dashboardState.sellerName.ifBlank { tokenManager.getUserName() ?: "Seller Partner" }
    val sellerIdDisplay = dashboardState.sellerId.takeIf { it.isNotBlank() }?.take(8) ?: "Partner"
    val restaurantLabel = dashboardState.selectedRestaurant?.let {
        "${it.name} (${it.city})"
    } ?: "No restaurant selected"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAFC))
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text(
            text = "More & Settings",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF172033)
        )

        Spacer(modifier = Modifier.height(20.dp))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onNavigateToProfile),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF14213D))
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Person, contentDescription = "Profile", tint = Color(0xFFF97316), modifier = Modifier.size(32.dp))
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(sellerName, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color.White)
                    Text("ID: $sellerIdDisplay • $restaurantLabel", fontSize = 12.sp, color = Color.White.copy(alpha = 0.7f))
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text("BUSINESS MANAGEMENT", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
        Spacer(modifier = Modifier.height(10.dp))

        MoreOptionRow(Icons.Default.Analytics, "Business Analytics", "View sales breakdowns & top dishes", onNavigateToAnalytics)
        MoreOptionRow(
            Icons.Default.Storefront,
            "My Restaurants (${dashboardState.availableRestaurants.size})",
            "Switch outlets or register a new restaurant",
            onNavigateToRestaurants
        )
        MoreOptionRow(
            Icons.Default.AccountBalance,
            "Earnings & Settlements",
            "Pending settlement: ₹${String.format("%.2f", dashboardState.pendingSettlement)}",
            onNavigateToEarnings
        )

        Spacer(modifier = Modifier.height(20.dp))

        Text("SUPPORT & LEGAL", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
        Spacer(modifier = Modifier.height(10.dp))

        MoreOptionRow(
            Icons.AutoMirrored.Filled.HelpCenter,
            "Help & Partner Support",
            "Submit & track support tickets",
            onNavigateToSupport
        )
        MoreOptionRow(Icons.Default.Policy, "Terms & Platform Commission", "Marketplace guidelines & fee policy") {
            infoDialogTitle = "Platform Policy"
            infoDialogBody = "Restaurants must be approved by an administrator before going online. Platform commission and COD settlements are tracked per completed order in the Earnings tab."
        }

        Spacer(modifier = Modifier.height(24.dp))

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
            Text("LOGOUT SELLER ACCOUNT", fontWeight = FontWeight.Bold)
        }
    }

    if (infoDialogTitle != null) {
        AlertDialog(
            onDismissRequest = { infoDialogTitle = null },
            title = { Text(infoDialogTitle ?: "") },
            text = { Text(infoDialogBody) },
            confirmButton = {
                TextButton(onClick = { infoDialogTitle = null }) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
fun MoreOptionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = title, tint = Color(0xFFF97316), modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFF172033))
                Text(subtitle, fontSize = 11.sp, color = Color(0xFF64748B))
            }
            Icon(Icons.Default.ChevronRight, contentDescription = "Open", tint = Color(0xFF64748B))
        }
    }
}
