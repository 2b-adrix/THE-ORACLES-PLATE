package com.example.theoraclesplate.ui.delivery.presentation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.theoraclesplate.data.local.TokenManager
import com.example.theoraclesplate.location.DeliveryLocationForegroundService
import com.example.theoraclesplate.ui.delivery.viewmodel.DeliveryDashboardViewModel

sealed class DeliveryBottomTab(
    val route: String,
    val title: String,
    val icon: ImageVector
) {
    object Home : DeliveryBottomTab("home_tab", "Home", Icons.Default.Home)
    object Orders : DeliveryBottomTab("orders_tab", "Orders", Icons.Default.ListAlt)
    object Map : DeliveryBottomTab("map_tab", "Map", Icons.Default.Map)
    object Payments : DeliveryBottomTab("payments_tab", "Payments", Icons.Default.AccountBalanceWallet)
    object Profile : DeliveryBottomTab("profile_tab", "Profile", Icons.Default.Person)
}

@Composable
fun DeliveryMainScreen(
    tokenManager: TokenManager,
    onNavigateToOrderDetails: (String) -> Unit,
    onNavigateToSupport: () -> Unit,
    onLogout: () -> Unit,
    requestedTabRoute: String? = null,
    onRequestedTabConsumed: () -> Unit = {},
    viewModel: DeliveryDashboardViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val dashboardState by viewModel.state.collectAsState()
    var selectedTab by remember { mutableStateOf<DeliveryBottomTab>(DeliveryBottomTab.Home) }

    val tabs = listOf(
        DeliveryBottomTab.Home,
        DeliveryBottomTab.Orders,
        DeliveryBottomTab.Map,
        DeliveryBottomTab.Payments,
        DeliveryBottomTab.Profile
    )

    LaunchedEffect(
        dashboardState.isOnline,
        dashboardState.activeAssignments.size,
        dashboardState.isGpsStreaming
    ) {
        val shouldRunForegroundLocation = tokenManager.isLoggedIn() &&
            viewModel.hasLocationPermission() &&
            (dashboardState.isOnline || dashboardState.activeAssignments.isNotEmpty())
        if (shouldRunForegroundLocation) {
            DeliveryLocationForegroundService.start(context)
        } else {
            DeliveryLocationForegroundService.stop(context)
        }
    }

    LaunchedEffect(requestedTabRoute) {
        if (!requestedTabRoute.isNullOrBlank()) {
            tabs.firstOrNull { it.route == requestedTabRoute }?.let { target ->
                selectedTab = target
            }
            onRequestedTabConsumed()
        }
    }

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
                            selectedIconColor = Color(0xFF22C55E),
                            selectedTextColor = Color(0xFF22C55E),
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
            color = Color(0xFF14213D)
        ) {
            when (selectedTab) {
                DeliveryBottomTab.Home -> DeliveryDashboardScreen(
                    viewModel = viewModel,
                    onNavigateToOrderDetails = onNavigateToOrderDetails
                )
                DeliveryBottomTab.Orders -> DeliveryOrdersScreen(
                    viewModel = viewModel,
                    onNavigateToOrderDetails = onNavigateToOrderDetails
                )
                DeliveryBottomTab.Map -> DeliveryMapScreen(
                    viewModel = viewModel
                )
                DeliveryBottomTab.Payments -> DeliveryEarningsScreen(
                    viewModel = viewModel
                )
                DeliveryBottomTab.Profile -> DeliveryProfileScreen(
                    viewModel = viewModel,
                    tokenManager = tokenManager,
                    onNavigateToSupport = onNavigateToSupport,
                    onLogout = onLogout
                )
            }
        }
    }
}
