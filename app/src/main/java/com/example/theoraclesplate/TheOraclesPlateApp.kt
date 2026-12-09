package com.example.theoraclesplate

import android.app.Application
import com.example.theoraclesplate.notifications.PushNotificationManager
import com.google.firebase.FirebaseApp
import com.google.firebase.crashlytics.FirebaseCrashlytics
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class TheOraclesPlateApp : Application() {

    override fun onCreate() {
        super.onCreate()
        PushNotificationManager.ensureChannels(this)
        configureCrashlyticsSafely()
    }

    private fun configureCrashlyticsSafely() {
        runCatching {
            if (FirebaseApp.getApps(this).isNotEmpty()) {
                val crashlytics = FirebaseCrashlytics.getInstance()
                crashlytics.isCrashlyticsCollectionEnabled = !BuildConfig.DEBUG
                crashlytics.setCustomKey("app_flavor", BuildConfig.FLAVOR)
                crashlytics.setCustomKey("version_name", BuildConfig.VERSION_NAME)
            }
        }
    }
}
