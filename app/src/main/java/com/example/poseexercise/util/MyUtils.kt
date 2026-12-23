package com.example.poseexercise.util

import android.util.Log

class MyUtils {

    companion object {
        fun exerciseNameToDisplay(variableName: String): String {
            return when (variableName) {
                "squats" -> "Squat"
                "pushups_down" -> "Push up"
                "lunges" -> "Lunge"
                "situp_up" -> "Crunches"
                "jumping_jacks_up" -> "Jumping Jacks"
                "glute_bridge_up", "deadlift_down" -> "Glute Bridge"
                "mountain_climbers_up" -> "Mountain Climbers"
                "shoulderpress_down" -> "Shoulder Press"
                "high_knees_up", "warrior" -> "High Knees"
                "froggers_up" -> "Froggers"
                "tree_pose" -> "Tree Yoga"
                "cat_cow" -> "Cat-Cow"
                "plank_pose" -> "Plank"
                // Add more cases as needed
                else -> variableName // Default to the original name if not matched
            }
        }

        fun convertTimeStringToMinutes(timeString: String): Double {
            val components = timeString.split(":")
            val total: Double

            when (components.size) {
                2 -> {
                    val (minutes, seconds) = components.map { it.toDouble() }
                    total = minutes + seconds / 60
                    Log.d("total-time $minutes $seconds", total.toString())
                }

                3 -> {
                    val (hours, minutes, seconds) = components.map { it.toDouble() }
                    total = hours * 60 + minutes + seconds / 60
                    Log.d("total-time $hours $minutes $seconds", total.toString())
                }

                else -> {
                    Log.e(
                        "Invalid time format",
                        "The time string must be in 'hh:mm' or 'hh:mm:ss' format."
                    )
                    return 0.0
                }
            }
            return total
        }

        fun databaseNameToClassification(variableName: String): String {
            if (variableName.isBlank()) return ""
            return when (variableName.trim()) {
                "Push up", "pushups_down", "Pushups", "pushups", "push up", "Push Up" -> "pushups_down"
                "Lunge", "lunges", "Lunges", "lunge" -> "lunges"
                "Squat", "squats", "Squats", "squat" -> "squats"
                "Crunches", "crunches", "Crunch", "crunch", "Sit up", "situp_up", "Situps", "situps", "sit up", "Sit Up" -> "situp_up"
                "Jumping Jacks", "Jumping jacks", "jumping_jacks_up", "jumping jacks" -> "jumping_jacks_up"
                "Glute Bridge", "Glute bridge", "glute_bridge_up", "glute bridge", "Dead lift", "deadlift_down" -> "glute_bridge_up"
                "Mountain Climbers", "Mountain climbers", "mountain_climbers_up", "mountain climbers" -> "mountain_climbers_up"
                "Shoulder Press", "Shoulder press", "shoulder press", "shoulderpress_down", "shoulderpress", "ShoulderPress" -> "shoulderpress_down"
                "High Knees", "High knees", "high_knees_up", "high knees", "Warrior Yoga", "Warrior yoga", "warrior" -> "high_knees_up"
                "Froggers", "froggers", "froggers_up", "frogger" -> "froggers_up"
                "Tree Yoga", "Tree yoga", "tree yoga", "tree_pose", "TreeYoga", "tree yoga pose" -> "tree_pose"
                "Cat-Cow", "cat_cow", "Cat-cow", "Cat Cow", "cat cow" -> "cat_cow"
                "Plank", "plank", "plank_pose", "Plank Hold", "plank hold" -> "plank_pose"
                // Add more cases as needed
                else -> variableName.trim() // Default to the original name if not matched
            }
        }
    }
}