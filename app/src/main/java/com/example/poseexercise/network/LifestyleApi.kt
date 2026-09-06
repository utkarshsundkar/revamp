package com.example.poseexercise.network

import com.example.poseexercise.network.dto.LifestyleRequest
import com.example.poseexercise.network.dto.LifestyleResponse
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

interface LifestyleApi {
    @POST("lifestyle/save")
    suspend fun saveLifestyle(@Body body: LifestyleRequest): ApiResponse<LifestyleResponse>

    @GET("lifestyle/get/{userId}")
    suspend fun getLifestyle(@Path("userId") userId: String): ApiResponse<LifestyleResponse>
}
