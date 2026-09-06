package com.example.poseexercise.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.poseexercise.data.database.AppRepository
import com.example.poseexercise.data.results.WorkoutResult
import com.example.poseexercise.network.AuthManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * ViewModel for handling workout results per user.
 * @param application The application context.
 */
class ResultViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: AppRepository = AppRepository(application)

    suspend fun insert(result: WorkoutResult) = withContext(Dispatchers.IO) {
        repository.insertResult(result)
    }

    suspend fun getAllResult(userId: String = AuthManager.userId ?: ""): List<WorkoutResult>? =
        repository.getAllResult(userId)

    suspend fun getRecentWorkout(userId: String = AuthManager.userId ?: ""): List<WorkoutResult>? =
        repository.getRecentWorkout(userId)

    suspend fun deleteResultForUser(userId: String = AuthManager.userId ?: "") = withContext(Dispatchers.IO) {
        repository.deleteResultForUser(userId)
    }
}