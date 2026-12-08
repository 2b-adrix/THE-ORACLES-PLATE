package com.example.theoraclesplate.ui.delivery.presentation

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.theoraclesplate.model.DeliveryAssignmentDto
import com.example.theoraclesplate.ui.delivery.viewmodel.DeliveryDashboardViewModel
import com.example.theoraclesplate.ui.notifications.NotificationBellButton

@Composable
fun DeliveryDashboardScreen(
    viewModel: DeliveryDashboardViewModel,
    onNavigateToOrderDetails: (String) -> Unit
) {
    val state by viewModel.state.collectAsState()

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            if (!state.isOnline) {
                viewModel.toggleOnlineStatus()
            } else {
                viewModel.startLiveLocationTracking()
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.loadDashboardData()
    }

    LaunchedEffect(state.isOnline) {
        if (state.isOnline) {
            viewModel.startLiveLocationTracking()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF14213D))
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = state.deliveryBoyName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = "Partner: ${state.deliveryBoyId.take(12)} • KYC: ${state.kycStatus}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.65f)
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                NotificationBellButton(tint = Color.White)
                IconButton(onClick = { viewModel.loadDashboardData() }) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = Color.White)
                }
            }
        }

        if (!state.errorMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF7F1D1D)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = state.errorMessage!!,
                    color = Color.White,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        val isApproved = state.kycStatus.equals("APPROVED", ignoreCase = true)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = when {
                    !isApproved -> Color(0xFF422006)
                    state.isOnline -> Color(0xFF1B382B)
                    else -> Color(0xFF381B1B)
                }
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    !isApproved -> Color(0xFFF59E0B)
                                    state.isOnline -> Color(0xFF22C55E)
                                    else -> Color(0xFFEF4444)
                                }
                            )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when {
                            !isApproved -> "KYC ${state.kycStatus}"
                            state.isOnline && state.isGpsStreaming -> "ONLINE • LIVE GPS"
                            state.isOnline -> "ONLINE FOR DISPATCH"
                            else -> "OFFLINE"
                        },
                        fontWeight = FontWeight.Bold,
                        color = when {
                            !isApproved -> Color(0xFFFBBF24)
                            state.isOnline -> Color(0xFF22C55E)
                            else -> Color(0xFFEF4444)
                        },
                        fontSize = 13.sp
                    )
                }

                Button(
                    onClick = {
                        if (!state.isOnline && !viewModel.hasLocationPermission()) {
                            locationPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        } else {
                            viewModel.toggleOnlineStatus()
                        }
                    },
                    enabled = isApproved,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (state.isOnline) Color(0xFFEF4444) else Color(0xFF22C55E)
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = if (state.isOnline) "GO OFFLINE" else "GO ONLINE",
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 12.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "PERFORMANCE",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = Color.White.copy(alpha = 0.6f)
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricCard("Deliveries", "${state.todayDeliveriesCount}", Icons.Default.DirectionsBike, Color(0xFF2196F3), Modifier.weight(1f))
            MetricCard("Earnings", "₹${String.format("%.0f", state.todayEarnings)}", Icons.Default.AccountBalanceWallet, Color(0xFF22C55E), Modifier.weight(1f))
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricCard("New Offers", "${state.pendingOrdersCount}", Icons.Default.HourglassEmpty, Color(0xFFF59E0B), Modifier.weight(1f))
            MetricCard("Active", "${state.inProgressOrdersCount}", Icons.Default.LocalShipping, Color(0xFF9C27B0), Modifier.weight(1f))
        }

        Spacer(modifier = Modifier.height(22.dp))

        Text(
            text = "ASSIGNMENT OFFERS",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = Color.White.copy(alpha = 0.6f)
        )

        Spacer(modifier = Modifier.height(10.dp))

        if (state.offers.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1F2D4D))
            ) {
                Box(modifier = Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = if (state.isOnline) "Waiting for nearby delivery offers..." else "Go online to receive assignment offers.",
                        color = Color.White.copy(alpha = 0.65f)
                    )
                }
            }
        } else {
            state.offers.forEach { offer ->
                AssignedOfferCard(
                    offer = offer,
                    onViewDetails = { onNavigateToOrderDetails(offer.orderId) },
                    onAccept = { viewModel.acceptOffer(offer.id) },
                    onReject = { viewModel.rejectOffer(offer.id) }
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
        }

        if (state.activeAssignments.isNotEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "ACTIVE DELIVERIES",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White.copy(alpha = 0.6f)
            )
            Spacer(modifier = Modifier.height(10.dp))
            state.activeAssignments.forEach { active ->
                AssignmentItemCard(
                    assignment = active,
                    onClick = { onNavigateToOrderDetails(active.orderId) }
                )
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}

@Composable
fun MetricCard(
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1F2D4D))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Icon(imageVector = icon, contentDescription = title, tint = color, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = value, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Text(text = title, fontSize = 12.sp, color = Color.White.copy(alpha = 0.6f))
        }
    }
}

@Composable
fun AssignedOfferCard(
    offer: DeliveryAssignmentDto,
    onViewDetails: () -> Unit,
    onAccept: () -> Unit,
    onReject: () -> Unit
) {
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
                    text = offer.orderNumber ?: "Order #${offer.orderId.take(8).uppercase()}",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 16.sp
                )
                Surface(shape = RoundedCornerShape(6.dp), color = Color(0xFFF59E0B).copy(alpha = 0.2f)) {
                    Text(
                        text = "OFFER #${offer.attemptNumber}",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        color = Color(0xFFF59E0B),
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(verticalAlignment = Alignment.Top) {
                Icon(Icons.Default.Store, contentDescription = "Pickup", tint = Color(0xFF22C55E), modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text("Pickup • ${offer.restaurantName}", fontSize = 11.sp, color = Color.White.copy(alpha = 0.6f))
                    Text(offer.restaurantAddress.ifBlank { offer.restaurantName }, fontSize = 13.sp, color = Color.White, fontWeight = FontWeight.Medium)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(verticalAlignment = Alignment.Top) {
                Icon(Icons.Default.LocationOn, contentDescription = "Drop", tint = Color(0xFFEF4444), modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text("Drop • ${offer.buyerName}", fontSize = 11.sp, color = Color.White.copy(alpha = 0.6f))
                    Text(offer.deliveryAddress, fontSize = 13.sp, color = Color.White, fontWeight = FontWeight.Medium)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = "Distance: ${offer.distanceKm?.let { String.format("%.1f KM", it) } ?: "Nearby"}",
                    fontSize = 12.sp,
                    color = Color.White.copy(alpha = 0.7f)
                )
                Text(
                    text = "Payout: ₹${String.format("%.0f", offer.estimatedPayout)} • ${offer.paymentMethod}",
                    fontSize = 12.sp,
                    color = Color(0xFF22C55E),
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onReject,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("REJECT", color = Color(0xFFEF4444), fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = onViewDetails,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("DETAILS", color = Color.White, fontSize = 12.sp)
                }
                Button(
                    onClick = onAccept,
                    modifier = Modifier.weight(1.2f),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF22C55E)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("ACCEPT", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
