package com.example.theoraclesplate.ui.admin.deliverymanagement.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.theoraclesplate.model.DeliveryProfileDto
import com.example.theoraclesplate.ui.admin.deliverymanagement.viewmodel.DeliveryManagementState
import com.example.theoraclesplate.ui.admin.deliverymanagement.viewmodel.DeliveryManagementViewModel
import com.example.theoraclesplate.ui.common.PremiumBackground
import com.example.theoraclesplate.ui.theme.THEORACLESPLATETheme

@Composable
fun DeliveryManagementScreen(
    viewModel: DeliveryManagementViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.loadPartners()
    }

    DeliveryManagementScreenContent(
        state = state,
        onRefresh = { viewModel.loadPartners() },
        onApprove = { viewModel.approvePartner(it) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeliveryManagementScreenContent(
    state: DeliveryManagementState,
    onRefresh: () -> Unit,
    onApprove: (String) -> Unit
) {
    PremiumBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = { Text("Delivery Partner KYC", color = Color.White, fontWeight = FontWeight.Bold) },
                    actions = {
                        IconButton(onClick = onRefresh) {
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
                } else if (state.partners.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(text = "No delivery partners found.", color = Color.White)
                    }
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(state.partners, key = { it.userId }) { partner ->
                            DeliveryPartnerItem(partner = partner, onApprove = { onApprove(partner.userId) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DeliveryPartnerItem(partner: DeliveryProfileDto, onApprove: () -> Unit) {
    val isApproved = partner.kycStatus.equals("APPROVED", ignoreCase = true)
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.1f))
    ) {
        Row(
            modifier = Modifier.padding(16.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = partner.name.ifEmpty { "Partner" }, color = Color.White, fontWeight = FontWeight.Bold)
                Text(
                    text = "${partner.email} • ${partner.cityName.ifBlank { "No City" }}",
                    color = Color.White.copy(alpha = 0.7f),
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "KYC: ${partner.kycStatus} • ${if (partner.isOnline) "ONLINE" else "OFFLINE"}",
                    color = if (isApproved) Color(0xFF22C55E) else Color(0xFFF59E0B),
                    style = MaterialTheme.typography.labelSmall
                )
            }
            if (!isApproved) {
                Button(onClick = onApprove) {
                    Text("Approve KYC")
                }
            } else {
                Surface(color = Color(0xFF22C55E).copy(alpha = 0.2f), shape = MaterialTheme.shapes.extraSmall) {
                    Text(
                        text = "APPROVED",
                        color = Color(0xFF22C55E),
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Preview
@Composable
fun DeliveryManagementScreenPreview() {
    THEORACLESPLATETheme {
        DeliveryManagementScreenContent(
            state = DeliveryManagementState(
                partners = listOf(
                    DeliveryProfileDto(userId = "1", name = "Ravi Rider", email = "ravi@delivery.com", kycStatus = "PENDING", cityName = "Udaipur"),
                    DeliveryProfileDto(userId = "2", name = "Amit Rider", email = "amit@delivery.com", kycStatus = "APPROVED", isOnline = true, cityName = "Gangrar")
                ),
                isLoading = false
            ),
            onRefresh = {},
            onApprove = {}
        )
    }
}
