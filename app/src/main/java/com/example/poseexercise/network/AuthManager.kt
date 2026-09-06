package com.example.poseexercise.network

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * Singleton wrapper around EncryptedSharedPreferences for persisting JWT tokens
 * and minimal user identity fields. Falls back to plain SharedPreferences only
 * if EncryptedSharedPreferences cannot be initialised (e.g. broken keystore).
 */
object AuthManager {

    private const val PREF_FILE = "arthlete_secure_prefs"
    private const val KEY_ACCESS_TOKEN = "access_token"
    private const val KEY_REFRESH_TOKEN = "refresh_token"
    private const val KEY_USER_ID = "user_id"
    private const val KEY_USER_EMAIL = "user_email"
    private const val KEY_USER_NAME = "user_name"
    private const val KEY_IS_LOGGED_IN = "is_logged_in"

    private var prefs: SharedPreferences? = null

    fun init(context: Context) {
        if (prefs != null) return
        prefs = try {
            val masterKey = MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            EncryptedSharedPreferences.create(
                context,
                PREF_FILE,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        } catch (e: Exception) {
            context.getSharedPreferences("${PREF_FILE}_fallback", Context.MODE_PRIVATE)
        }
    }

    private fun p(): SharedPreferences = prefs
        ?: throw IllegalStateException("AuthManager.init() must be called before use")

    var accessToken: String?
        get() = p().getString(KEY_ACCESS_TOKEN, null)
        set(value) = p().edit().putString(KEY_ACCESS_TOKEN, value).apply()

    var refreshToken: String?
        get() = p().getString(KEY_REFRESH_TOKEN, null)
        set(value) = p().edit().putString(KEY_REFRESH_TOKEN, value).apply()

    var userId: String?
        get() = p().getString(KEY_USER_ID, null)
        set(value) = p().edit().putString(KEY_USER_ID, value).apply()

    var userEmail: String?
        get() = p().getString(KEY_USER_EMAIL, null)
        set(value) = p().edit().putString(KEY_USER_EMAIL, value).apply()

    var userName: String?
        get() = p().getString(KEY_USER_NAME, null)
        set(value) = p().edit().putString(KEY_USER_NAME, value).apply()

    var isLoggedIn: Boolean
        get() = p().getBoolean(KEY_IS_LOGGED_IN, false)
        set(value) = p().edit().putBoolean(KEY_IS_LOGGED_IN, value).apply()

    fun saveSession(access: String, refresh: String, userId: String?, email: String?, name: String?) {
        accessToken = access
        refreshToken = refresh
        this.userId = userId
        userEmail = email
        userName = name
        isLoggedIn = true
    }

    fun clearSession() {
        p().edit()
            .remove(KEY_ACCESS_TOKEN)
            .remove(KEY_REFRESH_TOKEN)
            .remove(KEY_USER_ID)
            .remove(KEY_USER_EMAIL)
            .remove(KEY_USER_NAME)
            .putBoolean(KEY_IS_LOGGED_IN, false)
            .apply()
    }
}
