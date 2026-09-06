package com.example.poseexercise.repository

import com.example.poseexercise.network.ApiServices
import com.example.poseexercise.network.dto.ChallengeCreateRequest
import com.example.poseexercise.network.dto.ChallengeDto
import com.example.poseexercise.network.dto.ChallengeSubmitRequest

class ChallengeRepository {
    suspend fun findOpponent(): ChallengeDto? = ApiServices.challengeApi.findOpponent().data
    suspend fun create(opponentId: String, metric: String, target: Int): ChallengeDto? =
        ApiServices.challengeApi.createChallenge(ChallengeCreateRequest(opponentId, metric, target)).data

    suspend fun myChallenges(): List<ChallengeDto> = ApiServices.challengeApi.myChallenges().data ?: emptyList()
    suspend fun accept(challengeId: String): ChallengeDto? = ApiServices.challengeApi.acceptChallenge(challengeId).data
    suspend fun submitResult(challengeId: String, score: Int, won: Boolean): ChallengeDto? =
        ApiServices.challengeApi.submitChallengeResult(challengeId, ChallengeSubmitRequest(score, won)).data
}
