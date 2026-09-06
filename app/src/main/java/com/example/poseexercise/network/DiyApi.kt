package com.example.poseexercise.network

import com.example.poseexercise.network.dto.DiyRequest
import com.example.poseexercise.network.dto.DiyResponse
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

interface DiyApi {
    @POST("diy/save")
    suspend fun saveDiy(@Body body: DiyRequest): ApiResponse<DiyResponse>

    @GET("diy/getAll/{userId}")
    suspend fun getDiyByUser(@Path("userId") userId: String): ApiResponse<DiyResponse>
}
