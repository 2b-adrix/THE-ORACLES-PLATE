package com.example.theoraclesplate.ui.search.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.theoraclesplate.data.local.TokenManager
import com.example.theoraclesplate.data.repository.PlatformV1Repository
import com.example.theoraclesplate.model.FoodItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SearchState(
    val searchQuery: String = "",
    val searchResults: List<FoodItem> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)

@OptIn(FlowPreview::class)
@HiltViewModel
class SearchViewModel @Inject constructor(
    private val platformV1Repository: PlatformV1Repository,
    private val tokenManager: TokenManager
) : ViewModel() {

    private val _state = MutableStateFlow(SearchState())
    val state = _state.asStateFlow()

    private val _searchQuery = MutableStateFlow("")

    init {
        _searchQuery
            .debounce(350)
            .onEach { query ->
                searchMenuItems(query)
            }
            .launchIn(viewModelScope)
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
        _state.value = _state.value.copy(searchQuery = query)
    }

    fun refresh() {
        viewModelScope.launch {
            searchMenuItems(_searchQuery.value)
        }
    }

    private suspend fun searchMenuItems(query: String) {
        _state.value = _state.value.copy(isLoading = true, error = null)
        try {
            val results = platformV1Repository.searchMenu(
                cityId = tokenManager.getSelectedCityId(),
                query = query.takeIf { it.isNotBlank() }
            )
            _state.value = _state.value.copy(
                searchResults = results,
                isLoading = false
            )
        } catch (e: Exception) {
            _state.value = _state.value.copy(
                error = e.message ?: "Search failed",
                isLoading = false
            )
        }
    }
}
