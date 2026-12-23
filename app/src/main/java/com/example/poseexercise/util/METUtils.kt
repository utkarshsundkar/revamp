package com.example.poseexercise.util

import java.util.Locale

object METUtils {

    /**
     * Standard Metabolic Equivalent of Task (MET) values for tracked exercises:
     * - Push-up: 8.0 METs
     * - Squat: 5.0 METs
     * - Crunches / Sit-up: 4.3 METs
     * - Lunge: 6.0 METs
     * - Jumping Jacks: 8.0 METs
     * - Glute Bridge: 4.0 METs
     * - Mountain Climbers: 8.0 METs
     * - High Knees: 8.0 METs
     * - Froggers: 8.0 METs
     * - Plank: 3.8 METs
     * - Cat-Cow: 2.8 METs
     */
    fun getMetValue(exerciseName: String): Double {
        val name = exerciseName.lowercase(Locale.ROOT).trim()
        return when {
            name.contains("push") -> 8.0
            name.contains("squat") -> 5.0
            name.contains("crunch") || name.contains("situp") -> 4.3
            name.contains("lunge") -> 6.0
            name.contains("jack") -> 8.0
            name.contains("bridge") -> 4.0
            name.contains("climber") -> 8.0
            name.contains("knee") -> 8.0
            name.contains("frog") -> 8.0
            name.contains("plank") -> 3.8
            name.contains("cat") || name.contains("cow") -> 2.8
            name.contains("shoulder") -> 6.0
            name.contains("tree") -> 2.5
            else -> 5.0
        }
    }

    /**
     * Calculates total calories burned using the standard MET formula:
     * Calories = (MET * 3.5 * weightKg / 200) * durationMinutes
     */
    fun calculateCalories(
        exerciseName: String,
        reps: Int,
        durationInMin: Double,
        weightKg: Double
    ): Double {
        val met = getMetValue(exerciseName)
        val validWeight = if (weightKg > 0) weightKg else 70.0

        // If duration is 0 or very short, estimate based on reps (~2.5 sec per rep)
        val effectiveDuration = if (durationInMin > 0.05) {
            durationInMin
        } else {
            (reps * 2.5) / 60.0
        }

        if (effectiveDuration <= 0) return 0.0

        val calories = (met * 3.5 * validWeight / 200.0) * effectiveDuration
        return Math.round(calories * 10.0) / 10.0
    }
}
