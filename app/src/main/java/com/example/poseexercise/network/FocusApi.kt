package com.example.poseexercise.network

import com.example.poseexercise.network.dto.FocusSessionRequest
import com.example.poseexercise.network.dto.FocusSessionResponse
import retrofit2.http.Body
import retrofit2.http.POST

interface FocusApi {
    @POST("focus/start")
    suspend fun startFocus(@Body body: FocusSessionRequest): ApiResponse<FocusSessionResponse>

    @POST("focus/end")
    suspend fun endFocus(@Body body: FocusSessionRequest): ApiResponse<FocusSessionResponse>

    @POST("focus/check")
    suspend fun checkFocus(): ApiResponse<FocusSessionResponse>
}
