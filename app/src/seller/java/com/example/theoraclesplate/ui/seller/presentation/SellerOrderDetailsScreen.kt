package com.example.theoraclesplate.ui.seller.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.theoraclesplate.ui.seller.viewmodel.SellerDashboardViewModel
import java.util.Locale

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

    var selectedPrepMinutes by remember { mutableStateOf(order?.estimatedPrepMinutes ?: 20) }
    val currentStatus = (order?.status ?: "AWAITING_SELLER").trim().uppercase(Locale.ROOT).replace(" ", "_")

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
                            text = order?.orderNumber?.takeIf { it.isNotBlank() } ?: "ORDER #${orderId.take(8).uppercase()}",
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF14213D),
                            fontSize = 18.sp
                        )
                        Surface(shape = RoundedCornerShape(8.dp), color = Color(0xFFF97316).copy(alpha = 0.15f)) {
                            Text(
                                text = currentStatus.replace("_", " "),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                color = Color(0xFFF97316),
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }
                    }
                    if (!order?.address.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Delivery Address: ${order?.address}", fontSize = 12.sp, color = Color(0xFF64748B))
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (currentStatus in setOf("PLACED", "AWAITING_SELLER", "PENDING", "NEW")) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("ESTIMATED PREPARATION TIME", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(10, 15, 20, 30).forEach { mins ->
                                FilterChip(
                                    selected = selectedPrepMinutes == mins,
                                    onClick = { selectedPrepMinutes = mins },
                                    label = { Text("$mins Min", fontSize = 11.sp) },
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
            }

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
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${item.quantity} x ${item.name}", fontSize = 14.sp, color = Color(0xFF172033), fontWeight = FontWeight.Medium)
                            Text("₹${String.format("%.2f", item.price * item.quantity)}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF172033))
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = Color(0xFFE2E8F0))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Grand Total", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFF172033))
                        Text("₹${String.format("%.2f", order?.totalAmount ?: 0.0)}", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFFF97316))
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            when (currentStatus) {
                "PLACED", "AWAITING_SELLER", "PENDING", "NEW" -> {
                    Button(
                        onClick = { viewModel.acceptOrder(orderId, selectedPrepMinutes) },
                        modifier = Modifier.fillMaxWidth().height(54.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF22C55E)),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("ACCEPT ORDER ($selectedPrepMinutes MIN PREP)", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White)
                    }
                }
                "ACCEPTED" -> {
                    Button(
                        onClick = { viewModel.markPreparing(orderId) },
                        modifier = Modifier.fillMaxWidth().height(54.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3B82F6)),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("START PREPARING", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White)
                    }
                }
                "PREPARING" -> {
                    Button(
                        onClick = { viewModel.markReady(orderId) },
                        modifier = Modifier.fillMaxWidth().height(54.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8B5CF6)),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("MARK READY FOR PICKUP", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White)
                    }
                }
            }
        }
    }
}
