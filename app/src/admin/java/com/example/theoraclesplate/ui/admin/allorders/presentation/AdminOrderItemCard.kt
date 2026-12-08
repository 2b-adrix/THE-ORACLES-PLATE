package com.example.theoraclesplate.ui.admin.allorders.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.theoraclesplate.model.Order

@Composable
fun AdminOrderItemCard(
    order: Order,
    onAssignDriver: () -> Unit = {},
    onCancel: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "${order.orderNumber.ifBlank { order.orderId.take(8) }} • ${order.status}",
                fontWeight = FontWeight.Bold
            )
            if (order.dispatchAlert) {
                Text(
                    text = "DISPATCH ALERT: No auto-assigned partner yet",
                    color = Color(0xFFDC2626),
                    fontWeight = FontWeight.Bold
                )
            }
            Text(text = "Restaurant: ${order.restaurantName.ifBlank { "N/A" }}")
            Text(text = "Customer: ${order.userName.ifBlank { "N/A" }}")
            Text(text = "Rider: ${order.deliveryPersonName ?: "Unassigned"}")
            Text(text = "Total: ₹${String.format("%.2f", order.totalAmount)} (${order.paymentMethod})")
            Spacer(modifier = Modifier.height(6.dp))
            order.items.forEach {
                Text(text = "- ${it.quantity} x ${it.name}")
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (order.status in setOf("READY_FOR_PICKUP", "PICKED_UP", "OUT_FOR_DELIVERY")) {
                    Button(onClick = onAssignDriver) {
                        Text("Assign Driver")
                    }
                }
                if (order.status !in setOf("DELIVERED", "CANCELLED", "REJECTED")) {
                    OutlinedButton(
                        onClick = onCancel,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFDC2626))
                    ) {
                        Text(text = "Cancel Order")
                    }
                }
            }
        }
    }
}
