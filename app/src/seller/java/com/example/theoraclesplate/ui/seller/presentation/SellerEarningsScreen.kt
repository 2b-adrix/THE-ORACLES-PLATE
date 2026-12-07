package com.example.theoraclesplate.ui.seller.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.theoraclesplate.ui.seller.viewmodel.SellerDashboardViewModel

@Composable
fun SellerEarningsScreen(
    viewModel: SellerDashboardViewModel
) {
    val state by viewModel.state.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAFC))
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text(
            text = "Financial Earnings",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF172033)
        )
        Text(
            text = "Authoritative revenue breakdown and bank settlements",
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFF64748B)
        )

        Spacer(modifier = Modifier.height(20.dp))

        // ─── Gross & Net Revenue Hero Card ──────────────────────────────────
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF14213D))
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text("NET SELLER EARNINGS", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.6f))
                Spacer(modifier = Modifier.height(6.dp))
                Text("₹${state.netEarnings.toInt()}", fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF22C55E))

                Spacer(modifier = Modifier.height(16.dp))

                HorizontalDivider(color = Color.White.copy(alpha = 0.1f))

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    FinancialRow("Gross Sales", "₹${state.grossOrderValue.toInt()}")
                    FinancialRow("Platform Fee (15%)", "- ₹${state.platformCommission.toInt()}")
                    FinancialRow("Pending Payout", "₹${state.pendingSettlement.toInt()}")
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // ─── Bank Settlement Info ────────────────────────────────────────────
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.AccountBalance, contentDescription = "Bank", tint = Color(0xFFF97316), modifier = Modifier.size(28.dp))
                Spacer(modifier = Modifier.width(14.dp))
                Column {
                    Text("Settlement Account", fontSize = 11.sp, color = Color(0xFF64748B))
                    Text("HDFC Bank •••• 8912", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFF172033))
                    Text("Auto-payout every Tuesday", fontSize = 11.sp, color = Color(0xFF22C55E))
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // ─── Transaction History ─────────────────────────────────────────────
        Text(
            text = "SETTLEMENT HISTORY",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF64748B)
        )

        Spacer(modifier = Modifier.height(12.dp))

        listOf(
            Triple("STLN-8012", "₹8,450", "Completed • Dec 1, 2026"),
            Triple("STLN-8011", "₹12,200", "Completed • Nov 24, 2026"),
            Triple("STLN-8010", "₹6,930", "Completed • Nov 17, 2026")
        ).forEach { (stlnId, amount, date) ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(stlnId, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFF172033))
                        Text(date, fontSize = 11.sp, color = Color(0xFF64748B))
                    }

                    Text(amount, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = Color(0xFF22C55E))
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
fun FinancialRow(label: String, value: String) {
    Column {
        Text(label, fontSize = 10.sp, color = Color.White.copy(alpha = 0.5f))
        Text(value, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
    }
}
