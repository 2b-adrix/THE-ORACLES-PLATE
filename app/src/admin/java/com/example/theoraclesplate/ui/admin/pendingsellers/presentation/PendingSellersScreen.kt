package com.example.theoraclesplate.ui.admin.pendingsellers.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.theoraclesplate.model.RestaurantDto
import com.example.theoraclesplate.model.User
import com.example.theoraclesplate.ui.admin.pendingsellers.viewmodel.PendingSellersEvent
import com.example.theoraclesplate.ui.admin.pendingsellers.viewmodel.PendingSellersState
import com.example.theoraclesplate.ui.admin.pendingsellers.viewmodel.PendingSellersViewModel
import com.example.theoraclesplate.ui.common.PremiumBackground
import com.example.theoraclesplate.ui.theme.THEORACLESPLATETheme

@Composable
fun PendingSellersScreen(
    viewModel: PendingSellersViewModel = hiltViewModel()
) {
    val state by viewModel.state

    LaunchedEffect(Unit) {
        viewModel.onEvent(PendingSellersEvent.Refresh)
    }

    PendingSellersScreenContent(
        state = state,
        onEvent = viewModel::onEvent
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PendingSellersScreenContent(
    state: PendingSellersState,
    onEvent: (PendingSellersEvent) -> Unit
) {
    PremiumBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = { Text("Seller & Restaurant Approvals", color = Color.White, fontWeight = FontWeight.Bold) },
                    actions = {
                        IconButton(onClick = { onEvent(PendingSellersEvent.Refresh) }) {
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
                } else if (state.pendingSellers.isEmpty() && state.pendingRestaurants.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(text = "No pending seller or restaurant approvals.", color = Color.White)
                    }
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        if (state.pendingRestaurants.isNotEmpty()) {
                            item {
                                Text(
                                    "Pending Restaurants",
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            }
                            items(state.pendingRestaurants, key = { it.id }) { restaurant ->
                                PendingRestaurantItem(
                                    restaurant = restaurant,
                                    onApprove = { onEvent(PendingSellersEvent.ApproveRestaurant(restaurant.id)) },
                                    onDecline = { onEvent(PendingSellersEvent.DeclineRestaurant(restaurant.id)) }
                                )
                            }
                        }
                        if (state.pendingSellers.isNotEmpty()) {
                            item {
                                Text(
                                    "Pending Seller Accounts",
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            }
                            items(state.pendingSellers, key = { it.uid }) { user ->
                                PendingSellerItem(
                                    user = user,
                                    onApprove = { onEvent(PendingSellersEvent.ApproveSeller(user.uid)) },
                                    onDecline = { onEvent(PendingSellersEvent.DeclineSeller(user.uid)) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PendingRestaurantItem(restaurant: RestaurantDto, onApprove: () -> Unit, onDecline: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.1f))
    ) {
        Row(
            modifier = Modifier.padding(16.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = restaurant.name, color = Color.White, fontWeight = FontWeight.Bold)
                Text(text = "${restaurant.cityName} • ${restaurant.address}", color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall)
            }
            Row {
                IconButton(onClick = onApprove) {
                    Icon(Icons.Default.Check, contentDescription = "Approve", tint = Color.Green.copy(alpha = 0.85f))
                }
                IconButton(onClick = onDecline) {
                    Icon(Icons.Default.Close, contentDescription = "Decline", tint = Color.Red.copy(alpha = 0.85f))
                }
            }
        }
    }
}

@Composable
private fun PendingSellerItem(user: User, onApprove: () -> Unit, onDecline: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.1f))
    ) {
        Row(
            modifier = Modifier.padding(16.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = user.name.ifEmpty { "Unknown" }, color = Color.White, fontWeight = FontWeight.Bold)
                Text(text = user.email, color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall)
            }
            Row {
                IconButton(onClick = onApprove) {
                    Icon(Icons.Default.Check, contentDescription = "Approve", tint = Color.Green.copy(alpha = 0.85f))
                }
                IconButton(onClick = onDecline) {
                    Icon(Icons.Default.Close, contentDescription = "Decline", tint = Color.Red.copy(alpha = 0.85f))
                }
            }
        }
    }
}

@Preview
@Composable
fun PendingSellersScreenPreview() {
    THEORACLESPLATETheme {
        PendingSellersScreenContent(
            state = PendingSellersState(
                pendingRestaurants = listOf(RestaurantDto(id = "r1", name = "Mewar Kitchen", cityName = "Udaipur", address = "Fatehsagar Road")),
                pendingSellers = listOf(User(uid = "1", name = "Vikram", email = "vikram@kitchen.com")),
                isLoading = false
            ),
            onEvent = {}
        )
    }
}
