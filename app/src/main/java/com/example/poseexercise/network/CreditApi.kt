package com.example.poseexercise.network

import com.example.poseexercise.network.dto.CreditGiveRequest
import com.example.poseexercise.network.dto.CreditResponse
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

interface CreditApi {
    @POST("credit/give")
    suspend fun giveCredits(@Body body: CreditGiveRequest): ApiResponse<CreditResponse>

    @GET("credit/get/{userId}")
    suspend fun getCredits(@Path("userId") userId: String): ApiResponse<CreditResponse>
}
