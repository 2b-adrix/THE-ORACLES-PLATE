package com.example.theoraclesplate.ui.admin.presentation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.theoraclesplate.ui.admin.allorders.presentation.AllOrdersScreen
import com.example.theoraclesplate.ui.admin.allusers.presentation.AllUsersScreen
import com.example.theoraclesplate.ui.admin.pendingsellers.presentation.PendingSellersScreen
import com.example.theoraclesplate.ui.admin.viewmodel.AdminDashboardViewModel

sealed class AdminBottomTab(
    val route: String,
    val title: String,
    val icon: ImageVector
) {
    object Dashboard : AdminBottomTab("dashboard_tab", "Dashboard", Icons.Default.Dashboard)
    object Sellers : AdminBottomTab("sellers_tab", "Sellers", Icons.Default.Storefront)
    object Buyers : AdminBottomTab("buyers_tab", "Buyers", Icons.Default.People)
    object Orders : AdminBottomTab("orders_tab", "Orders", Icons.AutoMirrored.Filled.ReceiptLong)
    object Finance : AdminBottomTab("finance_tab", "Finance", Icons.Default.AccountBalance)
}

@Composable
fun AdminMainScreen(
    onNavigateToSection: (String) -> Unit,
    viewModel: AdminDashboardViewModel = hiltViewModel()
) {
    var selectedTab by remember { mutableStateOf<AdminBottomTab>(AdminBottomTab.Dashboard) }

    val tabs = listOf(
        AdminBottomTab.Dashboard,
        AdminBottomTab.Sellers,
        AdminBottomTab.Buyers,
        AdminBottomTab.Orders,
        AdminBottomTab.Finance
    )

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = Color(0xFF14213D)
            ) {
                tabs.forEach { tab ->
                    NavigationBarItem(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        icon = { Icon(tab.icon, contentDescription = tab.title) },
                        label = { Text(tab.title) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color(0xFFF97316),
                            selectedTextColor = Color(0xFFF97316),
                            unselectedIconColor = Color.White.copy(alpha = 0.5f),
                            unselectedTextColor = Color.White.copy(alpha = 0.5f),
                            indicatorColor = Color(0xFF1F2D4D)
                        )
                    )
                }
            }
        }
    ) { paddingValues ->
        Surface(
            modifier = Modifier.padding(paddingValues),
            color = Color(0xFFF8FAFC)
        ) {
            when (selectedTab) {
                AdminBottomTab.Dashboard -> AdminDashboardScreen(
                    viewModel = viewModel,
                    onNavigateToSection = { section ->
                        when (section) {
                            "pending_sellers" -> selectedTab = AdminBottomTab.Sellers
                            "all_users" -> selectedTab = AdminBottomTab.Buyers
                            "all_orders" -> selectedTab = AdminBottomTab.Orders
                            "finance" -> selectedTab = AdminBottomTab.Finance
                            else -> onNavigateToSection(section)
                        }
                    }
                )
                AdminBottomTab.Sellers -> PendingSellersScreen()
                AdminBottomTab.Buyers -> AllUsersScreen()
                AdminBottomTab.Orders -> AllOrdersScreen()
                AdminBottomTab.Finance -> AdminFinanceScreen(
                    viewModel = viewModel,
                    onBack = { selectedTab = AdminBottomTab.Dashboard }
                )
            }
        }
    }
}
