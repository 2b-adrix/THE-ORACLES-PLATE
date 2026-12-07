package com.example.theoraclesplate.ui.delivery.presentation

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
import com.example.theoraclesplate.ui.delivery.viewmodel.DeliveryDashboardViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeliveryOrderDetailsScreen(
    orderId: String,
    viewModel: DeliveryDashboardViewModel,
    onBack: () -> Unit,
    onOpenMapNavigation: (String) -> Unit
) {
    val state by viewModel.state.collectAsState()

    // Find requested order or fallback
    val order = state.assignedOrders.find { it.orderId == orderId }
        ?: state.activeOrders.find { it.orderId == orderId }
        ?: state.completedOrders.find { it.orderId == orderId }

    var currentStatus by remember { mutableStateOf(order?.status ?: "Accepted") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Order Details", color = Color.White) },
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
                .background(Color(0xFF14213D))
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Header Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1F2D4D))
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
                            color = Color.White,
                            fontSize = 18.sp
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFF22C55E).copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = currentStatus.uppercase(),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                color = Color(0xFF22C55E),
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Pickup Location Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1F2D4D))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("PICKUP LOCATION", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.5f))
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Main Warehouse, Gangrar", fontSize = 14.sp, color = Color.White, fontWeight = FontWeight.Medium)
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { onOpenMapNavigation(orderId) },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Navigation, contentDescription = "Map", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("OPEN IN MAPS & NAVIGATE")
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Delivery Location Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1F2D4D))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("DELIVERY LOCATION", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.5f))
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(order?.address ?: "Customer Address", fontSize = 14.sp, color = Color.White, fontWeight = FontWeight.Medium)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Customer Details Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1F2D4D))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("CUSTOMER DETAILS", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.5f))
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(order?.userName?.ifEmpty { "Rahul Kumar" } ?: "Rahul Kumar", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            Text("+91 98210-38491", fontSize = 12.sp, color = Color.White.copy(alpha = 0.6f))
                        }

                        IconButton(onClick = { /* Call Customer */ }) {
                            Icon(Icons.Default.Phone, contentDescription = "Call", tint = Color(0xFF22C55E))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Payment Details Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1F2D4D))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("PAYMENT DETAILS", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.5f))
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Amount to Collect:", fontSize = 14.sp, color = Color.White)
                        Text("₹${order?.totalAmount?.toInt() ?: 499}", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFF22C55E))
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Payment Type: ${order?.paymentMethod ?: "Cash on Delivery"}", fontSize = 12.sp, color = Color.White.copy(alpha = 0.7f))
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // ─── Status Stepper Button ─────────────────────────────────────────
            val nextStatusAction = when (currentStatus) {
                "Assigned" -> "ACCEPT ORDER"
                "Accepted" -> "ARRIVED AT PICKUP"
                "Arrived at Pickup" -> "PICKED UP PACKAGE"
                "Picked Up" -> "IN TRANSIT TO CUSTOMER"
                "In Transit" -> "ARRIVED AT DESTINATION"
                "Arrived at Destination" -> "MARK DELIVERED"
                else -> "DELIVERED"
            }

            Button(
                onClick = {
                    val newStatus = when (currentStatus) {
                        "Assigned" -> "Accepted"
                        "Accepted" -> "Arrived at Pickup"
                        "Arrived at Pickup" -> "Picked Up"
                        "Picked Up" -> "In Transit"
                        "In Transit" -> "Arrived at Destination"
                        "Arrived at Destination" -> "Delivered"
                        else -> "Delivered"
                    }
                    currentStatus = newStatus
                    viewModel.updateOrderStatus(orderId, newStatus)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF22C55E)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(nextStatusAction, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}
