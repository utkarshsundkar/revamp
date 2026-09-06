package com.example.poseexercise.network

import com.example.poseexercise.network.dto.OnboardingDto
import com.example.poseexercise.network.dto.UpdateOnboardingRequest
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

interface OnboardingApi {
    @GET("onboarding/")
    suspend fun getOnboarding(): ApiResponse<OnboardingDto>

    @POST("onboarding/update")
    suspend fun updateOnboarding(@Body body: UpdateOnboardingRequest): ApiResponse<OnboardingDto>

    @POST("onboarding/complete")
    suspend fun completeOnboarding(): ApiResponse<Map<String, Boolean>>
}
