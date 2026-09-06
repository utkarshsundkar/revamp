package com.example.poseexercise.repository

import android.content.Context
import com.example.poseexercise.network.ApiServices
import com.example.poseexercise.network.dto.UpdateExerciseXpRequest
import com.example.poseexercise.network.dto.XpAwardRequest
import com.example.poseexercise.network.dto.XpLeaderboardResponse
import com.example.poseexercise.network.dto.XpProfileResponse
import com.example.poseexercise.util.PrefManager

class XpRepository {
    suspend fun award(userId: String, amount: Int, reason: String?) =
        ApiServices.xpApi.awardXp(XpAwardRequest(userId, amount, reason)).data

    suspend fun getUser(userId: String): XpProfileResponse? = ApiServices.xpApi.getUserXp(userId).data
    suspend fun getDuo(userId: String): XpProfileResponse? = ApiServices.xpApi.getDuoXp(userId).data
    suspend fun leaderboard(): XpLeaderboardResponse =
        ApiServices.xpApi.leaderboard().data ?: XpLeaderboardResponse(emptyList())

    suspend fun updateExerciseXp(userId: String, exerciseName: String, repsPerformed: Int, xpEarned: Int? = null) {
        try {
            ApiServices.xpApi.updateExerciseXp(
                UpdateExerciseXpRequest(userId, exerciseName, repsPerformed, xpEarned)
            )
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun syncUserXpFromBackend(context: Context, userId: String) {
        try {
            val res = getUser(userId)
            val prefManager = PrefManager(context)
            if (res != null) {
                val totalXp = res.totalXP ?: res.totalXp ?: 0
                prefManager.setUserProfileXp(totalXp, userId)

                val items = res.exerciseXP ?: emptyList()
                for (item in items) {
                    prefManager.setExerciseXp(item.exerciseName, item.totalXP, userId)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}

