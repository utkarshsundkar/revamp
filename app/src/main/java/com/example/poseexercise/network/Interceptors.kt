package com.example.poseexercise.network

import com.google.gson.Gson
import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException

/**
 * Adds Authorization: Bearer <accessToken> if a token is stored.
 */
class AuthInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val token = AuthManager.accessToken
        val req = if (!token.isNullOrEmpty()) {
            original.newBuilder()
                .header("Authorization", "Bearer $token")
                .build()
        } else original
        return chain.proceed(req)
    }
}

/**
 * Previously mapped non-2xx responses into a typed [ApiError] by throwing.
 * That was unsafe: OkHttp interceptors run on the OkHttp Dispatcher thread,
 * so the exception bypassed the coroutine try/catch and killed the process.
 *
 * Error mapping is now handled in the repository layer via [safeCall].
 * This interceptor is kept as a no-op pass-through for backwards compatibility
 * with [RetrofitProvider]'s interceptor chain.
 */
class ErrorMappingInterceptor(@Suppress("unused") private val gson: Gson) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        return chain.proceed(chain.request())
    }
}
