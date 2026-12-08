package com.example.theoraclesplate.ui.home.viewmodel

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.theoraclesplate.data.local.TokenManager
import com.example.theoraclesplate.data.repository.PlatformV1Repository
import com.example.theoraclesplate.domain.use_case.HomeUseCases
import com.example.theoraclesplate.model.CityDto
import com.example.theoraclesplate.model.FoodItem
import com.example.theoraclesplate.model.RestaurantDto
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeState(
    val banners: List<String> = emptyList(),
    val cities: List<CityDto> = emptyList(),
    val selectedCity: CityDto? = null,
    val restaurants: List<RestaurantDto> = emptyList(),
    val selectedRestaurant: RestaurantDto? = null,
    val popularFood: List<FoodItem> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val homeUseCases: HomeUseCases,
    private val platformV1Repository: PlatformV1Repository,
    private val tokenManager: TokenManager
) : ViewModel() {

    private val _state = mutableStateOf(HomeState())
    val state: State<HomeState> = _state

    private var getBannersJob: Job? = null

    init {
        getBanners()
        loadInitialDiscovery()
    }

    private fun getBanners() {
        getBannersJob?.cancel()
        getBannersJob = homeUseCases.getBanners()
            .onEach { result ->
                result.onSuccess { banners ->
                    _state.value = state.value.copy(banners = banners)
                }
            }
            .launchIn(viewModelScope)
    }

    fun loadInitialDiscovery() {
        viewModelScope.launch {
            _state.value = state.value.copy(isLoading = true, error = null)
            try {
                val cities = platformV1Repository.getActiveCities()
                val savedCityId = tokenManager.getSelectedCityId()
                val selected = cities.firstOrNull { it.id == savedCityId } ?: cities.firstOrNull()
                if (selected != null) {
                    tokenManager.saveSelectedCityId(selected.id)
                }
                _state.value = state.value.copy(
                    cities = cities,
                    selectedCity = selected
                )
                loadCityContent(selected?.id)
            } catch (e: Exception) {
                _state.value = state.value.copy(
                    isLoading = false,
                    error = e.message ?: "Failed to load cities"
                )
            }
        }
    }

    fun selectCity(city: CityDto) {
        tokenManager.saveSelectedCityId(city.id)
        _state.value = state.value.copy(
            selectedCity = city,
            selectedRestaurant = null,
            isLoading = true,
            error = null
        )
        viewModelScope.launch {
            loadCityContent(city.id)
        }
    }

    fun selectRestaurant(restaurant: RestaurantDto?) {
        _state.value = state.value.copy(selectedRestaurant = restaurant, isLoading = true, error = null)
        viewModelScope.launch {
            try {
                val items = if (restaurant == null) {
                    platformV1Repository.searchMenu(cityId = state.value.selectedCity?.id)
                } else {
                    platformV1Repository.getRestaurantDetails(restaurant.id).items
                }
                _state.value = state.value.copy(popularFood = items, isLoading = false)
            } catch (e: Exception) {
                _state.value = state.value.copy(
                    isLoading = false,
                    error = e.message ?: "Failed to load menu"
                )
            }
        }
    }

    private suspend fun loadCityContent(cityId: String?) {
        try {
            val restaurants = platformV1Repository.listRestaurants(cityId = cityId)
            val menuItems = platformV1Repository.searchMenu(cityId = cityId)
            _state.value = state.value.copy(
                restaurants = restaurants,
                popularFood = menuItems,
                isLoading = false,
                error = null
            )
        } catch (e: Exception) {
            _state.value = state.value.copy(
                isLoading = false,
                error = e.message ?: "Failed to load restaurants"
            )
        }
    }
}
