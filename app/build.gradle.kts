
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.hilt)
    kotlin("kapt")
}

val rootGoogleServices = file("google-services.json")
val rootGoogleServicesText = if (rootGoogleServices.exists()) rootGoogleServices.readText() else ""
val hasAllFlavorFirebaseClients = listOf("buyer", "seller", "delivery", "admin").all { flavor ->
    rootGoogleServicesText.contains("com.example.theoraclesplate.$flavor")
}
val hasPerFlavorGoogleServices = listOf("buyer", "seller", "delivery", "admin").any { flavor ->
    file("src/$flavor/google-services.json").exists()
}
val firebaseServicesConfigured = hasAllFlavorFirebaseClients || hasPerFlavorGoogleServices
if (firebaseServicesConfigured) {
    apply(plugin = "com.google.gms.google-services")
    apply(plugin = "com.google.firebase.crashlytics")
}

kapt {
    correctErrorTypes = true
}

val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties().apply {
    if (keystorePropertiesFile.exists()) {
        keystorePropertiesFile.inputStream().use { load(it) }
    }
}
val releaseStoreFilePath = keystoreProperties.getProperty("storeFile")
    ?: System.getenv("ORACLE_KEYSTORE_PATH")
val releaseStorePassword = keystoreProperties.getProperty("storePassword")
    ?: System.getenv("ORACLE_KEYSTORE_PASSWORD")
val releaseKeyAlias = keystoreProperties.getProperty("keyAlias")
    ?: System.getenv("ORACLE_KEY_ALIAS")
val releaseKeyPassword = keystoreProperties.getProperty("keyPassword")
    ?: System.getenv("ORACLE_KEY_PASSWORD")
val hasReleaseSigning = !releaseStoreFilePath.isNullOrBlank() &&
    !releaseStorePassword.isNullOrBlank() &&
    !releaseKeyAlias.isNullOrBlank() &&
    !releaseKeyPassword.isNullOrBlank() &&
    file(releaseStoreFilePath).let { it.exists() || rootProject.file(releaseStoreFilePath).exists() }

android {
    namespace = "com.example.theoraclesplate"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.example.theoraclesplate"
        minSdk = 24
        targetSdk = 36
        versionCode = 3
        versionName = "1.1"
        buildConfigField("boolean", "FIREBASE_CONFIGURED", firebaseServicesConfigured.toString())
        val googleSignInEnabled = (project.findProperty("ORACLE_GOOGLE_SIGN_IN_ENABLED") as String?)?.toBoolean() ?: false
        buildConfigField("boolean", "GOOGLE_SIGN_IN_ENABLED", googleSignInEnabled.toString())

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                val resolvedStore = file(releaseStoreFilePath!!)
                storeFile = if (resolvedStore.exists()) resolvedStore else rootProject.file(releaseStoreFilePath)
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }
    buildFeatures {
        buildConfig = true
        compose = true
    }
    composeOptions {
        // Explicitly set the Kotlin compiler extension version compatible with Kotlin 2.0
        kotlinCompilerExtensionVersion = "1.6.0"
    }
    buildTypes {
        val oracleEnv = (project.findProperty("ORACLE_ENV") as String?) ?: "default"
        val stagingBaseUrl = (project.findProperty("ORACLE_API_BASE_URL_STAGING") as String?)
        debug {
            val debugBaseUrl = if (oracleEnv.equals("staging", ignoreCase = true) && !stagingBaseUrl.isNullOrBlank()) {
                stagingBaseUrl
            } else {
                (project.findProperty("ORACLE_API_BASE_URL_DEBUG") as String?) ?: "http://10.0.2.2:8080/"
            }
            buildConfigField("String", "API_BASE_URL", "\"$debugBaseUrl\"")
        }
        release {
            val releaseBaseUrl = if (oracleEnv.equals("staging", ignoreCase = true) && !stagingBaseUrl.isNullOrBlank()) {
                stagingBaseUrl
            } else {
                (project.findProperty("ORACLE_API_BASE_URL_RELEASE") as String?) ?: "https://api.oraclesplate.com/"
            }
            buildConfigField("String", "API_BASE_URL", "\"$releaseBaseUrl\"")
            isMinifyEnabled = true
            isShrinkResources = true
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    flavorDimensions += "appType"
    productFlavors {
        create("buyer") {
            dimension = "appType"
            applicationIdSuffix = ".buyer"
            versionNameSuffix = "-buyer"
        }
        create("seller") {
            dimension = "appType"
            applicationIdSuffix = ".seller"
            versionNameSuffix = "-seller"
        }
        create("delivery") {
            dimension = "appType"
            applicationIdSuffix = ".delivery"
            versionNameSuffix = "-delivery"
        }
        create("admin") {
            dimension = "appType"
            applicationIdSuffix = ".admin"
            versionNameSuffix = "-admin"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlin {
        jvmToolchain(17)

    }
}
dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.recyclerview)
    implementation(libs.androidx.cardview)
    
    // Compose
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation("androidx.compose.material3:material3:1.4.0")
    implementation(libs.androidx.material3)
    implementation("androidx.compose.material:material-icons-extended")
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)

    testImplementation(libs.junit)
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.1")
    testImplementation("io.mockk:mockk:1.13.13")
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)

    // Security (EncryptedSharedPreferences)
    implementation("androidx.security:security-crypto:1.1.0")

    // Google Play Services Location
    implementation("com.google.android.gms:play-services-location:21.0.1")

    // Coil
    implementation(libs.coil.compose)
    implementation(libs.retrofit)
    implementation(libs.retrofit.gson)

    // OkHttp
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")

    // Hilt
    implementation(libs.hilt.android)
    kapt(libs.hilt.compiler)
    kapt(libs.androidx.hilt.compiler)
    implementation(libs.androidx.hilt.navigation.compose)

    // Firebase Messaging & Crashlytics
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.messaging)
    implementation(libs.firebase.crashlytics)

    // OpenStreetMap
    implementation("org.osmdroid:osmdroid-android:6.1.18")
    implementation("androidx.preference:preference-ktx:1.2.1")

}
