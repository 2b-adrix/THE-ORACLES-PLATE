package com.example.theoraclesplate.ui.seller.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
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
            text = state.selectedRestaurant?.name?.let { "Outlet: $it" } ?: "Select a restaurant",
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFF64748B)
        )

        Spacer(modifier = Modifier.height(20.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF14213D))
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text("NET SELLER EARNINGS", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.6f))
                Spacer(modifier = Modifier.height(6.dp))
                Text("₹${String.format("%.2f", state.netEarnings)}", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF22C55E))

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    FinancialRow("Gross Sales", "₹${String.format("%.2f", state.grossOrderValue)}")
                    FinancialRow("Platform Fee", "- ₹${String.format("%.2f", state.platformCommission)}")
                    FinancialRow("In-Progress", "₹${String.format("%.2f", state.pendingSettlement)}")
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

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
                Icon(Icons.Default.AccountBalance, contentDescription = "Settlement", tint = Color(0xFFF97316), modifier = Modifier.size(28.dp))
                Spacer(modifier = Modifier.width(14.dp))
                Column {
                    Text("Settlement Ledger", fontSize = 11.sp, color = Color(0xFF64748B))
                    val routeMode = if (state.financeSummary?.routeEnabled == true) {
                        "Razorpay Route Active"
                    } else {
                        "Manual Weekly Bank Settlements"
                    }
                    Text(routeMode, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF172033))
                    val settledAmount = state.financeSummary?.sellerSettled ?: 0.0
                    Text(
                        text = "Settled: ₹${String.format("%.2f", settledAmount)} • Pending: ₹${String.format("%.2f", state.pendingSettlement)}",
                        fontSize = 11.sp,
                        color = Color(0xFF22C55E)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        Text("SETTLEMENT BATCHES", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
        Spacer(modifier = Modifier.height(10.dp))

        if (state.settlements.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Box(modifier = Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                    Text("No settlement batches generated yet.", color = Color(0xFF64748B), fontSize = 13.sp)
                }
            }
        } else {
            state.settlements.forEach { batch ->
                val isSettled = batch.status.equals("SETTLED", ignoreCase = true)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = batch.restaurantName.ifBlank { "Restaurant Settlement" },
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = Color(0xFF172033)
                            )
                            Text(
                                text = "Gross ₹${String.format("%.2f", batch.grossAmount)} • Fee ₹${String.format("%.2f", batch.commissionAmount)}",
                                fontSize = 11.sp,
                                color = Color(0xFF64748B)
                            )
                            if (!batch.gatewayTransferId.isNullOrBlank()) {
                                Text(
                                    text = "Ref: ${batch.gatewayTransferId}",
                                    fontSize = 11.sp,
                                    color = Color(0xFF0F766E)
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "₹${String.format("%.2f", batch.netAmount)}",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp,
                                color = Color(0xFF22C55E)
                            )
                            Surface(
                                color = (if (isSettled) Color(0xFF22C55E) else Color(0xFFF59E0B)).copy(alpha = 0.14f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = batch.status,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSettled) Color(0xFF15803D) else Color(0xFFB45309),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
        Text("COMPLETED ORDER LEDGER", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
        Spacer(modifier = Modifier.height(12.dp))

        if (state.completedOrders.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text("No completed orders for this outlet yet.", color = Color(0xFF64748B))
                }
            }
        } else {
            state.completedOrders.forEach { order ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = order.orderNumber.ifBlank { order.orderId.take(8).uppercase() },
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = Color(0xFF172033)
                            )
                            Text(
                                text = "${order.paymentMethod} (${order.paymentStatus.ifBlank { "PENDING" }}) • ${order.deliveredAt?.take(16)?.replace("T", " ") ?: "Delivered"}",
                                fontSize = 11.sp,
                                color = Color(0xFF64748B)
                            )
                        }
                        Text(
                            text = "₹${String.format("%.2f", order.totalAmount)}",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp,
                            color = Color(0xFF22C55E)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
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
