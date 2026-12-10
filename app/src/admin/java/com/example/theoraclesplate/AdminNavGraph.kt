package com.example.theoraclesplate

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.theoraclesplate.admin.ui.auth.presentation.AdminLoginScreen
import com.example.theoraclesplate.notifications.NotificationPermissionAndTokenSync
import com.example.theoraclesplate.ui.admin.allmenuitems.presentation.AllMenuItemsScreen
import com.example.theoraclesplate.ui.admin.allorders.presentation.AllOrdersScreen
import com.example.theoraclesplate.ui.admin.allusers.presentation.AllUsersScreen
import com.example.theoraclesplate.ui.admin.analytics.presentation.AnalyticsScreen
import com.example.theoraclesplate.ui.admin.deliverymanagement.presentation.DeliveryManagementScreen
import com.example.theoraclesplate.ui.admin.pendingsellers.presentation.PendingSellersScreen
import com.example.theoraclesplate.ui.admin.presentation.*
import com.example.theoraclesplate.ui.admin.viewmodel.AdminDashboardViewModel
import com.example.theoraclesplate.ui.auth.viewmodel.SessionViewModel
import com.example.theoraclesplate.ui.splash.presentation.SplashScreen
import kotlinx.coroutines.flow.collectLatest

@Composable
fun AdminNavGraph() {
    val navController = rememberNavController()
    val sessionViewModel: SessionViewModel = hiltViewModel()

    LaunchedEffect(Unit) {
        sessionViewModel.tokenManager.sessionExpiredFlow.collectLatest {
            navController.navigate("admin_login") {
                popUpTo(0) { inclusive = true }
            }
        }
    }

    NavHost(navController = navController, startDestination = "splash") {
        composable("splash") { SplashScreen(navController) }
        composable("admin_login") { AdminLoginScreen(navController) }

        // Central Admin Command Center (Housing 5 Tabs: Dashboard, Sellers, Buyers, Orders, Finance)
        composable("admin_dashboard") {
            NotificationPermissionAndTokenSync(sessionViewModel.pushNotificationManager)
            AdminMainScreen(
                onNavigateToSection = { section ->
                    when (section) {
                        "live_ops" -> navController.navigate("live_ops")
                        "city_management" -> navController.navigate("city_management")
                        "support_audit" -> navController.navigate("support_audit")
                        "delivery_management" -> navController.navigate("delivery_management")
                        "pending_sellers" -> navController.navigate("pending_sellers")
                        "all_users" -> navController.navigate("all_users")
                        "all_orders" -> navController.navigate("all_orders")
                        "finance" -> navController.navigate("finance")
                        else -> navController.navigate(section)
                    }
                }
            )
        }

        composable("live_ops") {
            val dashboardViewModel: AdminDashboardViewModel = hiltViewModel()
            AdminLiveOpsScreen(viewModel = dashboardViewModel, onBack = { navController.popBackStack() })
        }

        composable("city_management") {
            val dashboardViewModel: AdminDashboardViewModel = hiltViewModel()
            AdminCityManagementScreen(viewModel = dashboardViewModel, onBack = { navController.popBackStack() })
        }

        composable("support_audit") {
            val dashboardViewModel: AdminDashboardViewModel = hiltViewModel()
            AdminSupportAuditScreen(viewModel = dashboardViewModel, onBack = { navController.popBackStack() })
        }

        composable("finance") {
            val dashboardViewModel: AdminDashboardViewModel = hiltViewModel()
            AdminFinanceScreen(viewModel = dashboardViewModel, onBack = { navController.popBackStack() })
        }

        // Sub-management modules
        composable("pending_sellers") { PendingSellersScreen() }
        composable("all_users") { AllUsersScreen() }
        composable("all_menu_items") { AllMenuItemsScreen() }
        composable("all_orders") { AllOrdersScreen() }
        composable("analytics") { AnalyticsScreen() }
        composable("delivery_management") { DeliveryManagementScreen() }
    }
}
