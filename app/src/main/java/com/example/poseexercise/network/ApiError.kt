package com.example.poseexercise.network

data class ApiError(
    val statusCode: Int,
    val errorMessage: String,
    val errors: List<String> = emptyList()
) : Exception(errorMessage)
