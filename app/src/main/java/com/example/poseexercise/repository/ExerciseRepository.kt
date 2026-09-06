package com.example.poseexercise.repository

import com.example.poseexercise.network.ApiServices
import com.example.poseexercise.network.dto.ExerciseProgressUpdateRequest
import com.example.poseexercise.network.dto.ExerciseRequest
import com.example.poseexercise.network.dto.FocusExerciseRequest
import com.example.poseexercise.network.dto.WorkoutCompletionRequest

class ExerciseRepository {

    suspend fun saveExercise(userId: String, name: String, reps: Int, confidence: Float, isComplete: Boolean) {
        ApiServices.exerciseApi.saveExercise(
            ExerciseRequest(userId, name, reps, confidence, isComplete)
        )
    }

    suspend fun saveFocusExercise(userId: String, focusSessionId: String, name: String, reps: Int) {
        ApiServices.exerciseApi.saveFocusExercise(FocusExerciseRequest(userId, focusSessionId, name, reps))
    }

    suspend fun completeWorkout(userId: String, totalReps: Int, totalCalories: Double, workoutTimeMin: Double) {
        ApiServices.exerciseApi.completeWorkout(WorkoutCompletionRequest(userId, totalReps, totalCalories, workoutTimeMin))
    }

    suspend fun updateProgress(exerciseId: String, reps: Int, isComplete: Boolean) {
        ApiServices.exerciseApi.updateProgress(ExerciseProgressUpdateRequest(exerciseId, reps, isComplete))
    }

    suspend fun userExercises(userId: String) = ApiServices.exerciseApi.getUserExercises(userId).data
    suspend fun totalReps() = ApiServices.exerciseApi.getTotalReps().data
    suspend fun stats() = ApiServices.exerciseApi.getWorkoutStats().data
    suspend fun progressSummary() = ApiServices.exerciseApi.getProgressSummary().data
    suspend fun duoCompare() = ApiServices.exerciseApi.getDuoCompareStats().data
}
