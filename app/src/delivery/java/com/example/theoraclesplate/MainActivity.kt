package com.example.theoraclesplate

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.example.theoraclesplate.ui.theme.THEORACLESPLATETheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            THEORACLESPLATETheme {
                DeliveryNavGraph()
            }
        }
    }
}
