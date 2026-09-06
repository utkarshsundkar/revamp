package com.example.poseexercise.network

import com.example.poseexercise.network.dto.ChallengeCreateRequest
import com.example.poseexercise.network.dto.ChallengeDto
import com.example.poseexercise.network.dto.ChallengeSubmitRequest
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

interface ChallengeApi {
    @GET("challenges/find-opponent")
    suspend fun findOpponent(): ApiResponse<ChallengeDto>

    @POST("challenges/create")
    suspend fun createChallenge(@Body body: ChallengeCreateRequest): ApiResponse<ChallengeDto>

    @GET("challenges/my-challenges")
    suspend fun myChallenges(): ApiResponse<List<ChallengeDto>>

    @POST("challenges/{challengeId}/accept")
    suspend fun acceptChallenge(@Path("challengeId") challengeId: String): ApiResponse<ChallengeDto>

    @POST("challenges/{challengeId}/submit-result")
    suspend fun submitChallengeResult(
        @Path("challengeId") challengeId: String,
        @Body body: ChallengeSubmitRequest
    ): ApiResponse<ChallengeDto>
}
