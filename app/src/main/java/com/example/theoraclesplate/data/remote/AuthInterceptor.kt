package com.example.theoraclesplate.data.remote

import com.example.theoraclesplate.data.local.TokenManager
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject

class AuthInterceptor @Inject constructor(
    private val tokenManager: TokenManager
) : Interceptor {

    companion object {
        private val PUBLIC_AUTH_PATHS = setOf(
            "/api/auth/login",
            "/api/auth/signup",
            "/api/v1/auth/login",
            "/api/v1/auth/register",
            "/api/v1/auth/refresh"
        )
    }

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val path = original.url.encodedPath
        if (PUBLIC_AUTH_PATHS.any { path.endsWith(it) }) {
            return chain.proceed(original)
        }

        val token = tokenManager.getToken()
        val request = if (token != null) {
            original.newBuilder()
                .header("Authorization", "Bearer $token")
                .build()
        } else {
            original
        }
        return chain.proceed(request)
    }
}
