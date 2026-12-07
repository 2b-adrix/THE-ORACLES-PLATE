package com.example.theoraclesplate.ui.seller.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.theoraclesplate.model.Order
import com.example.theoraclesplate.ui.seller.viewmodel.SellerDashboardViewModel

@Composable
fun SellerOrdersScreen(
    viewModel: SellerDashboardViewModel,
    onNavigateToOrderDetails: (String) -> Unit
) {
    val state by viewModel.state.collectAsState()
    var selectedFilter by remember { mutableStateOf("New") }

    val filteredOrders = when (selectedFilter) {
        "New" -> state.incomingOrders
        "Preparing" -> state.preparingOrders
        "Ready" -> state.readyOrders
        "Completed" -> state.completedOrders
        else -> state.incomingOrders + state.preparingOrders + state.readyOrders + state.completedOrders
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAFC))
            .padding(16.dp)
    ) {
        Text(
            text = "Orders Dashboard",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF172033)
        )

        Spacer(modifier = Modifier.height(16.dp))

        // ─── Status Filter Chips ─────────────────────────────────────────────
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("New", "Preparing", "Ready", "Completed", "All").forEach { filter ->
                FilterChip(
                    selected = selectedFilter == filter,
                    onClick = { selectedFilter = filter },
                    label = { Text(filter) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFF14213D),
                        selectedLabelColor = Color.White,
                        containerColor = Color.White
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (filteredOrders.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No $selectedFilter orders found.",
                    color = Color(0xFF64748B)
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredOrders) { order ->
                    SellerOrderCardItem(
                        order = order,
                        onViewDetails = { onNavigateToOrderDetails(order.orderId) },
                        onUpdateStatus = { nextStatus ->
                            viewModel.updateOrderStatus(order.orderId, nextStatus)
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun SellerOrderCardItem(
    order: Order,
    onViewDetails: () -> Unit,
    onUpdateStatus: (String) -> Unit
) {
    val statusColor = when (order.status) {
        "Pending", "Assigned", "New" -> Color(0xFFF97316)
        "Preparing", "Accepted" -> Color(0xFF3B82F6)
        "Ready", "Ready for Pickup" -> Color(0xFF8B5CF6)
        "Delivered", "Completed" -> Color(0xFF22C55E)
        else -> Color(0xFFEF4444)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onViewDetails),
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
                    text = "Order #${order.orderId.take(8).uppercase()}",
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF14213D),
                    fontSize = 15.sp
                )

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = statusColor.copy(alpha = 0.15f)
                ) {
                    Text(
                        text = order.status.uppercase(),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        color = statusColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Fastfood, contentDescription = "Items", tint = Color(0xFFF97316), modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "${order.items.size} Items • Total: ₹${order.totalAmount.toInt()} (${order.paymentMethod})",
                    fontSize = 13.sp,
                    color = Color(0xFF172033),
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Action Stepper Button based on status
            when (order.status) {
                "Pending", "Assigned", "New" -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onUpdateStatus("Preparing") },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF22C55E)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("ACCEPT & START PREPARING", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                "Preparing", "Accepted" -> {
                    Button(
                        onClick = { onUpdateStatus("Ready for Pickup") },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3B82F6)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("MARK READY FOR PICKUP", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                "Ready", "Ready for Pickup" -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFF8B5CF6).copy(alpha = 0.1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Default.Timer, contentDescription = "Waiting", tint = Color(0xFF8B5CF6), modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("WAITING FOR DELIVERY PARTNER PICKUP", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF8B5CF6))
                        }
                    }
                }
            }
        }
    }
}
