package com.example.theoraclesplate.ui.history.presentation

import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.example.theoraclesplate.R
import com.example.theoraclesplate.model.Order
import com.example.theoraclesplate.model.OrderItem
import com.example.theoraclesplate.ui.common.PremiumBackground
import com.example.theoraclesplate.ui.components.AppButton
import com.example.theoraclesplate.ui.components.AppCard
import com.example.theoraclesplate.ui.components.CardStyle
import com.example.theoraclesplate.ui.history.viewmodel.HistoryEvent
import com.example.theoraclesplate.ui.history.viewmodel.HistoryState
import com.example.theoraclesplate.ui.history.viewmodel.HistoryViewModel
import com.example.theoraclesplate.ui.theme.THEORACLESPLATETheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(
    navController: NavController,
    viewModel: HistoryViewModel = hiltViewModel()
) {
    val historyState by viewModel.state.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.onEvent(HistoryEvent.Refresh)
    }

    LaunchedEffect(key1 = true) {
        viewModel.eventFlow.collectLatest {
            when (it) {
                is HistoryViewModel.UiEvent.NavigateToCart -> {
                    navController.navigate("cart_screen")
                }
                is HistoryViewModel.UiEvent.ShowSnackbar -> {
                    Toast.makeText(context, it.message, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    HistoryScreenContent(
        state = historyState,
        onBack = { navController.popBackStack() },
        onTrackOrder = { orderId -> navController.navigate("tracking/$orderId") },
        onEvent = viewModel::onEvent
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreenContent(
    state: HistoryState,
    onBack: () -> Unit,
    onTrackOrder: (String) -> Unit,
    onEvent: (HistoryEvent) -> Unit
) {
    var showCancelDialog by remember { mutableStateOf<String?>(null) }
    var reviewTargetOrder by remember { mutableStateOf<Order?>(null) }

    if (reviewTargetOrder != null) {
        OrderReviewDialog(
            order = reviewTargetOrder!!,
            isSubmitting = state.isSubmittingReview,
            onDismiss = { reviewTargetOrder = null },
            onSubmit = { rating, comment ->
                onEvent(HistoryEvent.SubmitReview(reviewTargetOrder!!.orderId, rating, comment))
                reviewTargetOrder = null
            }
        )
    }

    if (showCancelDialog != null) {
        AlertDialog(
            onDismissRequest = { showCancelDialog = null },
            title = { Text("Cancel Order") },
            text = { Text("Are you sure you want to cancel this order?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onEvent(HistoryEvent.CancelOrder(showCancelDialog!!))
                        showCancelDialog = null
                    }
                ) {
                    Text("Yes, Cancel", color = Color.Red)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCancelDialog = null }) {
                    Text("No", color = Color.White)
                }
            },
            containerColor = Color(0xFF1A1A2E),
            titleContentColor = Color.White,
            textContentColor = Color.White.copy(alpha = 0.7f)
        )
    }

    if (state.reorderConflictOrder != null && state.reorderConflictMessage != null) {
        AlertDialog(
            onDismissRequest = { onEvent(HistoryEvent.DismissConflict) },
            title = { Text("Replace Cart Items?") },
            text = { Text(state.reorderConflictMessage) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onEvent(HistoryEvent.Reorder(state.reorderConflictOrder, replaceCart = true))
                    }
                ) {
                    Text("Clear & Add", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { onEvent(HistoryEvent.DismissConflict) }) {
                    Text("Cancel", color = Color.White)
                }
            },
            containerColor = Color(0xFF1A1A2E),
            titleContentColor = Color.White,
            textContentColor = Color.White.copy(alpha = 0.85f)
        )
    }

    PremiumBackground {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Order History", color = Color.White, fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
                )
            },
            containerColor = Color.Transparent
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                if (state.isLoading && state.orders.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                } else if (state.error != null) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(text = state.error, color = Color(0xFFFF6B6B))
                    }
                } else if (state.orders.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            Icon(
                                imageVector = Icons.Default.History,
                                contentDescription = "No History",
                                tint = Color.White.copy(alpha = 0.3f),
                                modifier = Modifier.size(120.dp)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text("No order history", color = Color.White.copy(alpha = 0.5f), style = MaterialTheme.typography.headlineSmall)
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        itemsIndexed(state.orders) { index, order ->
                            val alpha = remember { Animatable(0f) }
                            LaunchedEffect(key1 = order.orderId) {
                                delay((index.coerceAtMost(8)) * 40L)
                                alpha.animateTo(1f, tween(250))
                            }
                            HistoryItemRow(
                                order = order,
                                isReviewed = order.orderId in state.reviewedOrderIds,
                                modifier = Modifier.alpha(alpha.value),
                                onTrackOrder = { onTrackOrder(order.orderId) },
                                onReorder = { onEvent(HistoryEvent.Reorder(order)) },
                                onCancel = { showCancelDialog = order.orderId },
                                onRateOrder = { reviewTargetOrder = order }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HistoryItemRow(
    order: Order,
    isReviewed: Boolean = false,
    modifier: Modifier = Modifier,
    onTrackOrder: () -> Unit,
    onReorder: () -> Unit,
    onCancel: () -> Unit,
    onRateOrder: () -> Unit = {}
) {
    var expanded by remember { mutableStateOf(false) }
    val normalizedStatus = order.status.uppercase(Locale.ROOT)
    val canCancel = normalizedStatus in setOf("PLACED", "AWAITING_SELLER", "PENDING")
    val isTerminal = normalizedStatus in setOf("DELIVERED", "CANCELLED", "REJECTED")
    val canReview = normalizedStatus == "DELIVERED" && !isReviewed

    val formattedDate = remember(order.placedAt, order.timestamp) {
        if (!order.placedAt.isNullOrBlank()) {
            order.placedAt.replace("T", " ").take(16)
        } else if (order.timestamp > 0L) {
            SimpleDateFormat("MMM dd, yyyy • hh:mm a", Locale.getDefault()).format(Date(order.timestamp))
        } else {
            "Recent order"
        }
    }

    val statusColor = when (normalizedStatus) {
        "DELIVERED" -> Color(0xFF00C851)
        "CANCELLED", "REJECTED" -> Color(0xFFFF4444)
        "OUT_FOR_DELIVERY", "PICKED_UP", "READY_FOR_PICKUP" -> MaterialTheme.colorScheme.primary
        else -> Color(0xFF33B5E5)
    }

    AppCard(
        style = CardStyle.Glass,
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .clickable { expanded = !expanded }
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AsyncImage(
                    model = order.items.firstOrNull()?.imageUrl?.takeIf { it.isNotBlank() } ?: R.drawable.logo,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(70.dp)
                        .clip(RoundedCornerShape(12.dp))
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 16.dp)
                ) {
                    Text(
                        text = order.restaurantName.ifBlank { order.items.firstOrNull()?.name ?: "Order" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "${order.orderNumber.ifBlank { order.orderId.take(8) }} • ₹${String.format("%.2f", order.totalAmount)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "$formattedDate • ${order.paymentMethod} (${order.paymentStatus.ifBlank { "PENDING" }})",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.65f)
                    )
                }

                Surface(
                    color = statusColor.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = normalizedStatus.replace("_", " "),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (expanded) {
                Column(modifier = Modifier.padding(top = 14.dp)) {
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    Spacer(Modifier.height(10.dp))
                    order.items.forEach {
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${it.name} x ${it.quantity}", color = Color.White.copy(alpha = 0.75f), style = MaterialTheme.typography.bodySmall)
                            Text("₹${String.format("%.2f", it.price * it.quantity)}", color = Color.White.copy(alpha = 0.75f), style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (!isTerminal) {
                            OutlinedButton(onClick = onTrackOrder) {
                                Text("Track", color = MaterialTheme.colorScheme.primary)
                            }
                        }
                        if (canCancel) {
                            TextButton(onClick = onCancel) {
                                Text("Cancel", color = Color(0xFFFF6B6B))
                            }
                        }
                        if (canReview) {
                            OutlinedButton(onClick = onRateOrder) {
                                Text("Rate Order", color = Color(0xFFFBBF24))
                            }
                        } else if (isReviewed) {
                            Text(
                                text = "Reviewed ★",
                                color = Color(0xFF22C55E),
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.align(Alignment.CenterVertically)
                            )
                        }
                        if (normalizedStatus != "CANCELLED" && normalizedStatus != "REJECTED") {
                            AppButton(
                                text = "Reorder",
                                onClick = onReorder,
                                modifier = Modifier.height(36.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OrderReviewDialog(
    order: Order,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (rating: Float, comment: String) -> Unit
) {
    var selectedStars by remember { mutableIntStateOf(5) }
    var comment by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Rate ${order.restaurantName.ifBlank { "Order" }}",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("How was your meal and delivery?", color = Color.White.copy(alpha = 0.8f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    (1..5).forEach { star ->
                        IconButton(onClick = { selectedStars = star }) {
                            Icon(
                                imageVector = if (star <= selectedStars) Icons.Default.Star else Icons.Default.StarBorder,
                                contentDescription = "$star star",
                                tint = Color(0xFFFBBF24),
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it },
                    label = { Text("Write a review (optional)") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = !isSubmitting,
                onClick = { onSubmit(selectedStars.toFloat(), comment) }
            ) {
                Text("Submit Review", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = Color.White)
            }
        },
        containerColor = Color(0xFF1A1A2E),
        titleContentColor = Color.White,
        textContentColor = Color.White
    )
}

@Preview
@Composable
fun HistoryScreenPreview() {
    THEORACLESPLATETheme {
        HistoryScreenContent(
            state = HistoryState(
                orders = listOf(
                    Order(
                        orderId = "1",
                        orderNumber = "ORD-1001",
                        restaurantName = "Oracle Kitchen",
                        totalAmount = 450.0,
                        status = "DELIVERED",
                        timestamp = System.currentTimeMillis(),
                        items = listOf(OrderItem(id = "1", name = "Golden Pasta", price = 225.0, quantity = 2))
                    ),
                    Order(
                        orderId = "2",
                        orderNumber = "ORD-1002",
                        restaurantName = "Mewar Spice",
                        totalAmount = 150.0,
                        status = "AWAITING_SELLER",
                        timestamp = System.currentTimeMillis() - 3600_000,
                        items = listOf(OrderItem(id = "2", name = "Masala Chai", price = 75.0, quantity = 2))
                    )
                ),
                isLoading = false
            ),
            onBack = {},
            onTrackOrder = {},
            onEvent = {}
        )
    }
}
