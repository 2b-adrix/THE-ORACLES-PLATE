package com.example.theoraclesplate.notifications

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

@Composable
fun NotificationPermissionAndTokenSync(
    pushNotificationManager: PushNotificationManager
) {
    var promptedThisSession by rememberSaveable { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            pushNotificationManager.syncCurrentTokenIfLoggedIn()
        }
    }

    LaunchedEffect(Unit) {
        pushNotificationManager.syncCurrentTokenIfLoggedIn()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !pushNotificationManager.hasNotificationPermission() &&
            !promptedThisSession
        ) {
            promptedThisSession = true
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
