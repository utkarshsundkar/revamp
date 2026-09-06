package com.example.poseexercise.repository

import com.example.poseexercise.network.ApiServices
import com.example.poseexercise.network.dto.DietRequest
import com.example.poseexercise.network.dto.DietResponse

class DietRepository {
    suspend fun saveDiet(userId: String, date: String, meals: List<Map<String, Any>>): DietResponse? =
        ApiServices.dietApi.saveDiet(DietRequest(userId, date, meals)).data

    suspend fun getDietByDate(userId: String): DietResponse? =
        ApiServices.dietApi.getDietByDate(userId).data
}
