package com.example.theoraclesplate.ui.delivery.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.example.theoraclesplate.ui.delivery.viewmodel.DeliveryDashboardViewModel

data class EarningsTransaction(
    val id: String,
    val orderCode: String,
    val commission: Double,
    val date: String,
    val status: String
)

@Composable
fun DeliveryEarningsScreen(
    viewModel: DeliveryDashboardViewModel
) {
    val state by viewModel.state.collectAsState()

    val transactions = remember {
        listOf(
            EarningsTransaction("TXN-901", "ORD-78291", 45.0, "Today, 1:45 PM", "Completed"),
            EarningsTransaction("TXN-902", "ORD-78285", 60.0, "Today, 11:20 AM", "Completed"),
            EarningsTransaction("TXN-903", "ORD-78272", 50.0, "Yesterday", "Completed"),
            EarningsTransaction("TXN-904", "ORD-78260", 55.0, "Yesterday", "Completed")
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF14213D))
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        // Title Header
        Text(
            text = "Earnings & Payments",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        Text(
            text = "Track your delivery commissions and customer COD collections",
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.6f)
        )

        Spacer(modifier = Modifier.height(20.dp))

        // ─── Total Partner Earnings Hero Card ───────────────────────────────
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1F2D4D))
        ) {
            Column(
                modifier = Modifier.padding(20.dp)
            ) {
                Text(
                    text = "TOTAL DELIVERY EARNINGS",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = 0.6f)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "₹${state.totalEarnings.toInt()}",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF22C55E)
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    EarningsSubStat("Today", "₹${state.todayEarnings.toInt()}")
                    EarningsSubStat("Weekly", "₹4,850")
                    EarningsSubStat("Pending Payout", "₹${state.pendingPayout.toInt()}")
                }

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = { /* Request Withdrawal */ },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF22C55E)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.AccountBalanceWallet, contentDescription = "Withdraw", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("WITHDRAW EARNINGS", fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // ─── Customer Payment Collection Notice (COD vs Earnings) ─────────────
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF26263B))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.Payments,
                    contentDescription = "COD Collection",
                    tint = Color(0xFFF59E0B),
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column {
                    Text(
                        text = "Customer Cash Collected Today: ₹${state.cashCollectedToday.toInt()}",
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 14.sp
                    )
                    Text(
                        text = "Customer payments are submitted to company account during payout.",
                        fontSize = 11.sp,
                        color = Color.White.copy(alpha = 0.6f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // ─── Transaction / Commission History ────────────────────────────────
        Text(
            text = "RECENT DELIVERY COMMISSIONS",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = Color.White.copy(alpha = 0.6f)
        )

        Spacer(modifier = Modifier.height(12.dp))

        transactions.forEach { txn ->
            TransactionItemRow(txn)
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
fun EarningsSubStat(label: String, value: String) {
    Column {
        Text(label, fontSize = 10.sp, color = Color.White.copy(alpha = 0.5f))
        Text(value, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
    }
}

@Composable
fun TransactionItemRow(txn: EarningsTransaction) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1F2D4D))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Order #${txn.orderCode}",
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    fontSize = 14.sp
                )
                Text(
                    text = txn.date,
                    fontSize = 11.sp,
                    color = Color.White.copy(alpha = 0.5f)
                )
            }

            Text(
                text = "+ ₹${txn.commission.toInt()}",
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF22C55E),
                fontSize = 16.sp
            )
        }
    }
}
