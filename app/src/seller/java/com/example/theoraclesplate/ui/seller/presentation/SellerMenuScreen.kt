package com.example.theoraclesplate.ui.seller.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.theoraclesplate.model.FoodItem
import com.example.theoraclesplate.ui.seller.viewmodel.SellerMenuEvent
import com.example.theoraclesplate.ui.seller.viewmodel.SellerMenuViewModel

@Composable
fun SellerMenuScreen(
    viewModel: SellerMenuViewModel,
    onNavigateToAddMenuItem: () -> Unit,
    onNavigateToEditMenuItem: (String) -> Unit
) {
    val state = viewModel.state.value
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }

    LaunchedEffect(Unit) {
        viewModel.onEvent(SellerMenuEvent.Refresh)
    }

    val categories = remember(state.menuItems) {
        listOf("All") + state.menuItems.mapNotNull { it.category.takeIf { c -> c.isNotBlank() } }.distinct()
    }

    val filteredItems = state.menuItems.filter { item ->
        (selectedCategory == "All" || item.category.equals(selectedCategory, ignoreCase = true)) &&
                item.name.contains(searchQuery, ignoreCase = true)
    }

    Scaffold(
        floatingActionButton = {
            if (state.restaurantId.isNotBlank()) {
                FloatingActionButton(
                    onClick = onNavigateToAddMenuItem,
                    containerColor = Color(0xFFF97316),
                    contentColor = Color.White
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add Item")
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFF8FAFC))
                .padding(padding)
                .padding(16.dp)
        ) {
            Text(
                text = if (state.restaurantName.isNotBlank()) "${state.restaurantName} Menu" else "My Menu Catalog",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF172033)
            )

            if (!state.error.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(text = state.error, color = Color(0xFFEF4444), fontSize = 12.sp)
            }

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search dishes in menu...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedBorderColor = Color(0xFFF97316)
                )
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFF14213D),
                            selectedLabelColor = Color.White,
                            containerColor = Color.White
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (state.isLoading && state.menuItems.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Color(0xFFF97316))
                }
            } else if (state.restaurantId.isBlank()) {
                Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                    Text("Create a restaurant on the Home tab before adding menu items.", color = Color(0xFF64748B))
                }
            } else if (filteredItems.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                    Text("No dishes found in menu.", color = Color(0xFF64748B))
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(filteredItems, key = { it.id }) { dish ->
                        FoodMenuItemRow(
                            dish = dish,
                            onToggleAvailability = { available ->
                                viewModel.onEvent(SellerMenuEvent.ToggleAvailability(dish.id, available))
                            },
                            onEdit = { onNavigateToEditMenuItem(dish.id) },
                            onDelete = { viewModel.onEvent(SellerMenuEvent.DeleteMenuItem(dish.id)) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FoodMenuItemRow(
    dish: FoodItem,
    onToggleAvailability: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        modifier = Modifier.size(12.dp),
                        shape = RoundedCornerShape(2.dp),
                        color = if (dish.isVeg) Color(0xFF22C55E) else Color(0xFFEF4444)
                    ) {}
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = dish.name,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = Color(0xFF172033)
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = dish.description.ifBlank { dish.category },
                    fontSize = 12.sp,
                    color = Color(0xFF64748B),
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "₹${String.format("%.2f", dish.price)}",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                    color = Color(0xFFF97316)
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(
                    checked = dish.isAvailable,
                    onCheckedChange = onToggleAvailability,
                    colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF22C55E))
                )
                IconButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit Dish", tint = Color(0xFF14213D))
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete Dish", tint = Color(0xFFEF4444))
                }
            }
        }
    }
}
