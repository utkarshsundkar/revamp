package com.example.poseexercise.repository

import com.example.poseexercise.network.ApiServices
import com.example.poseexercise.network.dto.CurrentUserData
import com.example.poseexercise.network.dto.LeaderboardData
import com.example.poseexercise.network.dto.UpdateAccountRequest
import com.example.poseexercise.network.dto.UserDto

class UserRepository {

    suspend fun me(): UserDto? = ApiServices.userApi.currentUser().data?.user

    suspend fun updateEmail(email: String): UserDto? =
        ApiServices.userApi.updateAccount(UpdateAccountRequest(email)).data

    suspend fun leaderboard(): LeaderboardData =
        ApiServices.userApi.leaderboard().data ?: LeaderboardData(emptyList())

    suspend fun activateFreeTrial() = ApiServices.userApi.activateTrial().data

    suspend fun deleteAccount(id: String) { ApiServices.userApi.deleteAccount(id) }
}
