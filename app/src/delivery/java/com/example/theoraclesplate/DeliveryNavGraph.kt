package com.example.theoraclesplate

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.theoraclesplate.delivery.ui.auth.presentation.DeliveryLoginScreen
import com.example.theoraclesplate.delivery.ui.auth.presentation.DeliverySignupScreen
import com.example.theoraclesplate.ui.auth.viewmodel.SessionViewModel
import com.example.theoraclesplate.ui.delivery.presentation.DeliveryMainScreen
import com.example.theoraclesplate.ui.delivery.presentation.DeliveryOrderDetailsScreen
import com.example.theoraclesplate.ui.delivery.viewmodel.DeliveryDashboardViewModel
import com.example.theoraclesplate.ui.splash.presentation.SplashScreen
import com.example.theoraclesplate.ui.support.SupportTicketsScreen
import kotlinx.coroutines.flow.collectLatest

@Composable
fun DeliveryNavGraph() {
    val navController = rememberNavController()
    val sessionViewModel: SessionViewModel = hiltViewModel()
    val tokenManager = sessionViewModel.tokenManager

    LaunchedEffect(Unit) {
        tokenManager.sessionExpiredFlow.collectLatest {
            navController.navigate("delivery_login") {
                popUpTo(0) { inclusive = true }
            }
        }
    }

    NavHost(navController = navController, startDestination = "splash") {
        composable("splash") { SplashScreen(navController) }
        composable("delivery_login") { DeliveryLoginScreen(navController) }
        composable("delivery_signup") { DeliverySignupScreen(navController) }

        // Main Delivery Partner Hub (Housing 5 Tabs: Home, Orders, Map, Payments, Profile)
        composable("delivery_dashboard") {
            val dashboardViewModel: DeliveryDashboardViewModel = hiltViewModel()
            DeliveryMainScreen(
                tokenManager = tokenManager,
                viewModel = dashboardViewModel,
                onNavigateToOrderDetails = { orderId ->
                    navController.navigate("order_details/$orderId")
                },
                onNavigateToSupport = {
                    navController.navigate("delivery_support")
                },
                onLogout = {
                    navController.navigate("delivery_login") {
                        popUpTo("delivery_dashboard") { inclusive = true }
                    }
                }
            )
        }

        composable("delivery_support") {
            SupportTicketsScreen(
                onBack = { navController.popBackStack() },
                accentColor = androidx.compose.ui.graphics.Color(0xFF22C55E)
            )
        }

        // Dedicated Order Details Screen
        composable(
            route = "order_details/{orderId}",
            arguments = listOf(navArgument("orderId") { type = NavType.StringType })
        ) { backStackEntry ->
            val orderId = backStackEntry.arguments?.getString("orderId") ?: ""
            val dashboardViewModel: DeliveryDashboardViewModel = hiltViewModel()
            DeliveryOrderDetailsScreen(
                orderId = orderId,
                viewModel = dashboardViewModel,
                onBack = { navController.popBackStack() },
                onOpenMapNavigation = {
                    navController.navigate("delivery_dashboard")
                }
            )
        }
    }
}
