package com.example.poseexercise.repository

import com.example.poseexercise.network.ApiServices
import com.example.poseexercise.network.dto.CreditGiveRequest
import com.example.poseexercise.network.dto.CreditResponse

class CreditRepository {
    suspend fun give(userId: String, amount: Int, reason: String?): CreditResponse? =
        ApiServices.creditApi.giveCredits(CreditGiveRequest(userId, amount, reason)).data

    suspend fun get(userId: String): CreditResponse? =
        ApiServices.creditApi.getCredits(userId).data
}
