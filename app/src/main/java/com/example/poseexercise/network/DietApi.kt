package com.example.poseexercise.network

import com.example.poseexercise.network.dto.DietRequest
import com.example.poseexercise.network.dto.DietResponse
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

interface DietApi {
    @POST("diet/save")
    suspend fun saveDiet(@Body body: DietRequest): ApiResponse<DietResponse>

    @GET("diet/getDietbyDate/{userId}")
    suspend fun getDietByDate(@Path("userId") userId: String): ApiResponse<DietResponse>
}
