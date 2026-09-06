package com.example.poseexercise.network

import com.google.gson.annotations.SerializedName

data class ApiResponse<T>(
    @SerializedName("statusCode") val statusCode: Int? = null,
    @SerializedName("data") val data: T? = null,
    @SerializedName("message") val message: String? = null,
    @SerializedName("success") val success: Boolean? = null
)
