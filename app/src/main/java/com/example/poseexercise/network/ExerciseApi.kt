package com.example.poseexercise.network

import com.example.poseexercise.network.dto.ExerciseProgressUpdateRequest
import com.example.poseexercise.network.dto.ExerciseRequest
import com.example.poseexercise.network.dto.FocusExerciseRequest
import com.example.poseexercise.network.dto.WorkoutCompletionRequest
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path

interface ExerciseApi {
    @POST("exercise/save")
    suspend fun saveExercise(@Body body: ExerciseRequest): ApiResponse<Any>

    @POST("exercise/saveFocus")
    suspend fun saveFocusExercise(@Body body: FocusExerciseRequest): ApiResponse<Any>

    @POST("exercise/complete")
    suspend fun completeWorkout(@Body body: WorkoutCompletionRequest): ApiResponse<Any>

    @PATCH("exercise/update")
    suspend fun updateProgress(@Body body: ExerciseProgressUpdateRequest): ApiResponse<Any>

    @GET("exercise/getAll/{userId}")
    suspend fun getUserExercises(@Path("userId") userId: String): ApiResponse<Any>

    @GET("exercise/total-reps")
    suspend fun getTotalReps(): ApiResponse<Any>

    @GET("exercise/stats")
    suspend fun getWorkoutStats(): ApiResponse<Any>

    @GET("exercise/progress-summary")
    suspend fun getProgressSummary(): ApiResponse<Any>

    @GET("exercise/duo-compare")
    suspend fun getDuoCompareStats(): ApiResponse<Any>
}
