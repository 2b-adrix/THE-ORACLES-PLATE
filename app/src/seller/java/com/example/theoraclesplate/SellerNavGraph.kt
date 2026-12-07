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
import com.example.theoraclesplate.seller.ui.auth.presentation.SellerLoginScreen
import com.example.theoraclesplate.seller.ui.auth.presentation.SellerSignupScreen
import com.example.theoraclesplate.ui.seller.menu.presentation.AddMenuItemScreen
import com.example.theoraclesplate.ui.seller.menu.presentation.EditMenuItemScreen
import com.example.theoraclesplate.ui.seller.presentation.*
import com.example.theoraclesplate.ui.seller.viewmodel.SellerDashboardViewModel
import com.example.theoraclesplate.ui.splash.presentation.SplashScreen

@Composable
fun SellerNavGraph() {
    val navController = rememberNavController()
    val context = LocalContext.current
    val tokenManager = remember { TokenManager(context) }

    NavHost(navController = navController, startDestination = "seller_dashboard") {
        composable("splash") { SplashScreen(navController) }
        composable("seller_login") { SellerLoginScreen(navController) }
        composable("seller_signup") { SellerSignupScreen(navController) }

        // Main Seller Hub (Housing 5 Tabs: Home, Orders, Menu, Earnings, More)
        composable("seller_dashboard") {
            SellerMainScreen(
                tokenManager = tokenManager,
                onNavigateToAddMenuItem = { navController.navigate("add_menu_item") },
                onNavigateToEditMenuItem = { dishId -> navController.navigate("edit_menu_item/$dishId") },
                onNavigateToOrderDetails = { orderId -> navController.navigate("seller_order_details/$orderId") },
                onNavigateToProfile = { navController.navigate("seller_profile") },
                onNavigateToAnalytics = { navController.navigate("seller_analytics") },
                onLogout = {
                    navController.navigate("seller_login") {
                        popUpTo("seller_dashboard") { inclusive = true }
                    }
                }
            )
        }

        composable("add_menu_item") { AddMenuItemScreen(navController) }

        composable(
            route = "edit_menu_item/{menuItemId}",
            arguments = listOf(navArgument("menuItemId") { type = NavType.StringType })
        ) {
            val menuItemId = it.arguments?.getString("menuItemId") ?: ""
            EditMenuItemScreen(navController = navController, menuItemId = menuItemId)
        }

        composable(
            route = "seller_order_details/{orderId}",
            arguments = listOf(navArgument("orderId") { type = NavType.StringType })
        ) { backStackEntry ->
            val orderId = backStackEntry.arguments?.getString("orderId") ?: "ORD-901"
            val dashboardViewModel: SellerDashboardViewModel = hiltViewModel()
            SellerOrderDetailsScreen(
                orderId = orderId,
                viewModel = dashboardViewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable("seller_profile") { SellerProfileScreen(navController) }
        composable("seller_analytics") {
            val dashboardViewModel: SellerDashboardViewModel = hiltViewModel()
            SellerAnalyticsScreen(viewModel = dashboardViewModel, onBack = { navController.popBackStack() })
        }
    }
}
