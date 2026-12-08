package com.example.theoraclesplate.ui.auth.viewmodel

import androidx.lifecycle.ViewModel
import com.example.theoraclesplate.data.local.TokenManager
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class SessionViewModel @Inject constructor(
    val tokenManager: TokenManager
) : ViewModel()
