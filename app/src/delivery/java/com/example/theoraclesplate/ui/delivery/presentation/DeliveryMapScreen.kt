package com.example.theoraclesplate.ui.delivery.presentation

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.theoraclesplate.ui.components.OsmMapView
import com.example.theoraclesplate.ui.delivery.viewmodel.DeliveryDashboardViewModel

@Composable
fun DeliveryMapScreen(
    viewModel: DeliveryDashboardViewModel
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(state.isOnline) {
        if (state.isOnline) {
            viewModel.startLiveLocationTracking()
        }
    }

    val active = state.activeAssignments.firstOrNull() ?: state.offers.firstOrNull()
    val driverLat = state.profile?.currentLat
    val driverLng = state.profile?.currentLng
    val pickupLat = active?.pickupLat
    val pickupLng = active?.pickupLng
    val dropLat = active?.deliveryLat ?: pickupLat ?: driverLat ?: 24.5854
    val dropLng = active?.deliveryLng ?: pickupLng ?: driverLng ?: 73.7125

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF14213D))
    ) {
        OsmMapView(
            driverLat = driverLat,
            driverLng = driverLng,
            customerLat = dropLat,
            customerLng = dropLng,
            pickupLat = pickupLat,
            pickupLng = pickupLng,
            routeToPickupFirst = active?.orderStatus.equals("READY_FOR_PICKUP", ignoreCase = true),
            modifier = Modifier.fillMaxSize()
        )

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(16.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF14213D).copy(alpha = 0.95f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (active != null) "ACTIVE ROUTE" else "NO ACTIVE DELIVERY",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF22C55E)
                    )
                    Text(
                        text = active?.deliveryAddress ?: "Accept an assignment to view route",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                if (active != null) {
                    Button(
                        onClick = {
                            val gmmIntentUri = Uri.parse("google.navigation:q=$dropLat,$dropLng")
                            val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri)
                            runCatching { context.startActivity(mapIntent) }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Navigation, contentDescription = "Navigate", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("MAPS", fontSize = 12.sp)
                    }
                }
            }
        }

        if (active != null) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(16.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1F2D4D).copy(alpha = 0.95f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Pickup: ${active.restaurantName}", fontSize = 11.sp, color = Color.White.copy(alpha = 0.65f))
                            Text(
                                text = active.orderNumber ?: "Order #${active.orderId.take(8).uppercase()}",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        Surface(shape = RoundedCornerShape(8.dp), color = Color(0xFF22C55E).copy(alpha = 0.2f)) {
                            Text(
                                text = active.distanceKm?.let { String.format("%.1f KM", it) } ?: active.orderStatus,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                color = Color(0xFF22C55E),
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (active.orderStatus.equals("READY_FOR_PICKUP", ignoreCase = true)) {
                        Button(
                            onClick = { viewModel.confirmPickup(active.orderId) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3B82F6)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("CONFIRM PICKUP", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
