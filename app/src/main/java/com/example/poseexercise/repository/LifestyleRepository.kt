package com.example.poseexercise.repository

import com.example.poseexercise.network.ApiServices
import com.example.poseexercise.network.dto.LifestyleRequest
import com.example.poseexercise.network.dto.LifestyleResponse

class LifestyleRepository {
    suspend fun save(req: LifestyleRequest): LifestyleResponse? =
        ApiServices.lifestyleApi.saveLifestyle(req).data

    suspend fun get(userId: String): LifestyleResponse? =
        ApiServices.lifestyleApi.getLifestyle(userId).data
}
