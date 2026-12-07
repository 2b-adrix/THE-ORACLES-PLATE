package com.example.theoraclesplate.ui.admin.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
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

@Composable
fun AdminDashboardScreen(
    viewModel: AdminDashboardViewModel,
    onNavigateToSection: (String) -> Unit
) {
    val state by viewModel.state.collectAsState()
    var searchInput by remember { mutableStateOf(state.globalSearchQuery) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAFC))
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        // ─── Header: Central Command Center Greeting ───────────────────────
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
                    text = "Good Morning, ${state.adminName}",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF172033)
                )
            }

            IconButton(onClick = { /* Admin Notifications */ }) {
                BadgedBox(badge = { Badge { Text("${state.pendingSellers.size}") } }) {
                    Icon(Icons.Default.Notifications, contentDescription = "Alerts", tint = Color(0xFF14213D))
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // ─── Global Search Bar ───────────────────────────────────────────────
        OutlinedTextField(
            value = searchInput,
            onValueChange = {
                searchInput = it
                viewModel.onSearchQueryChanged(it)
            },
            placeholder = { Text("Global Search (e.g. ORD-10245, BY-1024, SEL-90182, DP-10245)...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                focusedBorderColor = Color(0xFFF97316)
            )
        )

        Spacer(modifier = Modifier.height(16.dp))

        // ─── Date & City Filters ─────────────────────────────────────────────
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Today", "Last 7 Days", "30 Days").forEach { filter ->
                FilterChip(
                    selected = state.selectedDateFilter == filter,
                    onClick = { viewModel.setDateFilter(filter) },
                    label = { Text(filter, fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFF14213D),
                        selectedLabelColor = Color.White
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // ─── Platform Overview Metrics ───────────────────────────────────────
        Text("PLATFORM OVERVIEW", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AdminMetricCard("Buyers", "${state.totalBuyersCount}", Icons.Default.People, Color(0xFF3B82F6), Modifier.weight(1f))
            AdminMetricCard("Sellers", "${state.totalSellersCount}", Icons.Default.Storefront, Color(0xFFF97316), Modifier.weight(1f))
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AdminMetricCard("Partners", "${state.totalDeliveryPartnersCount}", Icons.Default.DirectionsBike, Color(0xFF8B5CF6), Modifier.weight(1f))
            AdminMetricCard("Revenue", "₹2.5L", Icons.Default.Payments, Color(0xFF22C55E), Modifier.weight(1f))
        }

        Spacer(modifier = Modifier.height(24.dp))

        // ─── Operational Alerts & Pending Tasks ───────────────────────────────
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
                    title = "${state.pendingSellers.size} Pending Seller Verifications",
                    subtitle = "Restaurants waiting for approval before listing dishes",
                    iconColor = Color(0xFFF97316),
                    onClick = { onNavigateToSection("pending_sellers") }
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = Color(0xFFE2E8F0))
                AlertItemRow(
                    title = "Pending Seller Settlements: ₹${state.pendingSellerSettlements.toInt()}",
                    subtitle = "Weekly payout reconciliation required",
                    iconColor = Color(0xFF3B82F6),
                    onClick = { onNavigateToSection("finance") }
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // ─── Central Management Shortcuts ─────────────────────────────────────
        Text("MANAGEMENT MODULES", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AdminShortcutCard("Live Ops", Icons.Default.Sensors, Color(0xFF22C55E), { onNavigateToSection("live_ops") }, Modifier.weight(1f))
            AdminShortcutCard("Buyers", Icons.Default.People, Color(0xFF3B82F6), { onNavigateToSection("all_users") }, Modifier.weight(1f))
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AdminShortcutCard("Sellers", Icons.Default.Storefront, Color(0xFFF97316), { onNavigateToSection("pending_sellers") }, Modifier.weight(1f))
            AdminShortcutCard("Delivery", Icons.Default.DirectionsBike, Color(0xFF8B5CF6), { onNavigateToSection("delivery_management") }, Modifier.weight(1f))
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AdminShortcutCard("Orders", Icons.Default.ReceiptLong, Color(0xFF10B981), { onNavigateToSection("all_orders") }, Modifier.weight(1f))
            AdminShortcutCard("Finance", Icons.Default.AccountBalance, Color(0xFF0EA5E9), { onNavigateToSection("finance") }, Modifier.weight(1f))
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
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = title, tint = color, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Text(title, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF172033))
        }
    }
}
