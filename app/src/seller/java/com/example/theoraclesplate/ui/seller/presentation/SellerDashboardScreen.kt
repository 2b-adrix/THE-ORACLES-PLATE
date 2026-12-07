package com.example.theoraclesplate.ui.seller.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import com.example.theoraclesplate.ui.seller.viewmodel.RestaurantBranch
import com.example.theoraclesplate.ui.seller.viewmodel.SellerDashboardViewModel

@Composable
fun SellerDashboardScreen(
    viewModel: SellerDashboardViewModel,
    onNavigateToOrders: () -> Unit,
    onNavigateToMenu: () -> Unit,
    onNavigateToOrderDetails: (String) -> Unit
) {
    val state by viewModel.state.collectAsState()
    var showRestaurantDropdown by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAFC))
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        // ─── Header: Greeting & Profile Avatar ──────────────────────────────
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Good Morning,",
                    fontSize = 13.sp,
                    color = Color(0xFF64748B)
                )
                Text(
                    text = state.sellerName,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF172033)
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { /* Open Notifications */ }) {
                    BadgedBox(badge = { Badge { Text("3") } }) {
                        Icon(
                            Icons.Default.Notifications,
                            contentDescription = "Notifications",
                            tint = Color(0xFF14213D)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    shape = CircleShape,
                    color = Color(0xFF14213D),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("AM", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // ─── Restaurant Selector Card ─────────────────────────────────────────
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF14213D))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "CURRENT RESTAURANT",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = 0.6f)
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showRestaurantDropdown = true },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Storefront, contentDescription = "Store", tint = Color(0xFFF97316), modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = state.selectedRestaurant.name,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = state.selectedRestaurant.city,
                                fontSize = 12.sp,
                                color = Color.White.copy(alpha = 0.7f)
                            )
                        }
                    }

                    Icon(
                        Icons.Default.ArrowDropDown,
                        contentDescription = "Switch",
                        tint = Color.White
                    )
                }

                DropdownMenu(
                    expanded = showRestaurantDropdown,
                    onDismissRequest = { showRestaurantDropdown = false }
                ) {
                    state.availableRestaurants.forEach { branch ->
                        DropdownMenuItem(
                            text = { Text("${branch.name} (${branch.city})") },
                            onClick = {
                                viewModel.selectRestaurant(branch)
                                showRestaurantDropdown = false
                            }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // ─── Online / Offline Status Toggle ──────────────────────────────────
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (state.isOnline) Color(0xFFDCFCE7) else Color(0xFFFEE2E2)
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(if (state.isOnline) Color(0xFF22C55E) else Color(0xFFEF4444))
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (state.isOnline) "RESTAURANT IS ONLINE" else "RESTAURANT IS OFFLINE",
                        fontWeight = FontWeight.Bold,
                        color = if (state.isOnline) Color(0xFF15803D) else Color(0xFFB91C1C),
                        fontSize = 13.sp
                    )
                }

                Button(
                    onClick = { viewModel.toggleOnlineStatus() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (state.isOnline) Color(0xFFEF4444) else Color(0xFF22C55E)
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = if (state.isOnline) "GO OFFLINE" else "GO ONLINE",
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 11.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // ─── Today's Performance Grid ────────────────────────────────────────
        Text(
            text = "TODAY'S PERFORMANCE",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF64748B)
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DashboardMetricCard(
                title = "Total Orders",
                value = "${state.todayOrdersCount}",
                icon = Icons.Default.ReceiptLong,
                iconColor = Color(0xFF3B82F6),
                modifier = Modifier.weight(1f)
            )

            DashboardMetricCard(
                title = "Revenue",
                value = "₹${state.todayRevenue.toInt()}",
                icon = Icons.Default.Payments,
                iconColor = Color(0xFF22C55E),
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DashboardMetricCard(
                title = "Pending Orders",
                value = "${state.pendingOrdersCount}",
                icon = Icons.Default.HourglassTop,
                iconColor = Color(0xFFF97316),
                modifier = Modifier.weight(1f)
            )

            DashboardMetricCard(
                title = "Completed",
                value = "${state.completedOrdersCount}",
                icon = Icons.Default.CheckCircle,
                iconColor = Color(0xFF10B981),
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // ─── Quick Actions ───────────────────────────────────────────────────
        Text(
            text = "QUICK ACTIONS",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF64748B)
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            QuickActionButton(
                label = "View Orders",
                icon = Icons.Default.ListAlt,
                onClick = onNavigateToOrders,
                modifier = Modifier.weight(1f)
            )

            QuickActionButton(
                label = "Manage Menu",
                icon = Icons.Default.RestaurantMenu,
                onClick = onNavigateToMenu,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // ─── Incoming Orders Section ─────────────────────────────────────────
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "INCOMING ORDERS",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF64748B)
            )

            Text(
                text = "See All",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFF97316),
                modifier = Modifier.clickable(onClick = onNavigateToOrders)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (state.incomingOrders.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No pending orders right now.",
                        color = Color(0xFF64748B)
                    )
                }
            }
        } else {
            state.incomingOrders.forEach { order ->
                IncomingOrderCard(
                    orderId = order.orderId,
                    itemsCount = order.items.size,
                    totalAmount = order.totalAmount,
                    customerName = order.userName.ifEmpty { "Customer" },
                    onViewDetails = { onNavigateToOrderDetails(order.orderId) },
                    onAccept = { viewModel.updateOrderStatus(order.orderId, "Accepted") },
                    onReject = { viewModel.updateOrderStatus(order.orderId, "Cancelled") }
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
fun DashboardMetricCard(
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Icon(imageVector = icon, contentDescription = title, tint = iconColor, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = value, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF172033))
            Text(text = title, fontSize = 12.sp, color = Color(0xFF64748B))
        }
    }
}

@Composable
fun QuickActionButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(imageVector = icon, contentDescription = label, tint = Color(0xFFF97316), modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = label, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF172033))
        }
    }
}

@Composable
fun IncomingOrderCard(
    orderId: String,
    itemsCount: Int,
    totalAmount: Double,
    customerName: String,
    onViewDetails: () -> Unit,
    onAccept: () -> Unit,
    onReject: () -> Unit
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
                    text = "Order #${orderId.take(8).uppercase()}",
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF14213D),
                    fontSize = 16.sp
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color(0xFFF97316).copy(alpha = 0.15f)
                ) {
                    Text(
                        text = "NEW ORDER",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        color = Color(0xFFF97316),
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text("Customer: $customerName", fontSize = 13.sp, color = Color(0xFF64748B))
            Text("Items: $itemsCount | Total: ₹${totalAmount.toInt()}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF172033))

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onReject,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFEF4444))
                ) {
                    Text("REJECT", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = onAccept,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF22C55E)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("ACCEPT", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }

                Button(
                    onClick = onViewDetails,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF14213D)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("DETAILS", fontSize = 11.sp, color = Color.White)
                }
            }
        }
    }
}
