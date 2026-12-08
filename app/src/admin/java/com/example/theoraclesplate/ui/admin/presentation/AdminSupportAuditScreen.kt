package com.example.theoraclesplate.ui.admin.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.theoraclesplate.model.AuditLogDto
import com.example.theoraclesplate.model.SupportTicketDto
import com.example.theoraclesplate.ui.admin.viewmodel.AdminDashboardViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminSupportAuditScreen(
    viewModel: AdminDashboardViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    var selectedTab by remember { mutableIntStateOf(0) }
    var statusFilter by remember { mutableStateOf("ALL") }

    LaunchedEffect(Unit) {
        viewModel.loadDashboardData()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Support & Audit Logs", color = Color.White, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                actions = {
                    IconButton(onClick = {
                        viewModel.loadDashboardData()
                        viewModel.refreshAuditLogs()
                    }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF14213D))
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFF8FAFC))
                .padding(padding)
        ) {
            PrimaryTabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Support Queue (${state.openSupportTicketsCount})") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Audit Logs (${state.auditLogs.size})") }
                )
            }

            if (!state.actionMessage.isNullOrBlank()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFDCFCE7)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(state.actionMessage!!, color = Color(0xFF166534), fontSize = 12.sp)
                        TextButton(onClick = { viewModel.clearActionMessage() }) { Text("OK", fontSize = 11.sp) }
                    }
                }
            }

            if (selectedTab == 0) {
                val statuses = listOf("ALL", "OPEN", "IN_PROGRESS", "RESOLVED", "CLOSED")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(statuses) { s ->
                        FilterChip(
                            selected = statusFilter == s,
                            onClick = { statusFilter = s },
                            label = { Text(s.replace("_", " "), fontSize = 11.sp) }
                        )
                    }
                }

                val filteredTickets = if (statusFilter == "ALL") state.supportTickets
                else state.supportTickets.filter { it.status.equals(statusFilter, ignoreCase = true) }

                if (filteredTickets.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.SupportAgent, contentDescription = null, tint = Color(0xFF94A3B8), modifier = Modifier.size(56.dp))
                            Spacer(Modifier.height(8.dp))
                            Text("No support tickets in this filter.", color = Color(0xFF64748B))
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filteredTickets, key = { it.id }) { ticket ->
                            AdminSupportTicketCard(
                                ticket = ticket,
                                onUpdateStatus = { newStatus ->
                                    viewModel.updateSupportTicketStatus(ticket.id, newStatus)
                                }
                            )
                        }
                    }
                }
            } else {
                if (state.auditLogs.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.History, contentDescription = null, tint = Color(0xFF94A3B8), modifier = Modifier.size(56.dp))
                            Spacer(Modifier.height(8.dp))
                            Text("No audit events recorded yet.", color = Color(0xFF64748B))
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(state.auditLogs, key = { it.id }) { log ->
                            AuditLogCard(log)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminSupportTicketCard(
    ticket: SupportTicketDto,
    onUpdateStatus: (String) -> Unit
) {
    val statusColor = when (ticket.status.uppercase()) {
        "RESOLVED", "CLOSED" -> Color(0xFF16A34A)
        "IN_PROGRESS" -> Color(0xFF2563EB)
        else -> Color(0xFFF97316)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${ticket.userName.ifBlank { "User" }} • ${ticket.category.replace("_", " ")}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF64748B)
                )
                Surface(shape = RoundedCornerShape(6.dp), color = statusColor.copy(alpha = 0.14f)) {
                    Text(
                        text = ticket.status.replace("_", " "),
                        color = statusColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(ticket.subject, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color(0xFF0F172A))
            Spacer(Modifier.height(4.dp))
            Text(ticket.description, fontSize = 13.sp, color = Color(0xFF475569))
            if (!ticket.orderId.isNullOrBlank()) {
                Spacer(Modifier.height(4.dp))
                Text("Order ID: ${ticket.orderId}", fontSize = 11.sp, color = Color(0xFF64748B))
            }

            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!ticket.status.equals("IN_PROGRESS", ignoreCase = true)) {
                    OutlinedButton(onClick = { onUpdateStatus("IN_PROGRESS") }) {
                        Text("In Progress", fontSize = 11.sp)
                    }
                }
                if (!ticket.status.equals("RESOLVED", ignoreCase = true)) {
                    Button(
                        onClick = { onUpdateStatus("RESOLVED") },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A))
                    ) {
                        Text("Resolve", fontSize = 11.sp)
                    }
                }
                if (!ticket.status.equals("CLOSED", ignoreCase = true)) {
                    TextButton(onClick = { onUpdateStatus("CLOSED") }) {
                        Text("Close", fontSize = 11.sp, color = Color(0xFF64748B))
                    }
                }
            }
        }
    }
}

@Composable
private fun AuditLogCard(log: AuditLogDto) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(log.action, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF14213D))
                Text(log.actorRole ?: "SYSTEM", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF97316))
            }
            Spacer(Modifier.height(4.dp))
            val targetLabel = listOfNotNull(log.targetType, log.targetId?.take(12)).joinToString(" • ")
            if (targetLabel.isNotBlank()) {
                Text(targetLabel, fontSize = 11.sp, color = Color(0xFF475569))
            }
            if (!log.detailsJson.isNullOrBlank()) {
                Text(log.detailsJson, fontSize = 11.sp, color = Color(0xFF64748B))
            }
            if (!log.createdAt.isNullOrBlank()) {
                Text(log.createdAt.replace("T", " ").take(19), fontSize = 10.sp, color = Color(0xFF94A3B8))
            }
        }
    }
}
