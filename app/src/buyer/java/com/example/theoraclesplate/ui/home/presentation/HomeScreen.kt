package com.example.theoraclesplate.ui.home.presentation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.example.theoraclesplate.R
import com.example.theoraclesplate.model.CityDto
import com.example.theoraclesplate.model.FoodItem
import com.example.theoraclesplate.model.RestaurantDto
import com.example.theoraclesplate.ui.cart.viewmodel.CartEvent
import com.example.theoraclesplate.ui.cart.viewmodel.CartViewModel
import com.example.theoraclesplate.ui.common.PremiumBackground
import com.example.theoraclesplate.ui.components.AppCard
import com.example.theoraclesplate.ui.components.CardStyle
import com.example.theoraclesplate.ui.components.ShimmerBanner
import com.example.theoraclesplate.ui.components.ShimmerFoodItem
import com.example.theoraclesplate.ui.home.viewmodel.HomeState
import com.example.theoraclesplate.ui.home.viewmodel.HomeViewModel
import com.example.theoraclesplate.ui.notifications.NotificationBellButton
import com.example.theoraclesplate.ui.theme.THEORACLESPLATETheme
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    rootNavController: NavController,
    onViewMenuClick: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
    cartViewModel: CartViewModel = hiltViewModel()
) {
    val state = viewModel.state.value
    val cartState by cartViewModel.cartState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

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

    HomeScreenContent(
        state = state,
        snackbarHostState = snackbarHostState,
        onCitySelected = { viewModel.selectCity(it) },
        onRestaurantSelected = { viewModel.selectRestaurant(it) },
        onViewMenuClick = onViewMenuClick,
        onAddToCart = { food -> cartViewModel.addToCart(food) },
        onFoodClick = { food ->
            val sellerOrRestaurant = food.restaurantId.ifBlank { food.sellerId.ifBlank { "default" } }
            rootNavController.navigate("details/${food.id}/$sellerOrRestaurant")
        },
        onProfileClick = { rootNavController.navigate("profile") },
        notificationBell = { NotificationBellButton(tint = Color.White) }
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreenContent(
    state: HomeState,
    snackbarHostState: SnackbarHostState,
    onCitySelected: (CityDto) -> Unit,
    onRestaurantSelected: (RestaurantDto?) -> Unit,
    onViewMenuClick: () -> Unit,
    onAddToCart: (FoodItem) -> Unit,
    onFoodClick: (FoodItem) -> Unit,
    onProfileClick: () -> Unit,
    notificationBell: @Composable () -> Unit = {}
) {
    val isPreview = LocalInspectionMode.current
    val pagerState = rememberPagerState(pageCount = { if (isPreview && state.banners.isEmpty()) 1 else state.banners.size })
    var selectedCategory by remember { mutableStateOf("All") }
    var showCityMenu by remember { mutableStateOf(false) }

    val categories = remember(state.popularFood) {
        val dynamic = state.popularFood.mapNotNull { it.category.takeIf { c -> c.isNotBlank() } }.distinct()
        listOf("All") + dynamic
    }

    val filteredFood = remember(state.popularFood, selectedCategory) {
        if (selectedCategory == "All") state.popularFood
        else state.popularFood.filter { it.category.equals(selectedCategory, ignoreCase = true) }
    }

    if (!isPreview && state.banners.isNotEmpty()) {
        LaunchedEffect(pagerState) {
            while (true) {
                delay(3500)
                if (pagerState.pageCount > 0 && !pagerState.isScrollInProgress) {
                    val nextPage = (pagerState.currentPage + 1) % pagerState.pageCount
                    pagerState.animateScrollToPage(nextPage)
                }
            }
        }
    }

    PremiumBackground {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = Color.Transparent,
            topBar = {
                Column(
                    modifier = Modifier
                        .background(Color.Transparent)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { showCityMenu = true }
                                    .padding(vertical = 4.dp, horizontal = 4.dp)
                            ) {
                                Icon(
                                    Icons.Default.LocationOn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Column {
                                    Text(
                                        text = "Service City",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.6f)
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = state.selectedCity?.name ?: "Select City",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                        Icon(
                                            Icons.Default.ArrowDropDown,
                                            contentDescription = "Choose city",
                                            tint = Color.White
                                        )
                                    }
                                }
                            }

                            DropdownMenu(
                                expanded = showCityMenu,
                                onDismissRequest = { showCityMenu = false },
                                containerColor = Color(0xFF1A1A2E)
                            ) {
                                state.cities.forEach { city ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                "${city.name}, ${city.state}",
                                                color = if (city.id == state.selectedCity?.id) MaterialTheme.colorScheme.primary else Color.White
                                            )
                                        },
                                        onClick = {
                                            showCityMenu = false
                                            selectedCategory = "All"
                                            onCitySelected(city)
                                        }
                                    )
                                }
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            notificationBell()
                            Spacer(modifier = Modifier.width(6.dp))
                            IconButton(
                                onClick = onProfileClick,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.1f))
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.logo),
                                    contentDescription = "Profile",
                                    modifier = Modifier.size(28.dp),
                                    tint = Color.Unspecified
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .background(Color.White.copy(alpha = 0.1f))
                            .clickable { onViewMenuClick() }
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Search,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.6f)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                "Search dishes in ${state.selectedCity?.name ?: "your city"}...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.6f)
                            )
                        }
                    }
                }
            }
        ) { paddingValues ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                item {
                    if (state.isLoading && state.banners.isEmpty()) {
                        ShimmerBanner()
                    } else if (state.banners.isNotEmpty() || isPreview) {
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                                .clip(MaterialTheme.shapes.large)
                        ) { page ->
                            if (isPreview && state.banners.isEmpty()) {
                                Box(modifier = Modifier.fillMaxSize().background(Color.Gray), contentAlignment = Alignment.Center) {
                                    Text("Banner Placeholder", color = Color.White)
                                }
                            } else {
                                AsyncImage(
                                    model = state.banners.getOrNull(page),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }

                // Restaurants in Selected City
                if (state.restaurants.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Restaurants in ${state.selectedCity?.name ?: "City"}",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            if (state.selectedRestaurant != null) {
                                Text(
                                    text = "Show All",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.clickable { onRestaurantSelected(null) }
                                )
                            }
                        }

                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(state.restaurants) { restaurant ->
                                val isSelected = state.selectedRestaurant?.id == restaurant.id
                                RestaurantCard(
                                    restaurant = restaurant,
                                    isSelected = isSelected,
                                    onClick = {
                                        onRestaurantSelected(if (isSelected) null else restaurant)
                                    }
                                )
                            }
                        }
                    }
                }

                item {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(categories) { category ->
                            FilterChip(
                                selected = selectedCategory == category,
                                onClick = { selectedCategory = category },
                                label = { Text(category) },
                                shape = CircleShape,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = Color.Black,
                                    containerColor = Color.White.copy(alpha = 0.1f),
                                    labelColor = Color.White.copy(alpha = 0.7f)
                                ),
                                border = null
                            )
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = state.selectedRestaurant?.let { "${it.name} Menu" } ?: "Available Dishes",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )

                        Text(
                            text = "Search All",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clickable { onViewMenuClick() }
                        )
                    }
                }

                if (!state.error.isNullOrBlank()) {
                    item {
                        Text(
                            text = state.error,
                            color = Color(0xFFFF6B6B),
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }

                if (state.isLoading && filteredFood.isEmpty()) {
                    items(4) {
                        ShimmerFoodItem()
                    }
                } else if (filteredFood.isEmpty() && !isPreview) {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = "No open restaurant dishes available in ${state.selectedCity?.name ?: "this city"} yet.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = Color.White.copy(alpha = 0.6f)
                            )
                        }
                    }
                } else {
                    val foodItems = if (isPreview && filteredFood.isEmpty()) {
                        listOf(
                            FoodItem(id = "1", name = "Paneer Tikka Pizza", price = 249.0, restaurantName = "Oracle Kitchen"),
                            FoodItem(id = "2", name = "Masala Dosa", price = 140.0, restaurantName = "Mewar Spice")
                        )
                    } else {
                        filteredFood
                    }

                    itemsIndexed(foodItems) { index, food ->
                        val alpha = remember { Animatable(0f) }
                        LaunchedEffect(key1 = food.id) {
                            delay((index.coerceAtMost(8)) * 40L)
                            alpha.animateTo(1f, animationSpec = tween(250))
                        }
                        PopularFoodItem(
                            food = food,
                            modifier = Modifier.alpha(alpha.value),
                            onAddClick = { onAddToCart(food) },
                            onCardClick = { onFoodClick(food) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RestaurantCard(
    restaurant: RestaurantDto,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    AppCard(
        style = CardStyle.Glass,
        onClick = onClick,
        modifier = Modifier.width(210.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.Storefront,
                    contentDescription = null,
                    tint = if (isSelected) MaterialTheme.colorScheme.primary else Color.White,
                    modifier = Modifier.size(20.dp)
                )
                Surface(
                    color = if (restaurant.isOnline) Color(0xFF00C851).copy(alpha = 0.2f) else Color.Gray.copy(alpha = 0.25f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = if (restaurant.isOnline) "OPEN" else "OFFLINE",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (restaurant.isOnline) Color(0xFF00C851) else Color.White.copy(alpha = 0.6f),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = restaurant.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (isSelected) MaterialTheme.colorScheme.primary else Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${restaurant.openingTime} - ${restaurant.closingTime}",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.6f)
            )
        }
    }
}

@Composable
fun PopularFoodItem(food: FoodItem, modifier: Modifier = Modifier, onCardClick: () -> Unit, onAddClick: () -> Unit) {
    AppCard(
        style = CardStyle.Glass,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        onClick = onCardClick
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                AsyncImage(
                    model = food.imageUrl.ifEmpty { R.drawable.logo },
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(90.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
                Surface(
                    modifier = Modifier.align(Alignment.TopStart).padding(4.dp),
                    color = Color.Black.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Star, contentDescription = null, tint = Color.Yellow, modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(String.format("%.1f", food.rating), style = MaterialTheme.typography.labelSmall, color = Color.White)
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp)
            ) {
                Text(
                    text = food.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                if (food.restaurantName.isNotBlank()) {
                    Text(
                        text = food.restaurantName,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.7f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "${if (food.isVeg) "Veg" else "Non-Veg"} • ${food.category}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (food.isVeg) Color(0xFF4CAF50) else Color(0xFFFF7043)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "₹${String.format("%.2f", food.price)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            IconButton(
                onClick = onAddClick,
                enabled = food.isAvailable,
                modifier = Modifier
                    .size(40.dp)
                    .background(
                        if (food.isAvailable) MaterialTheme.colorScheme.primary else Color.Gray,
                        CircleShape
                    )
            ) {
                Icon(
                    Icons.Default.Add,
                    contentDescription = "Add to cart",
                    tint = Color.Black,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Preview
@Composable
fun HomeScreenPreview() {
    THEORACLESPLATETheme {
        HomeScreenContent(
            state = HomeState(),
            snackbarHostState = remember { SnackbarHostState() },
            onCitySelected = {},
            onRestaurantSelected = {},
            onViewMenuClick = {},
            onAddToCart = {},
            onFoodClick = {},
            onProfileClick = {}
        )
    }
}
