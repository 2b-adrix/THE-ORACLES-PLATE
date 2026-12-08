package com.example.theoraclesplate.ui.admin.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.theoraclesplate.ui.admin.viewmodel.AdminDashboardViewModel
import com.example.theoraclesplate.ui.notifications.NotificationBellButton

@Composable
fun AdminDashboardScreen(
    viewModel: AdminDashboardViewModel,
    onNavigateToSection: (String) -> Unit
) {
    val state by viewModel.state.collectAsState()
    var searchInput by remember { mutableStateOf(state.globalSearchQuery) }

    LaunchedEffect(Unit) {
        viewModel.loadDashboardData()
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
                Text(
                    text = "ADMIN COMMAND CENTER",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFFF97316)
                )
                Text(
                    text = "Welcome, ${state.adminName}",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF172033)
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                NotificationBellButton(tint = Color(0xFF14213D))
                IconButton(onClick = { viewModel.loadDashboardData() }) {
                    BadgedBox(
                        badge = {
                            val badgeCount = state.pendingSellers.size + state.pendingRestaurants.size + state.dispatchAlertsCount
                            if (badgeCount > 0) Badge { Text("$badgeCount") }
                        }
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = Color(0xFF14213D))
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

        Spacer(modifier = Modifier.height(14.dp))

        OutlinedTextField(
            value = searchInput,
            onValueChange = {
                searchInput = it
                viewModel.onSearchQueryChanged(it)
            },
            placeholder = { Text("Search orders, buyers, sellers, restaurants...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                focusedBorderColor = Color(0xFFF97316)
            )
        )

        Spacer(modifier = Modifier.height(18.dp))

        Text("PLATFORM OVERVIEW", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
        Spacer(modifier = Modifier.height(10.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AdminMetricCard("Buyers", "${state.totalBuyersCount}", Icons.Default.People, Color(0xFF3B82F6), Modifier.weight(1f))
            AdminMetricCard("Restaurants", "${state.totalRestaurantsCount}", Icons.Default.Storefront, Color(0xFFF97316), Modifier.weight(1f))
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AdminMetricCard("Partners", "${state.totalDeliveryPartnersCount}", Icons.Default.DirectionsBike, Color(0xFF8B5CF6), Modifier.weight(1f))
            AdminMetricCard("Delivered Sales", "₹${String.format("%.0f", state.totalRevenue)}", Icons.Default.Payments, Color(0xFF22C55E), Modifier.weight(1f))
        }

        Spacer(modifier = Modifier.height(22.dp))

        Text("OPERATIONAL ALERTS", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
        Spacer(modifier = Modifier.height(10.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                AlertItemRow(
                    title = "${state.pendingSellers.size} Sellers • ${state.pendingRestaurants.size} Restaurants Pending",
                    subtitle = "Tap to approve new seller accounts & outlets",
                    iconColor = Color(0xFFF97316),
                    onClick = { onNavigateToSection("pending_sellers") }
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = Color(0xFFE2E8F0))
                AlertItemRow(
                    title = "${state.dispatchAlertsCount} Unassigned Dispatch Alerts",
                    subtitle = "Orders awaiting manual delivery partner assignment",
                    iconColor = if (state.dispatchAlertsCount > 0) Color(0xFFEF4444) else Color(0xFF22C55E),
                    onClick = { onNavigateToSection("live_ops") }
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = Color(0xFFE2E8F0))
                AlertItemRow(
                    title = "Platform Commission: ₹${String.format("%.2f", state.platformCommission)}",
                    subtitle = "Delivered orders: ${state.allOrders.count { it.status == "DELIVERED" }}",
                    iconColor = Color(0xFF3B82F6),
                    onClick = { onNavigateToSection("finance") }
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        Text("MANAGEMENT MODULES", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
        Spacer(modifier = Modifier.height(10.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AdminShortcutCard("Live Ops", Icons.Default.Sensors, Color(0xFF22C55E), { onNavigateToSection("live_ops") }, Modifier.weight(1f))
            AdminShortcutCard("Users", Icons.Default.People, Color(0xFF3B82F6), { onNavigateToSection("all_users") }, Modifier.weight(1f))
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AdminShortcutCard("Approvals", Icons.Default.Storefront, Color(0xFFF97316), { onNavigateToSection("pending_sellers") }, Modifier.weight(1f))
            AdminShortcutCard("Delivery KYC", Icons.Default.DirectionsBike, Color(0xFF8B5CF6), { onNavigateToSection("delivery_management") }, Modifier.weight(1f))
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AdminShortcutCard("Orders", Icons.AutoMirrored.Filled.ReceiptLong, Color(0xFF10B981), { onNavigateToSection("all_orders") }, Modifier.weight(1f))
            AdminShortcutCard("Cities", Icons.Default.LocationCity, Color(0xFF0EA5E9), { onNavigateToSection("city_management") }, Modifier.weight(1f))
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AdminShortcutCard(
                "Support (${state.openSupportTicketsCount})",
                Icons.Default.SupportAgent,
                Color(0xFFEC4899),
                { onNavigateToSection("support_audit") },
                Modifier.weight(1f)
            )
            AdminShortcutCard("Finance", Icons.Default.AccountBalance, Color(0xFF6366F1), { onNavigateToSection("finance") }, Modifier.weight(1f))
        }
    }
}

@Composable
fun AdminMetricCard(
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Icon(icon, contentDescription = title, tint = color, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.height(8.dp))
            Text(value, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF172033))
            Text(title, fontSize = 12.sp, color = Color(0xFF64748B))
        }
    }
}

@Composable
fun AlertItemRow(
    title: String,
    subtitle: String,
    iconColor: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(Icons.Default.Warning, contentDescription = "Alert", tint = iconColor, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF172033))
                Text(subtitle, fontSize = 11.sp, color = Color(0xFF64748B))
            }
        }
        Icon(Icons.Default.ChevronRight, contentDescription = "Open", tint = Color(0xFF64748B))
    }
}

@Composable
fun AdminShortcutCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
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
            Icon(icon, contentDescription = title, tint = color, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Text(title, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF172033))
        }
    }
}
