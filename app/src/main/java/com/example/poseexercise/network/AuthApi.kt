package com.example.poseexercise.network

import com.example.poseexercise.network.dto.AuthData
import com.example.poseexercise.network.dto.AuthRequest
import com.example.poseexercise.network.dto.ChangePasswordRequest
import com.example.poseexercise.network.dto.CheckEmailRequest
import com.example.poseexercise.network.dto.CheckEmailResponse
import com.example.poseexercise.network.dto.GoogleAuthRequest
import com.example.poseexercise.network.dto.MojoAuthRequest
import retrofit2.http.Body
import retrofit2.http.POST

interface AuthApi {
    @POST("users/register")
    suspend fun register(@Body req: AuthRequest): ApiResponse<AuthData>

    @POST("users/login")
    suspend fun login(@Body req: AuthRequest): ApiResponse<AuthData>

    @POST("users/request-otp")
    suspend fun requestOtp(@Body req: CheckEmailRequest): ApiResponse<Unit>

    @POST("users/auth-mojo")
    suspend fun mojoAuth(@Body req: MojoAuthRequest): ApiResponse<AuthData>

    @POST("users/google-auth")
    suspend fun googleAuth(@Body req: GoogleAuthRequest): ApiResponse<AuthData>

    @POST("users/check-email")
    suspend fun checkEmail(@Body req: CheckEmailRequest): ApiResponse<CheckEmailResponse>

    @POST("users/change-password")
    suspend fun changePassword(@Body req: ChangePasswordRequest): ApiResponse<Unit>
}
