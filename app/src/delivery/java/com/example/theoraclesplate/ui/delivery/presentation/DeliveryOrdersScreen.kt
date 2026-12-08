package com.example.theoraclesplate.ui.delivery.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.theoraclesplate.model.DeliveryAssignmentDto
import com.example.theoraclesplate.ui.delivery.viewmodel.DeliveryDashboardViewModel

@Composable
fun DeliveryOrdersScreen(
    viewModel: DeliveryDashboardViewModel,
    onNavigateToOrderDetails: (String) -> Unit
) {
    val state by viewModel.state.collectAsState()
    var selectedFilter by remember { mutableStateOf("Active") }

    LaunchedEffect(Unit) {
        viewModel.loadDashboardData()
    }

    val filtered = when (selectedFilter) {
        "Offers" -> state.offers
        "Active" -> state.activeAssignments
        "Completed" -> state.completedAssignments
        else -> state.offers + state.activeAssignments + state.completedAssignments
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF14213D))
            .padding(16.dp)
    ) {
        Text(
            text = "Delivery Assignments",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )

        Spacer(modifier = Modifier.height(14.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Active", "Offers", "Completed", "All").forEach { filter ->
                FilterChip(
                    selected = selectedFilter == filter,
                    onClick = { selectedFilter = filter },
                    label = { Text(filter, color = Color.White) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        containerColor = Color(0xFF1F2D4D)
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                Text(text = "No $selectedFilter assignments found.", color = Color.White.copy(alpha = 0.6f))
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(filtered, key = { it.id }) { assignment ->
                    AssignmentItemCard(
                        assignment = assignment,
                        onClick = { onNavigateToOrderDetails(assignment.orderId) }
                    )
                }
            }
        }
    }
}

@Composable
fun AssignmentItemCard(
    assignment: DeliveryAssignmentDto,
    onClick: () -> Unit
) {
    val statusText = assignment.orderStatus.ifBlank { assignment.status }
    val statusColor = when (statusText.uppercase()) {
        "OFFERED", "READY_FOR_PICKUP" -> Color(0xFFF59E0B)
        "ACCEPTED", "PICKED_UP", "OUT_FOR_DELIVERY" -> Color(0xFF2196F3)
        "DELIVERED" -> Color(0xFF22C55E)
        else -> Color(0xFFEF4444)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1F2D4D))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = assignment.orderNumber ?: "Order #${assignment.orderId.take(8).uppercase()}",
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 15.sp
                    )
                    Surface(shape = RoundedCornerShape(6.dp), color = statusColor.copy(alpha = 0.2f)) {
                        Text(
                            text = statusText.replace("_", " "),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            color = statusColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Store, contentDescription = "Pickup", tint = Color(0xFF22C55E), modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = assignment.restaurantName.ifBlank { assignment.restaurantAddress },
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.75f)
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LocationOn, contentDescription = "Drop", tint = Color(0xFFEF4444), modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = assignment.deliveryAddress,
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.75f)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Order: ₹${String.format("%.2f", assignment.orderTotal)} (${assignment.paymentMethod}) • Payout ₹${String.format("%.0f", assignment.estimatedPayout)}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Icon(Icons.Default.ChevronRight, contentDescription = "Details", tint = Color.White.copy(alpha = 0.5f))
        }
    }
}
