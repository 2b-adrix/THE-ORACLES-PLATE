package com.example.theoraclesplate.ui.admin.deliverymanagement.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.theoraclesplate.data.repository.PlatformV1Repository
import com.example.theoraclesplate.model.DeliveryProfileDto
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DeliveryManagementState(
    val partners: List<DeliveryProfileDto> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class DeliveryManagementViewModel @Inject constructor(
    private val platformV1Repository: PlatformV1Repository
) : ViewModel() {

    private val _state = MutableStateFlow(DeliveryManagementState())
    val state = _state.asStateFlow()

    init {
        loadPartners()
    }

    fun loadPartners() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            try {
                val list = platformV1Repository.adminListDeliveryPartners()
                _state.value = _state.value.copy(partners = list, isLoading = false)
            } catch (e: Exception) {
                _state.value = _state.value.copy(error = e.message, isLoading = false)
            }
        }
    }

    fun approvePartner(userId: String) {
        viewModelScope.launch {
            try {
                platformV1Repository.adminApproveDeliveryPartner(userId)
                loadPartners()
            } catch (e: Exception) {
                _state.value = _state.value.copy(error = e.message)
            }
        }
    }
}
