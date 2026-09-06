package com.example.poseexercise.data.results

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface WorkoutResultDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: WorkoutResult)

    @Query("SELECT * FROM workout_results WHERE userId = :userId ORDER BY timestamp DESC")
    suspend fun getAllForUser(userId: String): List<WorkoutResult>

    @Query("SELECT * FROM workout_results ORDER BY timestamp DESC")
    suspend fun getAll(): List<WorkoutResult>

    @Query("SELECT * FROM workout_results WHERE userId = :userId ORDER BY timestamp DESC LIMIT 10")
    suspend fun getRecentWorkoutForUser(userId: String): List<WorkoutResult>

    @Query("SELECT * FROM workout_results ORDER BY timestamp DESC LIMIT 10")
    suspend fun getRecentWorkout(): List<WorkoutResult>

    @Query("DELETE FROM workout_results WHERE userId = :userId")
    suspend fun deleteForUser(userId: String)
}