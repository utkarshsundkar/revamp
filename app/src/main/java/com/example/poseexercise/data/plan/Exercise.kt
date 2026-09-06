package com.example.poseexercise.data.plan

import androidx.annotation.DrawableRes

/**
 * Data class representing an exercise with Cloudflare image URL support
 */
data class Exercise(
    val id: Long,
    val name: String,
    @DrawableRes
    val image: Int?,
    val calorie: Double,
    val level: String,
    val imageUrl: String? = null
)

/**
 * Data class representing exercise data for a workout
 */
data class ExerciseData(
    val planId: Int? = null,
    val exerciseName: String,
    val repetitions: Int,
    val confidence: Float,
    val isComplete: Boolean
)

/**
 * Class representing the log of exercises performed in a workout
 */
class ExerciseLog {
    private val exerciseMap = mutableMapOf<String, ExerciseData>()

    fun addExercise(
        planId: Int?,
        exerciseName: String,
        repetitions: Int,
        confidence: Float,
        isComplete: Boolean
    ) {
        val exerciseData = ExerciseData(planId, exerciseName, repetitions, confidence, isComplete)
        exerciseMap[exerciseName] = exerciseData
    }

    fun getExerciseData(exerciseName: String): ExerciseData? {
        return exerciseMap[exerciseName]
    }

    fun getExerciseDataList(): List<ExerciseData> {
        return exerciseMap.values.toList()
    }

    fun areAllExercisesCompleted(databaseExercisePlan: List<ExercisePlan>): Boolean {
        return databaseExercisePlan.all { exercisePlan ->
            val exerciseData = exerciseMap[exercisePlan.exerciseName]
            exerciseData?.isComplete ?: false
        }
    }
}

/**
 * Data class representing an exercise plan
 */
data class ExercisePlan(val planId: Int?, val exerciseName: String, var repetitions: Int)
