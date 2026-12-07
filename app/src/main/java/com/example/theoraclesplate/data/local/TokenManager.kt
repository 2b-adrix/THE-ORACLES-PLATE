package com.example.theoraclesplate.data.local

import android.content.Context
import android.content.SharedPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TokenManager @Inject constructor(
    @ApplicationContext context: Context
) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("oracle_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_TOKEN = "jwt_token"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_USER_ROLE = "user_role"
        private const val KEY_USER_NAME = "user_name"
        private const val KEY_USER_EMAIL = "user_email"
        private const val KEY_PROFILE_IMAGE = "profile_image"
    }

    fun saveToken(token: String) = prefs.edit().putString(KEY_TOKEN, token).apply()
    fun getToken(): String? = prefs.getString(KEY_TOKEN, null)

    fun saveUserId(uid: String) = prefs.edit().putString(KEY_USER_ID, uid).apply()
    fun getUserId(): String? = prefs.getString(KEY_USER_ID, null)

    fun saveUserRole(role: String) = prefs.edit().putString(KEY_USER_ROLE, role).apply()
    fun getUserRole(): String? = prefs.getString(KEY_USER_ROLE, null)

    fun saveUserName(name: String) = prefs.edit().putString(KEY_USER_NAME, name).apply()
    fun getUserName(): String? = prefs.getString(KEY_USER_NAME, null)

    fun saveUserEmail(email: String) = prefs.edit().putString(KEY_USER_EMAIL, email).apply()
    fun getUserEmail(): String? = prefs.getString(KEY_USER_EMAIL, null)

    fun saveProfileImage(url: String) = prefs.edit().putString(KEY_PROFILE_IMAGE, url).apply()
    fun getProfileImage(): String? = prefs.getString(KEY_PROFILE_IMAGE, null)

    fun clearAll() = prefs.edit().clear().apply()

    fun isLoggedIn(): Boolean = getToken() != null
}
