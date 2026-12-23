package com.example.poseexercise.util

import kotlin.math.floor
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * XPManager: Calculates per-rep exercise XP, exercise level, user profile level,
 * and XP thresholds based on difficulty and estimated calorie burn per rep.
 */
object XPManager {

    data class ExerciseXpInfo(
        val xpPerRep: Int,
        val isDuration: Boolean = false
    )

    fun normalizeExerciseName(rawName: String): String {
        val norm = rawName.lowercase().trim()
        return when {
            norm.contains("push") -> "pushup"
            norm.contains("squat") -> "squat"
            norm.contains("crunch") || norm.contains("situp") || norm.contains("sit_up") || norm.contains("sit up") -> "crunches"
            norm.contains("lunge") -> "lunges"
            norm.contains("jack") -> "jumpingjacks"
            norm.contains("bridge") || norm.contains("dead") -> "glutebridge"
            norm.contains("climber") -> "mountainclimbers"
            norm.contains("knee") -> "highknees"
            norm.contains("frog") -> "froggers"
            norm.contains("cat") || norm.contains("cow") -> "catcow"
            norm.contains("plank") -> "plank"
            norm.contains("shoulder") -> "shoulderpress"
            norm.contains("tree") -> "treeyoga"
            else -> norm
        }
    }

    private val EXERCISE_MAP = mapOf(
        "pushup" to ExerciseXpInfo(26),
        "squat" to ExerciseXpInfo(19),
        "crunches" to ExerciseXpInfo(17),
        "lunges" to ExerciseXpInfo(20),
        "plank" to ExerciseXpInfo(4, isDuration = true),
        "catcow" to ExerciseXpInfo(3, isDuration = true),
        "jumpingjacks" to ExerciseXpInfo(22),
        "highknees" to ExerciseXpInfo(24),
        "mountainclimbers" to ExerciseXpInfo(24),
        "froggers" to ExerciseXpInfo(26),
        "glutebridge" to ExerciseXpInfo(14),
        "shoulderpress" to ExerciseXpInfo(18),
        "treeyoga" to ExerciseXpInfo(3, isDuration = true)
    )

    fun getXpPerRep(exerciseName: String): Int {
        val key = normalizeExerciseName(exerciseName)
        return EXERCISE_MAP[key]?.xpPerRep ?: 15
    }

    fun isDurationExercise(exerciseName: String): Boolean {
        val key = normalizeExerciseName(exerciseName)
        return EXERCISE_MAP[key]?.isDuration ?: false
    }

    fun getExerciseLevel(xp: Int): Int {
        if (xp < 250) return 1
        val n = floor((-15.0 + sqrt(325.0 + 0.4 * xp)) / 20.0).toInt()
        return max(1, n)
    }

    fun getXpRequiredForExerciseLevel(level: Int): Int {
        if (level <= 1) return 0
        return (100 * level.toDouble().pow(2.0) + 150 * level - 250).toInt()
    }

    fun getProfileLevel(totalXp: Int): Int {
        if (totalXp < 500) return 1
        val m = floor((-25.0 + sqrt(825.0 + 0.4 * totalXp)) / 50.0).toInt()
        return max(1, m)
    }

    fun getXpRequiredForProfileLevel(level: Int): Int {
        if (level <= 1) return 0
        return (250 * level.toDouble().pow(2.0) + 250 * level - 500).toInt()
    }

    fun calculateEarnedXp(exerciseName: String, count: Int): Int {
        val perRep = getXpPerRep(exerciseName)
        return max(0, count * perRep)
    }
}
