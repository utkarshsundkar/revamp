package com.example.poseexercise.repository

import com.example.poseexercise.data.database.AppRepository
import com.example.poseexercise.network.ApiError
import com.example.poseexercise.network.ApiResponse
import com.example.poseexercise.network.ApiServices
import com.example.poseexercise.network.AuthManager
import com.example.poseexercise.network.RetrofitProvider
import com.example.poseexercise.network.dto.AuthRequest
import com.example.poseexercise.network.dto.ChangePasswordRequest
import com.example.poseexercise.network.dto.CheckEmailRequest
import com.example.poseexercise.network.dto.CheckEmailResponse
import com.example.poseexercise.network.dto.MojoAuthRequest
import retrofit2.HttpException

class AuthRepository {

    /**
     * Wraps a Retrofit suspend call so that [HttpException] (non-2xx responses)
     * are caught **on the coroutine thread** and re-thrown as [ApiError].
     *
     * This replaces the old ErrorMappingInterceptor which threw on the OkHttp
     * Dispatcher thread, bypassing coroutine try/catch and killing the process.
     */
    private suspend fun <T> safeCall(block: suspend () -> T): T {
        try {
            return block()
        } catch (e: HttpException) {
            val raw = try { e.response()?.errorBody()?.string().orEmpty() } catch (_: Exception) { "" }
            val parsed = try {
                RetrofitProvider.gson.fromJson(raw, ApiResponse::class.java)
            } catch (_: Exception) { null }
            throw ApiError(e.code(), parsed?.message ?: "Request failed (${e.code()})")
        }
    }

    suspend fun register(username: String, email: String, password: String): com.example.poseexercise.network.dto.UserDto? {
        val resp = safeCall { ApiServices.authApi.register(AuthRequest(username, email, password)) }
        persist(resp.data?.user?.id, resp.data?.user?.email, resp.data?.user?.username,
            resp.data?.accessToken, resp.data?.refreshToken)
        return resp.data?.user
    }

    suspend fun login(email: String, password: String): com.example.poseexercise.network.dto.UserDto? {
        val resp = safeCall { ApiServices.authApi.login(AuthRequest(password = password, email = email)) }
        persist(resp.data?.user?.id, resp.data?.user?.email, resp.data?.user?.username,
            resp.data?.accessToken, resp.data?.refreshToken)
        return resp.data?.user
    }

    suspend fun requestOtp(email: String): String {
        val resp = safeCall { ApiServices.authApi.requestOtp(CheckEmailRequest(email)) }
        return resp.message ?: "OTP sent to your email"
    }

    suspend fun mojoAuth(email: String, name: String?, mojoToken: String?): com.example.poseexercise.network.dto.UserDto? {
        val resp = safeCall { ApiServices.authApi.mojoAuth(MojoAuthRequest(email = email, name = name, mojoToken = mojoToken)) }
        persist(resp.data?.user?.id, resp.data?.user?.email, resp.data?.user?.username,
            resp.data?.accessToken, resp.data?.refreshToken)
        return resp.data?.user
    }

    suspend fun googleAuth(idToken: String, name: String? = null, email: String? = null): com.example.poseexercise.network.dto.UserDto? {
        val resp = safeCall { ApiServices.authApi.googleAuth(com.example.poseexercise.network.dto.GoogleAuthRequest(idToken = idToken, name = name, email = email)) }
        persist(resp.data?.user?.id, resp.data?.user?.email, resp.data?.user?.username,
            resp.data?.accessToken, resp.data?.refreshToken)
        return resp.data?.user
    }

    suspend fun checkEmail(email: String): CheckEmailResponse? =
        safeCall { ApiServices.authApi.checkEmail(CheckEmailRequest(email)) }.data

    suspend fun changePassword(email: String, newPassword: String) {
        safeCall { ApiServices.authApi.changePassword(ChangePasswordRequest(email, newPassword)) }
    }

    suspend fun logout(context: android.content.Context? = null) {
        try { ApiServices.userApi.logout() } catch (_: Exception) { }
        AuthManager.clearSession()
        context?.let { ctx ->
            try {
                val gso = com.google.android.gms.auth.api.signin.GoogleSignInOptions.Builder(
                    com.google.android.gms.auth.api.signin.GoogleSignInOptions.DEFAULT_SIGN_IN
                ).build()
                com.google.android.gms.auth.api.signin.GoogleSignIn.getClient(ctx, gso).signOut()
            } catch (_: Exception) {}
        }
    }

    suspend fun deleteAccount(context: android.content.Context) {
        val uId = AuthManager.userId
        try {
            if (!uId.isNullOrEmpty()) {
                ApiServices.userApi.deleteAccount(uId)
            } else {
                ApiServices.userApi.deleteAccountSelf()
            }
        } catch (_: Exception) {}

        if (!uId.isNullOrEmpty()) {
            try {
                val repo = AppRepository(context.applicationContext as android.app.Application)
                repo.deleteResultForUser(uId)
            } catch (_: Exception) {}

            val prefManager = com.example.poseexercise.util.PrefManager(context)
            prefManager.setFirstTimeLaunch(true, uId)
        }

        try {
            val gso = com.google.android.gms.auth.api.signin.GoogleSignInOptions.Builder(
                com.google.android.gms.auth.api.signin.GoogleSignInOptions.DEFAULT_SIGN_IN
            ).build()
            val client = com.google.android.gms.auth.api.signin.GoogleSignIn.getClient(context, gso)
            client.signOut()
            client.revokeAccess()
        } catch (_: Exception) {}

        AuthManager.clearSession()
    }

    private fun persist(id: String?, email: String?, name: String?, access: String?, refresh: String?) {
        AuthManager.saveSession(
            access = access.orEmpty(),
            refresh = refresh.orEmpty(),
            userId = id,
            email = email,
            name = name
        )
    }
}
