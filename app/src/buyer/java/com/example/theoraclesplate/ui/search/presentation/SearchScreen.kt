package com.example.theoraclesplate.ui.search.presentation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.example.theoraclesplate.model.FoodItem
import com.example.theoraclesplate.ui.cart.viewmodel.CartEvent
import com.example.theoraclesplate.ui.cart.viewmodel.CartViewModel
import com.example.theoraclesplate.ui.common.PremiumBackground
import com.example.theoraclesplate.ui.home.presentation.PopularFoodItem
import com.example.theoraclesplate.ui.search.viewmodel.SearchState
import com.example.theoraclesplate.ui.search.viewmodel.SearchViewModel
import com.example.theoraclesplate.ui.theme.THEORACLESPLATETheme
import kotlinx.coroutines.delay

@Composable
fun SearchScreen(
    rootNavController: NavController,
    viewModel: SearchViewModel = hiltViewModel(),
    cartViewModel: CartViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val cartState by cartViewModel.cartState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.refresh()
    }

    LaunchedEffect(cartState.toastMessage) {
        val msg = cartState.toastMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        cartViewModel.onEvent(CartEvent.ConsumeToast)
    }

    cartState.conflictPrompt?.let { prompt ->
        AlertDialog(
            onDismissRequest = { cartViewModel.onEvent(CartEvent.DismissConflict) },
            title = { Text("Replace Cart Items?") },
            text = { Text(prompt.message) },
            confirmButton = {
                TextButton(onClick = { cartViewModel.onEvent(CartEvent.ConfirmReplaceCart) }) {
                    Text("Clear & Add", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { cartViewModel.onEvent(CartEvent.DismissConflict) }) {
                    Text("Cancel", color = Color.White)
                }
            },
            containerColor = Color(0xFF1A1A2E),
            titleContentColor = Color.White,
            textContentColor = Color.White.copy(alpha = 0.85f)
        )
    }

    SearchScreenContent(
        state = state,
        snackbarHostState = snackbarHostState,
        onSearchQueryChange = { viewModel.onSearchQueryChange(it) },
        onFoodClick = { food ->
            val sellerOrRestaurant = food.restaurantId.ifBlank { food.sellerId.ifBlank { "default" } }
            rootNavController.navigate("details/${food.id}/$sellerOrRestaurant")
        },
        onAddToCart = { food -> cartViewModel.addToCart(food) }
    )
}

@Composable
fun SearchScreenContent(
    state: SearchState,
    snackbarHostState: SnackbarHostState,
    onSearchQueryChange: (String) -> Unit,
    onFoodClick: (FoodItem) -> Unit,
    onAddToCart: (FoodItem) -> Unit
) {
    PremiumBackground {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = Color.Transparent,
            topBar = {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = "Search",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )

                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = onSearchQueryChange,
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Search dishes, restaurants, categories...", color = Color.White.copy(alpha = 0.5f)) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.3f),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedContainerColor = Color.White.copy(alpha = 0.05f),
                            unfocusedContainerColor = Color.White.copy(alpha = 0.05f),
                            cursorColor = MaterialTheme.colorScheme.primary
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search)
                    )
                }
            }
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 16.dp)
            ) {
                Text(
                    text = "Results",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(vertical = 12.dp)
                )

                if (!state.error.isNullOrBlank()) {
                    Text(
                        text = state.error,
                        color = Color(0xFFFF6B6B),
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }

                if (state.isLoading) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                } else if (state.searchResults.isEmpty()) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(
                            text = if (state.searchQuery.isEmpty()) "No dishes found in selected city" else "No results found",
                            color = Color.White.copy(alpha = 0.5f),
                            fontSize = 18.sp
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        itemsIndexed(state.searchResults) { index, food ->
                            val alpha = remember { Animatable(0f) }
                            LaunchedEffect(key1 = food.id) {
                                delay((index.coerceAtMost(8)) * 40L)
                                alpha.animateTo(1f, animationSpec = tween(250))
                            }
                            PopularFoodItem(
                                food = food,
                                modifier = Modifier.alpha(alpha.value),
                                onCardClick = { onFoodClick(food) },
                                onAddClick = { onAddToCart(food) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview
@Composable
fun SearchScreenPreview() {
    THEORACLESPLATETheme {
        SearchScreenContent(
            state = SearchState(
                searchQuery = "Burger",
                searchResults = listOf(
                    FoodItem(id = "1", name = "Cheese Burger", price = 149.0),
                    FoodItem(id = "2", name = "Veggie Burger", price = 129.0)
                ),
                isLoading = false
            ),
            snackbarHostState = remember { SnackbarHostState() },
            onSearchQueryChange = {},
            onFoodClick = {},
            onAddToCart = {}
        )
    }
}
