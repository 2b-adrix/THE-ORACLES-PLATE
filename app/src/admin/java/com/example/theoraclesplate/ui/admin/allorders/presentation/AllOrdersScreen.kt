package com.example.theoraclesplate.ui.admin.allorders.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.theoraclesplate.model.Order
import com.example.theoraclesplate.ui.admin.allorders.viewmodel.AllOrdersEvent
import com.example.theoraclesplate.ui.admin.allorders.viewmodel.AllOrdersState
import com.example.theoraclesplate.ui.admin.allorders.viewmodel.AllOrdersViewModel
import com.example.theoraclesplate.ui.common.PremiumBackground
import com.example.theoraclesplate.ui.theme.THEORACLESPLATETheme

@Composable
fun AllOrdersScreen(viewModel: AllOrdersViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.onEvent(AllOrdersEvent.Refresh)
    }

    AllOrdersScreenContent(
        state = state,
        onEvent = viewModel::onEvent
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AllOrdersScreenContent(
    state: AllOrdersState,
    onEvent: (AllOrdersEvent) -> Unit
) {
    var assignTarget by remember { mutableStateOf<Order?>(null) }

    if (assignTarget != null) {
        val approved = state.partners.filter { it.kycStatus.equals("APPROVED", ignoreCase = true) }
        AlertDialog(
            onDismissRequest = { assignTarget = null },
            title = { Text("Assign Partner to ${assignTarget!!.orderNumber.ifBlank { assignTarget!!.orderId.take(8) }}") },
            text = {
                if (approved.isEmpty()) {
                    Text("No approved delivery partners available.")
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 260.dp)) {
                        items(approved) { partner ->
                            TextButton(
                                onClick = {
                                    onEvent(AllOrdersEvent.AssignDriver(assignTarget!!.orderId, partner.userId))
                                    assignTarget = null
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("${partner.name} (${partner.cityName}) • ${if (partner.isOnline) "ONLINE" else "OFFLINE"}", fontSize = 13.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { assignTarget = null }) { Text("Close") }
            }
        )
    }

    PremiumBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = { Text("All Platform Orders", color = Color.White, fontWeight = FontWeight.Bold) },
                    actions = {
                        IconButton(onClick = { onEvent(AllOrdersEvent.Refresh) }) {
                            Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = Color.White)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
                )
            }
        ) { paddingValues ->
            Column(modifier = Modifier.padding(paddingValues).fillMaxSize().padding(16.dp)) {
                if (!state.error.isNullOrBlank()) {
                    Text(text = state.error, color = Color(0xFFFF6B6B))
                    Spacer(modifier = Modifier.height(8.dp))
                }
                if (state.isLoading) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                } else if (state.orders.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(text = "No orders found.", color = Color.White)
                    }
                } else {
                    LazyColumn {
                        items(state.orders, key = { it.orderId }) { order ->
                            AdminOrderItemCard(
                                order = order,
                                onAssignDriver = { assignTarget = order },
                                onCancel = { onEvent(AllOrdersEvent.DeleteOrder(order.orderId)) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview
@Composable
fun AllOrdersScreenPreview() {
    THEORACLESPLATETheme {
        AllOrdersScreenContent(
            state = AllOrdersState(
                orders = listOf(
                    Order(orderId = "1", orderNumber = "ORD-1001", totalAmount = 250.0, status = "DELIVERED"),
                    Order(orderId = "2", orderNumber = "ORD-1002", totalAmount = 175.0, status = "READY_FOR_PICKUP", dispatchAlert = true)
                ),
                isLoading = false
            ),
            onEvent = {}
        )
    }
}
