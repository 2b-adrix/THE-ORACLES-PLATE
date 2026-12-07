package com.example.theoraclesplate

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.theoraclesplate.buyer.ui.auth.LoginScreen
import com.example.theoraclesplate.buyer.ui.auth.SignUpScreen
import com.example.theoraclesplate.buyer.ui.tracking.OrderTrackingScreen
import com.example.theoraclesplate.ui.cart.presentation.CartScreen
import com.example.theoraclesplate.ui.checkout.presentation.CheckoutScreen
import com.example.theoraclesplate.ui.details.presentation.DetailsScreen
import com.example.theoraclesplate.ui.history.presentation.HistoryScreen
import com.example.theoraclesplate.ui.main.presentation.MainScreen
import com.example.theoraclesplate.ui.profile.presentation.EditProfileScreen
import com.example.theoraclesplate.ui.profile.presentation.ProfileScreen
import com.example.theoraclesplate.ui.splash.presentation.SplashScreen

@Composable
fun BuyerNavGraph() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = "login_screen") {
        composable("splash") { SplashScreen(navController) }
        composable("login_screen") { LoginScreen(navController) }
        composable("signup") { SignUpScreen(navController) }
        composable("home") { MainScreen(navController) }
        composable("history") { HistoryScreen(navController) }
        composable("profile") { ProfileScreen(navController) }
        composable("edit_profile") { EditProfileScreen(navController) }
        composable("cart_screen") { CartScreen(navController) }
        composable("checkout_screen") { CheckoutScreen(navController) }

        composable(
            route = "tracking/{orderId}",
            arguments = listOf(navArgument("orderId") { type = NavType.StringType })
        ) { backStackEntry ->
            val orderId = backStackEntry.arguments?.getString("orderId") ?: "order-123"
            OrderTrackingScreen(orderId = orderId, onBack = { navController.popBackStack() })
        }

        composable(
            route = "details/{foodItemId}/{sellerId}",
            arguments = listOf(
                navArgument("foodItemId") { type = NavType.StringType },
                navArgument("sellerId") { type = NavType.StringType }
            )
        ) {
            DetailsScreen(onBack = { navController.popBackStack() })
        }
    }
}
