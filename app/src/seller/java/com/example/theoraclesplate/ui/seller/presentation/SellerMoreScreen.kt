package com.example.theoraclesplate.ui.seller.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.theoraclesplate.data.local.TokenManager

@Composable
fun SellerMoreScreen(
    tokenManager: TokenManager,
    onNavigateToProfile: () -> Unit,
    onNavigateToAnalytics: () -> Unit,
    onLogout: () -> Unit
) {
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

        // Profile Quick Card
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
                    Text("Aditya Mishra", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color.White)
                    Text("Seller ID: SEL-90182 • Italian Bistro", fontSize = 12.sp, color = Color.White.copy(alpha = 0.6f))
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text("BUSINESS MANAGEMENT", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
        Spacer(modifier = Modifier.height(10.dp))

        MoreOptionRow(Icons.Default.Analytics, "Business Analytics", "View sales graphs & top dishes", onNavigateToAnalytics)
        MoreOptionRow(Icons.Default.Storefront, "My Restaurants", "Switch & manage branch outlets") {}
        MoreOptionRow(Icons.Default.AccountBalance, "Bank & Settlement Details", "HDFC Bank •••• 8912") {}

        Spacer(modifier = Modifier.height(20.dp))

        Text("SUPPORT & LEGAL", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
        Spacer(modifier = Modifier.height(10.dp))

        MoreOptionRow(Icons.Default.HelpCenter, "Help & Partner Support", "24/7 Seller Help Desk") {}
        MoreOptionRow(Icons.Default.Policy, "Terms & Privacy Policy", "Platform guidelines & agreements") {}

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
}

@Composable
fun MoreOptionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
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
