package com.example.theoraclesplate

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.theoraclesplate.data.local.TokenManager
import com.example.theoraclesplate.delivery.ui.auth.presentation.DeliveryLoginScreen
import com.example.theoraclesplate.delivery.ui.auth.presentation.DeliverySignupScreen
import com.example.theoraclesplate.ui.delivery.presentation.DeliveryMainScreen
import com.example.theoraclesplate.ui.delivery.presentation.DeliveryOrderDetailsScreen
import com.example.theoraclesplate.ui.delivery.viewmodel.DeliveryDashboardViewModel
import com.example.theoraclesplate.ui.splash.presentation.SplashScreen

@Composable
fun DeliveryNavGraph() {
    val navController = rememberNavController()
    val context = LocalContext.current
    val tokenManager = remember { TokenManager(context) }

    NavHost(navController = navController, startDestination = "delivery_dashboard") {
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
                onLogout = {
                    navController.navigate("delivery_login") {
                        popUpTo("delivery_dashboard") { inclusive = true }
                    }
                }
            )
        }

        // Dedicated Order Details Screen
        composable(
            route = "order_details/{orderId}",
            arguments = listOf(navArgument("orderId") { type = NavType.StringType })
        ) { backStackEntry ->
            val orderId = backStackEntry.arguments?.getString("orderId") ?: "ORD-78291"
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
