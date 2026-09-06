package com.example.poseexercise.util

import android.app.Application
import com.example.poseexercise.network.AuthManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MyApplication : Application() {
    companion object {
        private lateinit var instance: MyApplication

        fun getInstance(): MyApplication {
            return instance
        }
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
        AuthManager.init(this)
        com.example.poseexercise.data.plan.Constants.preloadExerciseImages(this)
        cleanLegacyDatabase()
    }

    private fun cleanLegacyDatabase() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                com.example.poseexercise.data.database.AppDatabase.getDatabase(this@MyApplication)
                    .planDao().deleteAllPlans()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}
