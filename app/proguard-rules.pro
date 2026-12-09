# R8 / ProGuard rules for THE ORACLE'S PLATE (Buyer, Seller, Delivery, Admin)

# Preserve Retrofit / Gson / WebSocket metadata and annotations
-keepattributes Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations
-keep class com.example.theoraclesplate.model.** { *; }
-keep class com.example.theoraclesplate.data.remote.** { *; }
-keep class com.example.theoraclesplate.data.realtime.** { *; }
-keep class * extends kotlin.coroutines.jvm.internal.SuspendLambda
-keep class kotlin.Metadata { *; }

# Retrofit & Gson
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}
-keepattributes *Annotation*
-keepclassmembers class * {
    @com.google.gson.annotations.SerializedName <fields>;
}

# Keep WebView JavascriptInterface methods (Razorpay Checkout bridge)
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# Hilt & ViewModel
-keep class * extends androidx.lifecycle.ViewModel
-keep class * implements dagger.hilt.EntryPoint
-keep class * implements dagger.hilt.InstallIn
-keep @dagger.hilt.InstallIn class *
-keep @dagger.hilt.DefineComponent class *

# EncryptedSharedPreferences & Tink
-keep class androidx.security.crypto.** { *; }
-keep class com.google.crypto.tink.** { *; }
-dontwarn com.google.crypto.tink.**

# Firebase Messaging & Crashlytics
-keep class com.google.firebase.** { *; }
-keep class org.json.JSONObject { *; }

# osmdroid
-keep class org.osmdroid.** { *; }
-dontwarn org.osmdroid.**
-dontwarn org.apache.http.**

# Coil
-keep class coil.memory.MemoryCache { *; }
-keep class coil.disk.DiskCache { *; }
-keep class coil.fetch.Fetcher { *; }
-keep class coil.decode.Decoder { *; }
-keep class coil.request.ImageRequest { *; }
-keep class coil.request.ImageResult { *; }
