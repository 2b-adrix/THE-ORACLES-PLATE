package com.example.theoraclesplate.ui.admin.presentation

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.theoraclesplate.model.Order
import com.example.theoraclesplate.ui.admin.viewmodel.AdminDashboardViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminFinanceScreen(
    viewModel: AdminDashboardViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var refundTargetOrder by remember { mutableStateOf<Order?>(null) }
    var settleDialogTarget by remember { mutableStateOf<Pair<String, Boolean>?>(null) } // id to isSellerSettlement

    LaunchedEffect(state.actionMessage, state.errorMessage) {
        val msg = state.actionMessage ?: state.errorMessage
        if (!msg.isNullOrBlank()) {
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            viewModel.clearActionMessage()
        }
    }

    refundTargetOrder?.let { target ->
        RefundDialog(
            order = target,
            onDismiss = { refundTargetOrder = null },
            onConfirm = { amount, reason ->
                viewModel.initiateRefund(target.orderId, amount, reason)
                refundTargetOrder = null
            }
        )
    }

    settleDialogTarget?.let { (id, isSeller) ->
        SettleReferenceDialog(
            title = if (isSeller) "Mark Settlement Settled" else "Mark Payout Paid",
            onDismiss = { settleDialogTarget = null },
            onConfirm = { ref ->
                if (isSeller) {
                    viewModel.markSellerSettlementSettled(id, ref)
                } else {
                    viewModel.markDeliveryPayoutPaid(id, ref)
                }
                settleDialogTarget = null
            }
        )
    }

    val refundableOrders = remember(state.allOrders) {
        state.allOrders.filter {
            it.paymentMethod.equals("RAZORPAY", ignoreCase = true) &&
                it.paymentStatus.uppercase() in setOf("PAID", "CAPTURED", "PARTIALLY_REFUNDED")
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Platform Finance Ledger", color = Color.White, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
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
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF14213D))
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("GROSS DELIVERED REVENUE", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.6f))
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("₹${String.format("%.2f", state.totalRevenue)}", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF22C55E))

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val summary = state.financeSummary
                        GatewayStatusBadge("Razorpay", summary?.razorpayConfigured == true)
                        GatewayStatusBadge("Route", summary?.routeEnabled == true)
                        GatewayStatusBadge("RazorpayX", summary?.razorpayXEnabled == true)
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                    Spacer(modifier = Modifier.height(16.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        FinanceSubRow("Commission", "₹${String.format("%.2f", state.platformCommission)}")
                        FinanceSubRow("Seller Pending", "₹${String.format("%.2f", state.pendingSellerSettlements)}")
                        FinanceSubRow("Driver Pending", "₹${String.format("%.2f", state.pendingDeliveryPayouts)}")
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            val tabs = listOf("Settlements", "Payouts", "Refunds", "Ledger")
            PrimaryTabRow(selectedTabIndex = selectedTab) {
                tabs.forEachIndexed { idx, title ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(title, fontSize = 12.sp, maxLines = 1) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            when (selectedTab) {
                0 -> {
                    Button(
                        onClick = { viewModel.generateSellerSettlements() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Generate Seller Settlements")
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    if (state.settlements.isEmpty()) {
                        EmptyFinanceCard("No seller settlements generated yet.")
                    } else {
                        state.settlements.forEach { s ->
                            val isSettled = s.status.equals("SETTLED", ignoreCase = true)
                            Card(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(s.restaurantName.ifBlank { s.restaurantId }, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Text(
                                            "Net ₹${String.format("%.2f", s.netAmount)} (Comm ₹${String.format("%.2f", s.commissionAmount)})",
                                            fontSize = 11.sp,
                                            color = Color(0xFF64748B)
                                        )
                                        if (!s.gatewayTransferId.isNullOrBlank()) {
                                            Text("Transfer Ref: ${s.gatewayTransferId}", fontSize = 11.sp, color = Color(0xFF0F766E))
                                        }
                                    }
                                    if (!isSettled) {
                                        OutlinedButton(onClick = { settleDialogTarget = s.id to true }) {
                                            Text("Mark Settled", fontSize = 11.sp)
                                        }
                                    } else {
                                        Text("SETTLED", color = Color(0xFF16A34A), fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    Button(
                        onClick = { viewModel.generateDeliveryPayouts() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Generate Delivery Payouts")
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    if (state.payouts.isEmpty()) {
                        EmptyFinanceCard("No delivery payouts generated yet.")
                    } else {
                        state.payouts.forEach { p ->
                            val isPaid = p.status.equals("PAID", ignoreCase = true)
                            Card(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(p.partnerName.ifBlank { p.deliveryUserId }, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Text(
                                            "Net ₹${String.format("%.2f", p.netPayout)} (Earned ₹${String.format("%.2f", p.grossEarnings)}, COD ₹${String.format("%.2f", p.codDeductions)})",
                                            fontSize = 11.sp,
                                            color = Color(0xFF64748B)
                                        )
                                    }
                                    if (!isPaid) {
                                        OutlinedButton(onClick = { settleDialogTarget = p.id to false }) {
                                            Text("Mark Paid", fontSize = 11.sp)
                                        }
                                    } else {
                                        Text("PAID", color = Color(0xFF16A34A), fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }
                2 -> {
                    if (refundableOrders.isEmpty()) {
                        EmptyFinanceCard("No paid online Razorpay orders available for refund.")
                    } else {
                        refundableOrders.forEach { order ->
                            Card(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${order.orderNumber.ifBlank { order.orderId.take(8) }} • ${order.restaurantName}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Text("₹${String.format("%.2f", order.totalAmount)} • ${order.paymentStatus}", fontSize = 11.sp, color = Color(0xFF64748B))
                                    }
                                    OutlinedButton(onClick = { refundTargetOrder = order }) {
                                        Text("Refund", fontSize = 11.sp, color = Color(0xFFDC2626))
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    if (state.ledgerEntries.isEmpty()) {
                        EmptyFinanceCard("No immutable ledger entries recorded yet.")
                    } else {
                        state.ledgerEntries.take(30).forEach { entry ->
                            Card(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(entry.entryType, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        Text(entry.description ?: entry.orderId.orEmpty(), fontSize = 11.sp, color = Color(0xFF64748B))
                                    }
                                    Text("₹${String.format("%.2f", entry.amount)}", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF14213D))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GatewayStatusBadge(label: String, active: Boolean) {
    Surface(
        color = (if (active) Color(0xFF22C55E) else Color(0xFF94A3B8)).copy(alpha = 0.2f),
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = "$label: ${if (active) "ON" else "OFF"}",
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = if (active) Color(0xFF4ADE80) else Color.White.copy(alpha = 0.7f),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun EmptyFinanceCard(message: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
            Text(message, color = Color(0xFF64748B), fontSize = 13.sp)
        }
    }
}

@Composable
private fun SettleReferenceDialog(
    title: String,
    onDismiss: () -> Unit,
    onConfirm: (String?) -> Unit
) {
    val keyboardController = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    var ref by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = {
            keyboardController?.hide()
            focusManager.clearFocus()
            onDismiss()
        },
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = ref,
                onValueChange = { ref = it },
                label = { Text("Bank / Gateway Transfer Ref (Optional)") },
                singleLine = true
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    keyboardController?.hide()
                    focusManager.clearFocus()
                    onConfirm(ref.ifBlank { null })
                }
            ) {
                Text("Confirm", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    keyboardController?.hide()
                    focusManager.clearFocus()
                    onDismiss()
                }
            ) { Text("Cancel") }
        }
    )
}

@Composable
private fun RefundDialog(
    order: Order,
    onDismiss: () -> Unit,
    onConfirm: (Double?, String) -> Unit
) {
    val keyboardController = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    var amountText by remember { mutableStateOf(String.format("%.2f", order.totalAmount)) }
    var reason by remember { mutableStateOf("Customer support refund") }
    AlertDialog(
        onDismissRequest = {
            keyboardController?.hide()
            focusManager.clearFocus()
            onDismiss()
        },
        title = { Text("Refund Order ${order.orderNumber.ifBlank { order.orderId.take(8) }}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Refund Amount (INR)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Reason") }
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    keyboardController?.hide()
                    focusManager.clearFocus()
                    val amt = amountText.toDoubleOrNull()
                    onConfirm(amt, reason)
                }
            ) {
                Text("Process Refund", color = Color(0xFFDC2626), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    keyboardController?.hide()
                    focusManager.clearFocus()
                    onDismiss()
                }
            ) { Text("Cancel") }
        }
    )
}

@Composable
fun FinanceSubRow(label: String, value: String) {
    Column {
        Text(label, fontSize = 10.sp, color = Color.White.copy(alpha = 0.5f))
        Text(value, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
    }
}
