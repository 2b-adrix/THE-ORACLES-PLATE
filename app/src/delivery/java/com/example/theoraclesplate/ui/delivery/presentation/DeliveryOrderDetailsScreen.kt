package com.example.theoraclesplate.ui.delivery.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.theoraclesplate.ui.delivery.viewmodel.DeliveryDashboardViewModel
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeliveryOrderDetailsScreen(
    orderId: String,
    viewModel: DeliveryDashboardViewModel,
    onBack: () -> Unit,
    onOpenMapNavigation: (String) -> Unit
) {
    val state by viewModel.state.collectAsState()
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    LaunchedEffect(orderId) {
        viewModel.loadDashboardData()
    }

    val assignment = state.offers.find { it.orderId == orderId }
        ?: state.activeAssignments.find { it.orderId == orderId }
        ?: state.completedAssignments.find { it.orderId == orderId }

    var showCompleteDialog by remember { mutableStateOf(false) }

    if (showCompleteDialog && assignment != null) {
        val isCodOrder = assignment.paymentMethod.equals("COD", ignoreCase = true)
        var deliveryOtp by remember { mutableStateOf("") }
        var collectedAmount by remember {
            mutableStateOf(if (isCodOrder) String.format(Locale.US, "%.2f", assignment.orderTotal) else "")
        }
        val parsedAmount = if (isCodOrder) collectedAmount.toDoubleOrNull() else null
        val isConfirmEnabled = deliveryOtp.length == 6 && (!isCodOrder || (parsedAmount != null && parsedAmount >= assignment.orderTotal))

        AlertDialog(
            onDismissRequest = {
                keyboardController?.hide()
                focusManager.clearFocus()
                showCompleteDialog = false
            },
            title = { Text(if (isCodOrder) "Verify Delivery OTP & COD" else "Verify Delivery OTP") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Ask ${assignment.buyerName} for the 6-digit delivery OTP shown in their app:")
                    OutlinedTextField(
                        value = deliveryOtp,
                        onValueChange = { input ->
                            deliveryOtp = input.filter { it.isDigit() }.take(6)
                        },
                        label = { Text("6-Digit Delivery OTP") },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = if (isCodOrder) ImeAction.Next else ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                if (isConfirmEnabled) {
                                    keyboardController?.hide()
                                    focusManager.clearFocus()
                                    viewModel.completeDelivery(assignment.orderId, deliveryOtp, parsedAmount)
                                    showCompleteDialog = false
                                }
                            }
                        ),
                        singleLine = true
                    )
                    if (isCodOrder) {
                        Text("Enter COD cash collected from ${assignment.buyerName}:")
                        OutlinedTextField(
                            value = collectedAmount,
                            onValueChange = { collectedAmount = it },
                            label = { Text("Amount Collected (₹)") },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    if (isConfirmEnabled) {
                                        keyboardController?.hide()
                                        focusManager.clearFocus()
                                        viewModel.completeDelivery(assignment.orderId, deliveryOtp, parsedAmount)
                                        showCompleteDialog = false
                                    }
                                }
                            ),
                            singleLine = true
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = isConfirmEnabled,
                    onClick = {
                        keyboardController?.hide()
                        focusManager.clearFocus()
                        viewModel.completeDelivery(assignment.orderId, deliveryOtp, parsedAmount)
                        showCompleteDialog = false
                    }
                ) {
                    Text("Confirm Delivered", fontWeight = FontWeight.Bold, color = Color(0xFF22C55E))
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    keyboardController?.hide()
                    focusManager.clearFocus()
                    showCompleteDialog = false
                }) { Text("Cancel") }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Assignment Details", color = Color.White) },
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
                .background(Color(0xFF14213D))
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            if (!state.errorMessage.isNullOrBlank()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF7F1D1D)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(state.errorMessage!!, color = Color.White, modifier = Modifier.padding(12.dp), fontSize = 12.sp)
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            if (assignment == null) {
                Box(
                    modifier = Modifier.fillMaxSize().weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    if (state.isLoading) {
                        CircularProgressIndicator(color = Color(0xFF22C55E))
                    } else {
                        Text("Assignment details not found.", color = Color.White.copy(alpha = 0.7f))
                    }
                }
                return@Column
            }

            val orderStatus = assignment.orderStatus.uppercase(Locale.ROOT)
            val assignmentStatus = assignment.status.uppercase(Locale.ROOT)

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1F2D4D))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = assignment.orderNumber ?: "ORDER #${assignment.orderId.take(8).uppercase()}",
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontSize = 18.sp
                        )
                        Surface(shape = RoundedCornerShape(8.dp), color = Color(0xFF22C55E).copy(alpha = 0.2f)) {
                            Text(
                                text = orderStatus.replace("_", " "),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                color = Color(0xFF22C55E),
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1F2D4D))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("PICKUP RESTAURANT", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.5f))
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(assignment.restaurantName, fontSize = 15.sp, color = Color.White, fontWeight = FontWeight.Bold)
                    if (assignment.restaurantAddress.isNotBlank()) {
                        Text(assignment.restaurantAddress, fontSize = 13.sp, color = Color.White.copy(alpha = 0.8f))
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { onOpenMapNavigation(assignment.orderId) },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Navigation, contentDescription = "Map", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("OPEN IN MAP")
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1F2D4D))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("DELIVERY DROP", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.5f))
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(assignment.buyerName, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text(assignment.deliveryAddress, fontSize = 13.sp, color = Color.White.copy(alpha = 0.85f))
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1F2D4D))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("PAYMENT & PAYOUT", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.5f))
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            text = if (assignment.paymentMethod.equals("COD", ignoreCase = true)) "COD Cash to Collect" else "Order Total (Prepaid)",
                            fontSize = 14.sp,
                            color = Color.White
                        )
                        Text(
                            text = "₹${String.format("%.2f", assignment.orderTotal)}",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF22C55E)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Your Delivery Payout: ₹${String.format("%.2f", assignment.estimatedPayout)}",
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.75f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            if (assignmentStatus == "OFFERED") {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { viewModel.rejectOffer(assignment.id) },
                        modifier = Modifier.weight(1f).height(52.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("REJECT", color = Color(0xFFEF4444), fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = { viewModel.acceptOffer(assignment.id) },
                        modifier = Modifier.weight(1.5f).height(52.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF22C55E)),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("ACCEPT OFFER", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            } else if (orderStatus in setOf("READY_FOR_PICKUP", "PREPARING", "ACCEPTED") || assignmentStatus in setOf("ACCEPTED", "ARRIVED_AT_STORE")) {
                Button(
                    onClick = { viewModel.confirmPickup(assignment.orderId) },
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3B82F6)),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("CONFIRM PICKUP FROM RESTAURANT", color = Color.White, fontWeight = FontWeight.Bold)
                }
            } else if (orderStatus in setOf("PICKED_UP", "OUT_FOR_DELIVERY") || assignmentStatus in setOf("PICKED_UP", "OUT_FOR_DELIVERY")) {
                Button(
                    onClick = { showCompleteDialog = true },
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF22C55E)),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("VERIFY OTP & MARK DELIVERED", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
