package com.example.poseexercise.util

import android.content.Context
import android.content.SharedPreferences
import com.example.poseexercise.network.AuthManager

/**
 * Helper class to manage shared preferences for onboarding and user metrics per account.
 */
class PrefManager(context: Context) {
    private val pref: SharedPreferences =
        context.getSharedPreferences("MyPref", Context.MODE_PRIVATE)

    private fun resolveUserId(userId: String?): String {
        return userId ?: AuthManager.userId ?: "default_user"
    }

    // Check if it is the first time the app/account is being launched.
    fun isFirstTimeLaunch(userId: String? = AuthManager.userId): Boolean {
        val key = "isFirstTimeLaunch_${resolveUserId(userId)}"
        return pref.getBoolean(key, true)
    }

    // Set the first-time launch flag for a specific user ID.
    fun setFirstTimeLaunch(isFirstTime: Boolean, userId: String? = AuthManager.userId) {
        val key = "isFirstTimeLaunch_${resolveUserId(userId)}"
        pref.edit().putBoolean(key, isFirstTime).apply()
    }

    // User Age (default 21)
    fun getAge(userId: String? = AuthManager.userId): Int {
        val key = "user_age_${resolveUserId(userId)}"
        return pref.getInt(key, 21)
    }

    fun setAge(age: Int, userId: String? = AuthManager.userId) {
        val key = "user_age_${resolveUserId(userId)}"
        pref.edit().putInt(key, age).apply()
    }

    // User Height in CM (default 175.0f)
    fun getHeightCm(userId: String? = AuthManager.userId): Float {
        val key = "user_height_cm_${resolveUserId(userId)}"
        return pref.getFloat(key, 175.0f)
    }

    fun setHeightCm(height: Float, userId: String? = AuthManager.userId) {
        val key = "user_height_cm_${resolveUserId(userId)}"
        pref.edit().putFloat(key, height).apply()
    }

    // User Weight in KG (default 70.0f)
    fun getWeightKg(userId: String? = AuthManager.userId): Float {
        val key = "user_weight_kg_${resolveUserId(userId)}"
        return pref.getFloat(key, 70.0f)
    }

    fun setWeightKg(weight: Float, userId: String? = AuthManager.userId) {
        val key = "user_weight_kg_${resolveUserId(userId)}"
        pref.edit().putFloat(key, weight).apply()
    }

    // Height Unit ("CM" or "FT")
    fun getHeightUnit(userId: String? = AuthManager.userId): String {
        val key = "user_height_unit_${resolveUserId(userId)}"
        return pref.getString(key, "CM") ?: "CM"
    }

    fun setHeightUnit(unit: String, userId: String? = AuthManager.userId) {
        val key = "user_height_unit_${resolveUserId(userId)}"
        pref.edit().putString(key, unit).apply()
    }

    // Weight Unit ("KG" or "LBS")
    fun getWeightUnit(userId: String? = AuthManager.userId): String {
        val key = "user_weight_unit_${resolveUserId(userId)}"
        return pref.getString(key, "KG") ?: "KG"
    }

    fun setWeightUnit(unit: String, userId: String? = AuthManager.userId) {
        val key = "user_weight_unit_${resolveUserId(userId)}"
        pref.edit().putString(key, unit).apply()
    }

    // Total User Profile XP
    fun getUserProfileXp(userId: String? = AuthManager.userId): Int {
        val key = "user_profile_xp_${resolveUserId(userId)}"
        return pref.getInt(key, 0)
    }

    fun setUserProfileXp(xp: Int, userId: String? = AuthManager.userId) {
        val key = "user_profile_xp_${resolveUserId(userId)}"
        pref.edit().putInt(key, xp).apply()
    }

    fun addProfileXp(earnedXp: Int, userId: String? = AuthManager.userId): Int {
        val current = getUserProfileXp(userId)
        val updated = current + earnedXp
        setUserProfileXp(updated, userId)
        return updated
    }

    // Exercise Specific XP
    fun getExerciseXp(exerciseName: String, userId: String? = AuthManager.userId): Int {
        val norm = XPManager.normalizeExerciseName(exerciseName)
        val key = "exercise_xp_${resolveUserId(userId)}_$norm"
        return pref.getInt(key, 0)
    }

    fun setExerciseXp(exerciseName: String, xp: Int, userId: String? = AuthManager.userId) {
        val norm = XPManager.normalizeExerciseName(exerciseName)
        val key = "exercise_xp_${resolveUserId(userId)}_$norm"
        pref.edit().putInt(key, xp).apply()
    }

    fun addExerciseXp(exerciseName: String, earnedXp: Int, userId: String? = AuthManager.userId): Int {
        val current = getExerciseXp(exerciseName, userId)
        val updated = current + earnedXp
        setExerciseXp(exerciseName, updated, userId)
        return updated
    }
}

