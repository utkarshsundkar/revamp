package com.example.poseexercise.network

import com.example.poseexercise.network.dto.ActivateTrialResponse
import com.example.poseexercise.network.dto.CurrentUserData
import com.example.poseexercise.network.dto.LeaderboardData
import com.example.poseexercise.network.dto.PartnerRequestBody
import com.example.poseexercise.network.dto.PartnerRequestsResponse
import com.example.poseexercise.network.dto.PartnerStatusResponse
import com.example.poseexercise.network.dto.UpdateAccountRequest
import com.example.poseexercise.network.dto.UserDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path

interface UserApi {
    @POST("users/logout")
    suspend fun logout(): ApiResponse<Unit>

    @POST("users/refresh-token")
    suspend fun refreshToken(): ApiResponse<Map<String, String>>

    @GET("users/current-user")
    suspend fun currentUser(): ApiResponse<CurrentUserData>

    @PATCH("users/update-account")
    suspend fun updateAccount(@Body req: UpdateAccountRequest): ApiResponse<UserDto>

    @POST("users/activate-trial")
    suspend fun activateTrial(): ApiResponse<ActivateTrialResponse>

    @GET("users/leaderboard")
    suspend fun leaderboard(): ApiResponse<LeaderboardData>

    @DELETE("users/{id}")
    suspend fun deleteAccount(@Path("id") id: String): ApiResponse<Unit>

    @DELETE("users/delete-account")
    suspend fun deleteAccountSelf(): ApiResponse<Unit>

    @POST("users/send-partner-request")
    suspend fun sendPartnerRequest(@Body body: PartnerRequestBody): ApiResponse<Any>

    @POST("users/accept-partner-request/{requestId}")
    suspend fun acceptPartnerRequest(@Path("requestId") requestId: String): ApiResponse<Any>

    @POST("users/reject-partner-request/{requestId}")
    suspend fun rejectPartnerRequest(@Path("requestId") requestId: String): ApiResponse<Any>

    @GET("users/partner-requests")
    suspend fun partnerRequests(): ApiResponse<PartnerRequestsResponse>

    @GET("users/partner-status")
    suspend fun partnerStatus(): ApiResponse<PartnerStatusResponse>

    @POST("users/unlink-partner")
    suspend fun unlinkPartner(): ApiResponse<Unit>
}
