package com.example.theoraclesplate.ui.seller.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import java.util.Locale

@Composable
fun SellerOrdersScreen(
    viewModel: SellerDashboardViewModel,
    onNavigateToOrderDetails: (String) -> Unit
) {
    val state by viewModel.state.collectAsState()
    var selectedFilter by remember { mutableStateOf("New") }

    LaunchedEffect(Unit) {
        viewModel.loadSellerDashboard()
    }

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

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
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

        Spacer(modifier = Modifier.height(14.dp))

        if (filteredOrders.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "No $selectedFilter orders found.", color = Color(0xFF64748B))
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(filteredOrders) { order ->
                    SellerOrderCardItem(
                        order = order,
                        onViewDetails = { onNavigateToOrderDetails(order.orderId) },
                        onAccept = { viewModel.acceptOrder(order.orderId) },
                        onMarkPreparing = { viewModel.markPreparing(order.orderId) },
                        onMarkReady = { viewModel.markReady(order.orderId) },
                        onReject = { viewModel.rejectOrder(order.orderId, "Rejected by restaurant") }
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
    onAccept: () -> Unit,
    onMarkPreparing: () -> Unit,
    onMarkReady: () -> Unit,
    onReject: () -> Unit
) {
    val norm = order.status.trim().uppercase(Locale.ROOT).replace(" ", "_")
    val statusColor = when (norm) {
        "PLACED", "AWAITING_SELLER", "PENDING", "NEW" -> Color(0xFFF97316)
        "ACCEPTED", "PREPARING" -> Color(0xFF3B82F6)
        "READY_FOR_PICKUP", "READY", "PICKED_UP", "OUT_FOR_DELIVERY" -> Color(0xFF8B5CF6)
        "DELIVERED", "COMPLETED" -> Color(0xFF22C55E)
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
                    text = order.orderNumber.ifBlank { "Order #${order.orderId.take(8).uppercase()}" },
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF14213D),
                    fontSize = 15.sp
                )

                Surface(shape = RoundedCornerShape(6.dp), color = statusColor.copy(alpha = 0.15f)) {
                    Text(
                        text = norm.replace("_", " "),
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
                    text = "${order.items.size} Items • ₹${String.format("%.2f", order.totalAmount)} (${order.paymentMethod})",
                    fontSize = 13.sp,
                    color = Color(0xFF172033),
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            when (norm) {
                "PLACED", "AWAITING_SELLER", "PENDING", "NEW" -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onReject,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFEF4444)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("REJECT", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = onAccept,
                            modifier = Modifier.weight(1.5f),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF22C55E)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("ACCEPT ORDER", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                "ACCEPTED" -> {
                    Button(
                        onClick = onMarkPreparing,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3B82F6)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("START PREPARING", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                "PREPARING" -> {
                    Button(
                        onClick = onMarkReady,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8B5CF6)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("MARK READY FOR PICKUP", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                "READY_FOR_PICKUP", "READY" -> {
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
                            Text(
                                text = if (order.deliveryPersonName.isNullOrBlank()) "DISPATCHING DELIVERY PARTNER" else "RIDER: ${order.deliveryPersonName}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF8B5CF6)
                            )
                        }
                    }
                }
            }
        }
    }
}
