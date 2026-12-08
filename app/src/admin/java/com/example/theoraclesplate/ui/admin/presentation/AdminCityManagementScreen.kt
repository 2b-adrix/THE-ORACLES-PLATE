package com.example.theoraclesplate.ui.admin.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.theoraclesplate.ui.admin.viewmodel.AdminDashboardViewModel
import com.example.theoraclesplate.ui.admin.viewmodel.CityMetric

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminCityManagementScreen(
    viewModel: AdminDashboardViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    var showCreateDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.loadDashboardData()
    }

    if (showCreateDialog) {
        CreateCityDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { name, stateName, country, lat, lng, active ->
                viewModel.createCity(name, stateName, country, lat, lng, active)
                showCreateDialog = false
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Multi-City Service Areas", color = Color.White, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.loadDashboardData() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF14213D))
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = Color(0xFFF97316),
                contentColor = Color.White,
                icon = { Icon(Icons.Default.Add, contentDescription = "Add City") },
                text = { Text("Add City", fontWeight = FontWeight.Bold) }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFF8FAFC))
                .padding(padding)
                .padding(16.dp)
        ) {
            if (!state.actionMessage.isNullOrBlank()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFDCFCE7)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(state.actionMessage!!, color = Color(0xFF166534), fontSize = 12.sp)
                        TextButton(onClick = { viewModel.clearActionMessage() }) { Text("OK", fontSize = 11.sp) }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            if (!state.errorMessage.isNullOrBlank()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFEE2E2)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(state.errorMessage!!, color = Color(0xFFB91C1C), fontSize = 12.sp, modifier = Modifier.weight(1f))
                        TextButton(onClick = { viewModel.clearActionMessage() }) { Text("Dismiss", fontSize = 11.sp) }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            Text(
                text = "SERVICE AREAS (${state.cities.count { it.isActive }} ACTIVE / ${state.cities.size} TOTAL)",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF64748B)
            )
            Spacer(modifier = Modifier.height(12.dp))

            if (state.cities.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No service cities configured yet.", color = Color(0xFF64748B))
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(state.cities, key = { it.cityId }) { city ->
                        CityCardItem(
                            city = city,
                            onToggleActive = { active ->
                                viewModel.toggleCityStatus(city.cityId, active)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CityCardItem(
    city: CityMetric,
    onToggleActive: (Boolean) -> Unit
) {
    val badgeColor = if (city.isActive) Color(0xFF22C55E) else Color(0xFF64748B)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.LocationCity, contentDescription = "City", tint = Color(0xFFF97316), modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(city.cityName, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = Color(0xFF172033))
                        if (city.stateName.isNotBlank()) {
                            Text(
                                text = "${city.stateName} • ${String.format(java.util.Locale.US, "%.3f", city.centerLat)}, ${String.format(java.util.Locale.US, "%.3f", city.centerLng)}",
                                fontSize = 11.sp,
                                color = Color(0xFF64748B)
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(shape = RoundedCornerShape(6.dp), color = badgeColor.copy(alpha = 0.15f)) {
                        Text(
                            text = if (city.isActive) "ACTIVE" else "INACTIVE",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            color = badgeColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        )
                    }
                    Switch(
                        checked = city.isActive,
                        onCheckedChange = onToggleActive
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Restaurants: ${city.activeRestaurantsCount}", fontSize = 12.sp, color = Color(0xFF64748B))
                Text("Approved Riders: ${city.activePartnersCount}", fontSize = 12.sp, color = Color(0xFF64748B))
                Text("Orders: ${city.totalOrdersCount}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF97316))
            }
        }
    }
}

@Composable
private fun CreateCityDialog(
    onDismiss: () -> Unit,
    onCreate: (name: String, state: String, country: String, lat: Double, lng: Double, isActive: Boolean) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var stateName by remember { mutableStateOf("Rajasthan") }
    var country by remember { mutableStateOf("India") }
    var latText by remember { mutableStateOf("24.5854") }
    var lngText by remember { mutableStateOf("73.7125") }
    var isActive by remember { mutableStateOf(true) }

    val parsedLat = latText.toDoubleOrNull()
    val parsedLng = lngText.toDoubleOrNull()
    val isValid = name.isNotBlank() && stateName.isNotBlank() && parsedLat != null && parsedLng != null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Service City", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("City Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = stateName,
                    onValueChange = { stateName = it },
                    label = { Text("State") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = country,
                    onValueChange = { country = it },
                    label = { Text("Country") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = latText,
                        onValueChange = { latText = it },
                        label = { Text("Center Lat") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = lngText,
                        onValueChange = { lngText = it },
                        label = { Text("Center Lng") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isActive, onCheckedChange = { isActive = it })
                    Text("Activate immediately", fontSize = 13.sp)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = isValid,
                onClick = { onCreate(name, stateName, country, parsedLat!!, parsedLng!!, isActive) },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF97316))
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
