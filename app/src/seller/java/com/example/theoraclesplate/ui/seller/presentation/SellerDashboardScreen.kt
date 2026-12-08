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
import com.example.theoraclesplate.ui.notifications.NotificationBellButton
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
    var showCreateDialog by remember { mutableStateOf(false) }
    var rejectOrderId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        viewModel.loadSellerDashboard()
    }

    if (showCreateDialog) {
        CreateRestaurantDialog(
            cities = state.cities,
            onDismiss = { showCreateDialog = false },
            onCreate = { name, cityId, address, phone ->
                viewModel.createRestaurant(name, cityId, address, phone)
                showCreateDialog = false
            }
        )
    }

    if (rejectOrderId != null) {
        var reason by remember { mutableStateOf("Kitchen unable to fulfill right now") }
        AlertDialog(
            onDismissRequest = { rejectOrderId = null },
            title = { Text("Reject Order") },
            text = {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Rejection Reason") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.rejectOrder(rejectOrderId!!, reason)
                        rejectOrderId = null
                    }
                ) {
                    Text("Reject Order", color = Color(0xFFEF4444), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { rejectOrderId = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    val initials = remember(state.sellerName) {
        state.sellerName.trim().split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifBlank { "SP" }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAFC))
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(text = "Partner Hub,", fontSize = 13.sp, color = Color(0xFF64748B))
                Text(
                    text = state.sellerName,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF172033)
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                NotificationBellButton(tint = Color(0xFF14213D))
                IconButton(onClick = { viewModel.loadSellerDashboard() }) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = Color(0xFF14213D))
                }
                Spacer(modifier = Modifier.width(4.dp))
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF14213D),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(initials, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
            }
        }

        if (!state.errorMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFEE2E2)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = state.errorMessage!!,
                    color = Color(0xFFB91C1C),
                    fontSize = 12.sp,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Restaurant Selector Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF14213D))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "CURRENT RESTAURANT",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.6f)
                    )
                    TextButton(onClick = { showCreateDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = Color(0xFFF97316), modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("New Outlet", color = Color(0xFFF97316), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                val selected = state.selectedRestaurant
                if (selected == null) {
                    Text(
                        text = "No restaurant registered yet. Tap 'New Outlet' to onboard your first kitchen.",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 13.sp
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showRestaurantDropdown = true },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Storefront, contentDescription = "Store", tint = Color(0xFFF97316), modifier = Modifier.size(24.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = selected.name,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = "${selected.city} • ${selected.status}",
                                    fontSize = 12.sp,
                                    color = Color.White.copy(alpha = 0.75f)
                                )
                            }
                        }
                        Icon(Icons.Default.ArrowDropDown, contentDescription = "Switch", tint = Color.White)
                    }

                    DropdownMenu(
                        expanded = showRestaurantDropdown,
                        onDismissRequest = { showRestaurantDropdown = false }
                    ) {
                        state.availableRestaurants.forEach { branch ->
                            DropdownMenuItem(
                                text = { Text("${branch.name} (${branch.city}) • ${branch.status}") },
                                onClick = {
                                    viewModel.selectRestaurant(branch)
                                    showRestaurantDropdown = false
                                }
                            )
                        }
                    }
                }
            }
        }

        if (state.selectedRestaurant != null) {
            Spacer(modifier = Modifier.height(14.dp))
            val isApproved = state.selectedRestaurant?.status.equals("APPROVED", ignoreCase = true)

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = when {
                        !isApproved -> Color(0xFFFEF3C7)
                        state.isOnline -> Color(0xFFDCFCE7)
                        else -> Color(0xFFFEE2E2)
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
                                        !isApproved -> Color(0xFFD97706)
                                        state.isOnline -> Color(0xFF22C55E)
                                        else -> Color(0xFFEF4444)
                                    }
                                )
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when {
                                !isApproved -> "APPROVAL ${state.selectedRestaurant?.status}"
                                state.isOnline -> "RESTAURANT IS ONLINE"
                                else -> "RESTAURANT IS OFFLINE"
                            },
                            fontWeight = FontWeight.Bold,
                            color = when {
                                !isApproved -> Color(0xFF92400E)
                                state.isOnline -> Color(0xFF15803D)
                                else -> Color(0xFFB91C1C)
                            },
                            fontSize = 13.sp
                        )
                    }

                    Button(
                        onClick = { viewModel.toggleOnlineStatus() },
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
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text("PERFORMANCE", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
        Spacer(modifier = Modifier.height(10.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DashboardMetricCard(
                title = "Total Orders",
                value = "${state.todayOrdersCount}",
                icon = Icons.Default.ReceiptLong,
                iconColor = Color(0xFF3B82F6),
                modifier = Modifier.weight(1f)
            )
            DashboardMetricCard(
                title = "Completed Sales",
                value = "₹${state.todayRevenue.toInt()}",
                icon = Icons.Default.Payments,
                iconColor = Color(0xFF22C55E),
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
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

        Spacer(modifier = Modifier.height(20.dp))

        Text("QUICK ACTIONS", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
        Spacer(modifier = Modifier.height(10.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            QuickActionButton("View Orders", Icons.Default.ListAlt, onNavigateToOrders, Modifier.weight(1f))
            QuickActionButton("Manage Menu", Icons.Default.RestaurantMenu, onNavigateToMenu, Modifier.weight(1f))
        }

        Spacer(modifier = Modifier.height(20.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("INCOMING ORDERS", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
            Text(
                text = "See All",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFF97316),
                modifier = Modifier.clickable(onClick = onNavigateToOrders)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (state.incomingOrders.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Box(modifier = Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                    Text("No incoming orders right now.", color = Color(0xFF64748B))
                }
            }
        } else {
            state.incomingOrders.forEach { order ->
                IncomingOrderCard(
                    orderNumber = order.orderNumber.ifBlank { order.orderId.take(8).uppercase() },
                    itemsCount = order.items.size,
                    totalAmount = order.totalAmount,
                    customerName = order.userName.ifEmpty { "Customer" },
                    onViewDetails = { onNavigateToOrderDetails(order.orderId) },
                    onAccept = { viewModel.acceptOrder(order.orderId) },
                    onReject = { rejectOrderId = order.orderId }
                )
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun CreateRestaurantDialog(
    cities: List<com.example.theoraclesplate.model.CityDto>,
    onDismiss: () -> Unit,
    onCreate: (String, String, String, String?) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var selectedCityId by remember { mutableStateOf(cities.firstOrNull()?.id.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Restaurant Outlet") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Restaurant Name") }, singleLine = true)
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Full Street Address") })
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Contact Phone (Optional)") }, singleLine = true)
                if (cities.isNotEmpty()) {
                    Text("Service City", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        cities.forEach { city ->
                            FilterChip(
                                selected = selectedCityId == city.id,
                                onClick = { selectedCityId = city.id },
                                label = { Text(city.name) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && address.isNotBlank() && selectedCityId.isNotBlank(),
                onClick = { onCreate(name, selectedCityId, address, phone.ifBlank { null }) }
            ) {
                Text("Create", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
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
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(imageVector = icon, contentDescription = label, tint = Color(0xFFF97316), modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = label, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF172033))
        }
    }
}

@Composable
fun IncomingOrderCard(
    orderNumber: String,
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
                Text(text = orderNumber, fontWeight = FontWeight.Bold, color = Color(0xFF14213D), fontSize = 16.sp)
                Surface(shape = RoundedCornerShape(6.dp), color = Color(0xFFF97316).copy(alpha = 0.15f)) {
                    Text(
                        text = "AWAITING SELLER",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        color = Color(0xFFF97316),
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text("Customer: $customerName", fontSize = 13.sp, color = Color(0xFF64748B))
            Text("Items: $itemsCount | Total: ₹${String.format("%.2f", totalAmount)}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF172033))
            Spacer(modifier = Modifier.height(14.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
