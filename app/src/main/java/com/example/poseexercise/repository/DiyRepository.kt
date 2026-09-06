package com.example.poseexercise.repository

import com.example.poseexercise.network.ApiServices
import com.example.poseexercise.network.dto.DiyRequest
import com.example.poseexercise.network.dto.DiyResponse

class DiyRepository {
    suspend fun save(userId: String, title: String, description: String?, category: String?): DiyResponse? =
        ApiServices.diyApi.saveDiy(DiyRequest(userId, title, description, category)).data

    suspend fun getByUser(userId: String): DiyResponse? =
        ApiServices.diyApi.getDiyByUser(userId).data
}
