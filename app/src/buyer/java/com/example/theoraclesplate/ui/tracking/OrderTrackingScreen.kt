package com.example.theoraclesplate.buyer.ui.tracking

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DirectionsBike
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.theoraclesplate.data.realtime.RealtimeConnectionState
import com.example.theoraclesplate.ui.components.OsmMapView

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderTrackingScreen(
    orderId: String,
    onBack: () -> Unit,
    viewModel: OrderTrackingViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(orderId) {
        viewModel.startTracking(orderId)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = state.order?.orderNumber?.takeIf { it.isNotBlank() }?.let { "Order $it" } ?: "Order Tracking",
                            color = Color.White,
                            fontSize = 18.sp
                        )
                        val liveBadge = when (state.connectionState) {
                            RealtimeConnectionState.CONNECTED -> "Live tracking connected"
                            RealtimeConnectionState.CONNECTING -> "Connecting live feed..."
                            RealtimeConnectionState.DISCONNECTED -> "Syncing via polling"
                        }
                        Text(
                            text = liveBadge,
                            color = if (state.connectionState == RealtimeConnectionState.CONNECTED) Color(0xFF4CAF50) else Color.White.copy(alpha = 0.65f),
                            fontSize = 11.sp
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF1E1E2C))
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            val order = state.order
            val tracking = state.tracking
            if (state.isLoading && order == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            } else if (order == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(state.error ?: "Unable to load order", color = Color.Red)
                }
            } else {
                val pickupLat = tracking?.pickupLat ?: order.pickupLat
                val pickupLng = tracking?.pickupLng ?: order.pickupLng
                val customerLat = tracking?.deliveryLat ?: order.deliveryLat ?: pickupLat ?: 24.5854
                val customerLng = tracking?.deliveryLng ?: order.deliveryLng ?: pickupLng ?: 73.7125
                val driverLat = tracking?.driverLat
                val driverLng = tracking?.driverLng

                OsmMapView(
                    driverLat = driverLat,
                    driverLng = driverLng,
                    customerLat = customerLat,
                    customerLng = customerLng,
                    pickupLat = pickupLat,
                    pickupLng = pickupLng,
                    routeToPickupFirst = order.status.equals("READY_FOR_PICKUP", ignoreCase = true),
                    modifier = Modifier.fillMaxSize()
                )

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(16.dp),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E2C).copy(alpha = 0.96f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 340.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(20.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Default.DirectionsBike,
                                            contentDescription = "Driver",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    val riderName = tracking?.deliveryPersonName?.takeIf { it.isNotBlank() }
                                        ?: order.deliveryPersonName?.takeIf { it.isNotBlank() }
                                        ?: "Delivery Partner Pending"
                                    Text(
                                        text = riderName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "${order.restaurantName.ifBlank { "Restaurant" }} • ${order.paymentMethod} (${order.paymentStatus.ifBlank { "PENDING" }})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.7f)
                                    )
                                    if (!tracking?.deliveryPersonPhone.isNullOrBlank()) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.Phone, contentDescription = null, tint = Color(0xFF4CAF50), modifier = Modifier.size(12.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = tracking!!.deliveryPersonPhone!!,
                                                fontSize = 11.sp,
                                                color = Color(0xFF4CAF50)
                                            )
                                        }
                                    }
                                }
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "₹${String.format("%.2f", order.totalAmount)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (driverLat != null && driverLng != null) {
                                    Text(
                                        text = "GPS LIVE",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF4CAF50)
                                    )
                                }
                            }
                        }

                        if (order.dispatchAlert || tracking?.dispatchAlert == true) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Warning, contentDescription = null, tint = Color(0xFFFFC107), modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Admin dispatch desk notified to assign a rider",
                                    color = Color(0xFFFFC107),
                                    fontSize = 12.sp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Current Status",
                                    fontSize = 12.sp,
                                    color = Color.White.copy(alpha = 0.6f)
                                )
                                Text(
                                    text = order.status.replace("_", " "),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (order.estimatedPrepMinutes != null) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xFF4CAF50).copy(alpha = 0.2f)
                                ) {
                                    Text(
                                        text = "Prep: ${order.estimatedPrepMinutes} mins",
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        color = Color(0xFF4CAF50),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }

                        if (!state.deliveryOtp.isNullOrBlank() && order.status !in setOf("DELIVERED", "CANCELLED", "REJECTED", "DELIVERY_FAILED")) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "DELIVERY VERIFICATION OTP",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = state.deliveryOtp!!,
                                            fontSize = 22.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color.White,
                                            letterSpacing = 4.sp
                                        )
                                        Text(
                                            text = "Share with your delivery partner at handoff",
                                            fontSize = 11.sp,
                                            color = Color.White.copy(alpha = 0.65f)
                                        )
                                    }
                                    TextButton(
                                        enabled = !state.isOtpLoading,
                                        onClick = { viewModel.refreshDeliveryOtp(orderId) }
                                    ) {
                                        Text(if (state.isOtpLoading) "..." else "Refresh")
                                    }
                                }
                            }
                        }

                        if (order.timeline.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("Timeline", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Spacer(modifier = Modifier.height(6.dp))
                            order.timeline.forEach { step ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = step.toStatus.replace("_", " "),
                                        color = Color.White.copy(alpha = 0.85f),
                                        fontSize = 12.sp
                                    )
                                    Text(
                                        text = step.note ?: step.createdAt?.take(16)?.replace("T", " ").orEmpty(),
                                        color = Color.White.copy(alpha = 0.55f),
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
