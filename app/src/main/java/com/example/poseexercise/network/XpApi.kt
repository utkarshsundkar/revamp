package com.example.poseexercise.network

import com.example.poseexercise.network.dto.UpdateExerciseXpRequest
import com.example.poseexercise.network.dto.XpAwardRequest
import com.example.poseexercise.network.dto.XpLeaderboardResponse
import com.example.poseexercise.network.dto.XpProfileResponse
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

interface XpApi {
    @POST("xp/award")
    suspend fun awardXp(@Body body: XpAwardRequest): ApiResponse<Any>

    @POST("xp/update-exercise")
    suspend fun updateExerciseXp(@Body body: UpdateExerciseXpRequest): ApiResponse<Any>

    @GET("xp/{userId}")
    suspend fun getUserXp(@Path("userId") userId: String): ApiResponse<XpProfileResponse>

    @GET("xp/duo/{userId}")
    suspend fun getDuoXp(@Path("userId") userId: String): ApiResponse<XpProfileResponse>

    @GET("xp/leaderboard/top")
    suspend fun leaderboard(): ApiResponse<XpLeaderboardResponse>
}
