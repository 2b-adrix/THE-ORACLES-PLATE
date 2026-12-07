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

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Multi-City Service Management", color = Color.White, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF14213D))
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { /* Add New City */ },
                containerColor = Color(0xFFF97316),
                contentColor = Color.White
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add City")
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
            Text("ACTIVE SERVICE CITIES", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(state.cities) { city ->
                    CityCardItem(city)
                }
            }
        }
    }
}

@Composable
fun CityCardItem(city: CityMetric) {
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LocationCity, contentDescription = "City", tint = Color(0xFFF97316), modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(city.cityName, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color(0xFF172033))
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color(0xFF22C55E).copy(alpha = 0.15f)
                ) {
                    Text("ACTIVE SERVICE", modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), color = Color(0xFF22C55E), fontWeight = FontWeight.Bold, fontSize = 10.sp)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Restaurants: ${city.activeRestaurantsCount}", fontSize = 12.sp, color = Color(0xFF64748B))
                Text("Riders: ${city.activePartnersCount}", fontSize = 12.sp, color = Color(0xFF64748B))
                Text("Orders: ${city.totalOrdersCount}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF97316))
            }
        }
    }
}
