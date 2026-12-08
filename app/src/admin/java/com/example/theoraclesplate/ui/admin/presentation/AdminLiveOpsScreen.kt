package com.example.theoraclesplate.ui.admin.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.theoraclesplate.data.realtime.RealtimeConnectionState
import com.example.theoraclesplate.model.DeliveryProfileDto
import com.example.theoraclesplate.model.Order
import com.example.theoraclesplate.ui.admin.viewmodel.AdminDashboardViewModel
import com.example.theoraclesplate.ui.notifications.NotificationBellButton

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminLiveOpsScreen(
    viewModel: AdminDashboardViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    var assignTargetOrder by remember { mutableStateOf<Order?>(null) }

    LaunchedEffect(Unit) {
        viewModel.loadDashboardData()
    }

    if (assignTargetOrder != null) {
        val approvedPartners = state.deliveryPartners.filter { it.kycStatus.equals("APPROVED", ignoreCase = true) }
        DriverAssignDialog(
            order = assignTargetOrder!!,
            partners = approvedPartners,
            onDismiss = { assignTargetOrder = null },
            onAssign = { partnerId ->
                viewModel.assignDriver(assignTargetOrder!!.orderId, partnerId, "Manual admin override")
                assignTargetOrder = null
            }
        )
    }

    val activeOrders = remember(state.allOrders) {
        state.allOrders.filter { it.status !in setOf("DELIVERED", "CANCELLED", "REJECTED") }
            .sortedByDescending { it.dispatchAlert }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Live Operations Center", color = Color.White, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                actions = {
                    NotificationBellButton(tint = Color.White)
                    IconButton(onClick = { viewModel.loadDashboardData() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = Color.White)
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
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF14213D))
            ) {
                Row(modifier = Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Sensors, contentDescription = "Live Radar", tint = Color(0xFF22C55E), modifier = Modifier.size(32.dp))
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        val liveLabel = if (state.liveConnectionState == RealtimeConnectionState.CONNECTED) {
                            "REAL-TIME DISPATCH MONITOR • LIVE WS"
                        } else {
                            "REAL-TIME DISPATCH MONITOR"
                        }
                        Text(liveLabel, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF22C55E))
                        Text(
                            text = "${activeOrders.size} active orders • ${state.dispatchAlertsCount} alerts • ${state.deliveryPartners.count { it.isOnline }} riders online",
                            fontSize = 13.sp,
                            color = Color.White
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text("ACTIVE ORDERS & MANUAL OVERRIDE", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
            Spacer(modifier = Modifier.height(10.dp))

            if (activeOrders.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        Text("No active live orders right now.", color = Color(0xFF64748B))
                    }
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(activeOrders, key = { it.orderId }) { order ->
                        val liveCoords = order.deliveryPersonId?.let { id ->
                            state.liveDriverLocations[id]
                                ?: state.deliveryPartners.firstOrNull { it.userId == id }
                                    ?.let { p -> if (p.currentLat != null && p.currentLng != null) p.currentLat to p.currentLng else null }
                        }
                        LiveOrderRow(
                            order = order,
                            driverCoords = liveCoords,
                            onAssignClick = { assignTargetOrder = order }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DriverAssignDialog(
    order: Order,
    partners: List<DeliveryProfileDto>,
    onDismiss: () -> Unit,
    onAssign: (String) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Assign Delivery Partner") },
        text = {
            if (partners.isEmpty()) {
                Text("No approved delivery partners available.")
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 260.dp)) {
                    items(partners) { partner ->
                        TextButton(
                            onClick = { onAssign(partner.userId) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "${partner.name} (${if (partner.isOnline) "ONLINE" else "OFFLINE"})",
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${partner.cityName} • ${partner.vehicleType ?: "Rider"}",
                                    fontSize = 12.sp,
                                    color = Color.Gray
                                )
                            }
                        }
                        HorizontalDivider()
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun LiveOrderRow(
    order: Order,
    driverCoords: Pair<Double, Double>? = null,
    onAssignClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (order.dispatchAlert) Color(0xFFFEF2F2) else Color.White
        ),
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
                    fontSize = 15.sp,
                    color = Color(0xFF172033)
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = (if (order.dispatchAlert) Color(0xFFEF4444) else Color(0xFF3B82F6)).copy(alpha = 0.15f)
                ) {
                    Text(
                        text = if (order.dispatchAlert) "DISPATCH ALERT" else order.status.replace("_", " "),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        color = if (order.dispatchAlert) Color(0xFFEF4444) else Color(0xFF3B82F6),
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text("Restaurant: ${order.restaurantName}", fontSize = 12.sp, color = Color(0xFF172033))
            Text("Customer: ${order.userName.ifEmpty { "Customer" }} • ${order.address}", fontSize = 12.sp, color = Color(0xFF64748B))
            Text(
                text = "Rider: ${order.deliveryPersonName ?: "Unassigned"} • ₹${String.format("%.2f", order.totalAmount)} (${order.paymentMethod})",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFF97316)
            )
            if (driverCoords != null) {
                Text(
                    text = "Live GPS: ${String.format("%.4f", driverCoords.first)}, ${String.format("%.4f", driverCoords.second)}",
                    fontSize = 11.sp,
                    color = Color(0xFF22C55E),
                    fontWeight = FontWeight.Medium
                )
            }

            if (order.status in setOf("READY_FOR_PICKUP", "PICKED_UP", "OUT_FOR_DELIVERY")) {
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = onAssignClick,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF14213D)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (order.deliveryPersonId == null) "ASSIGN DELIVERY PARTNER" else "REASSIGN PARTNER",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}
