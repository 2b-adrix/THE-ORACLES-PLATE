package com.example.theoraclesplate.ui.seller.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.theoraclesplate.ui.seller.viewmodel.SellerDashboardViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SellerOrderDetailsScreen(
    orderId: String,
    viewModel: SellerDashboardViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsState()

    val order = state.incomingOrders.find { it.orderId == orderId }
        ?: state.preparingOrders.find { it.orderId == orderId }
        ?: state.readyOrders.find { it.orderId == orderId }
        ?: state.completedOrders.find { it.orderId == orderId }

    var selectedPrepTime by remember { mutableStateOf("15 Mins") }
    var currentStatus by remember { mutableStateOf(order?.status ?: "Pending") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Order Details", color = Color.White, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF14213D))
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFF8FAFC))
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Header Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ORDER #${orderId.take(8).uppercase()}",
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF14213D),
                            fontSize = 18.sp
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFF97316).copy(alpha = 0.15f)
                        ) {
                            Text(
                                text = currentStatus.uppercase(),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                color = Color(0xFFF97316),
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Preparation Time Selector
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("ESTIMATED PREPARATION TIME", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("10 Mins", "15 Mins", "20 Mins", "30 Mins").forEach { time ->
                            FilterChip(
                                selected = selectedPrepTime == time,
                                onClick = { selectedPrepTime = time },
                                label = { Text(time, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Color(0xFFF97316),
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Ordered Food Items List
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("ORDERED DISHES", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                    Spacer(modifier = Modifier.height(12.dp))

                    order?.items?.forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${item.quantity} x ${item.name}", fontSize = 14.sp, color = Color(0xFF172033), fontWeight = FontWeight.Medium)
                            Text("₹${(item.price * item.quantity).toInt()}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF172033))
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = Color(0xFFE2E8F0))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Grand Total", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFF172033))
                        Text("₹${order?.totalAmount?.toInt() ?: 499}", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFFF97316))
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Status Update Stepper Button
            Button(
                onClick = {
                    val newStatus = when (currentStatus) {
                        "Pending", "Assigned" -> "Preparing"
                        "Preparing", "Accepted" -> "Ready for Pickup"
                        else -> "Ready for Pickup"
                    }
                    currentStatus = newStatus
                    viewModel.updateOrderStatus(orderId, newStatus)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF97316)),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    text = when (currentStatus) {
                        "Pending", "Assigned" -> "ACCEPT ORDER & START PREPARING"
                        "Preparing", "Accepted" -> "MARK READY FOR PICKUP"
                        else -> "ORDER READY FOR PICKUP"
                    },
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = Color.White
                )
            }
        }
    }
}
