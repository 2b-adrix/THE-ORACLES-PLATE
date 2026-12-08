package com.example.theoraclesplate.ui.seller.presentation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.theoraclesplate.data.local.TokenManager
import com.example.theoraclesplate.ui.seller.viewmodel.SellerDashboardViewModel
import com.example.theoraclesplate.ui.seller.viewmodel.SellerMenuViewModel

sealed class SellerBottomTab(
    val route: String,
    val title: String,
    val icon: ImageVector
) {
    object Home : SellerBottomTab("home_tab", "Home", Icons.Default.Home)
    object Orders : SellerBottomTab("orders_tab", "Orders", Icons.Default.ListAlt)
    object Menu : SellerBottomTab("menu_tab", "Menu", Icons.Default.RestaurantMenu)
    object Earnings : SellerBottomTab("earnings_tab", "Earnings", Icons.Default.Payments)
    object More : SellerBottomTab("more_tab", "More", Icons.Default.MoreHoriz)
}

@Composable
fun SellerMainScreen(
    tokenManager: TokenManager,
    onNavigateToAddMenuItem: () -> Unit,
    onNavigateToEditMenuItem: (String) -> Unit,
    onNavigateToOrderDetails: (String) -> Unit,
    onNavigateToProfile: () -> Unit,
    onNavigateToAnalytics: () -> Unit,
    onNavigateToSupport: () -> Unit,
    onLogout: () -> Unit,
    dashboardViewModel: SellerDashboardViewModel = hiltViewModel(),
    menuViewModel: SellerMenuViewModel = hiltViewModel()
) {
    var selectedTab by remember { mutableStateOf<SellerBottomTab>(SellerBottomTab.Home) }

    val tabs = listOf(
        SellerBottomTab.Home,
        SellerBottomTab.Orders,
        SellerBottomTab.Menu,
        SellerBottomTab.Earnings,
        SellerBottomTab.More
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
                SellerBottomTab.Home -> SellerDashboardScreen(
                    viewModel = dashboardViewModel,
                    onNavigateToOrders = { selectedTab = SellerBottomTab.Orders },
                    onNavigateToMenu = { selectedTab = SellerBottomTab.Menu },
                    onNavigateToOrderDetails = onNavigateToOrderDetails
                )
                SellerBottomTab.Orders -> SellerOrdersScreen(
                    viewModel = dashboardViewModel,
                    onNavigateToOrderDetails = onNavigateToOrderDetails
                )
                SellerBottomTab.Menu -> SellerMenuScreen(
                    viewModel = menuViewModel,
                    onNavigateToAddMenuItem = onNavigateToAddMenuItem,
                    onNavigateToEditMenuItem = onNavigateToEditMenuItem
                )
                SellerBottomTab.Earnings -> SellerEarningsScreen(
                    viewModel = dashboardViewModel
                )
                SellerBottomTab.More -> {
                    val dashboardState by dashboardViewModel.state.collectAsState()
                    SellerMoreScreen(
                        tokenManager = tokenManager,
                        dashboardState = dashboardState,
                        onNavigateToProfile = onNavigateToProfile,
                        onNavigateToAnalytics = onNavigateToAnalytics,
                        onNavigateToRestaurants = { selectedTab = SellerBottomTab.Home },
                        onNavigateToEarnings = { selectedTab = SellerBottomTab.Earnings },
                        onNavigateToSupport = onNavigateToSupport,
                        onLogout = onLogout
                    )
                }
            }
        }
    }
}
