package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.data.model.HeartRateSampleEntity
import com.example.data.model.TrackPointEntity
import com.example.data.model.WorkoutEntity
import com.example.data.model.WorkoutWithDetails
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutDao {

    @Query("SELECT * FROM workouts ORDER BY startTimeMillis DESC")
    fun observeAllWorkouts(): Flow<List<WorkoutEntity>>

    @Transaction
    @Query("SELECT * FROM workouts ORDER BY startTimeMillis DESC")
    fun observeAllWorkoutsWithDetails(): Flow<List<WorkoutWithDetails>>

    @Transaction
    @Query("SELECT * FROM workouts WHERE id = :workoutId LIMIT 1")
    fun observeWorkoutWithDetails(workoutId: Long): Flow<WorkoutWithDetails?>

    @Transaction
    @Query("SELECT * FROM workouts WHERE id = :workoutId LIMIT 1")
    suspend fun getWorkoutWithDetailsOnce(workoutId: Long): WorkoutWithDetails?

    @Query("SELECT * FROM workouts ORDER BY startTimeMillis DESC")
    suspend fun getAllWorkoutsOnce(): List<WorkoutEntity>

    @Query("SELECT * FROM track_points WHERE workoutId = :workoutId ORDER BY timestampMillis ASC")
    suspend fun getTrackPointsForWorkout(workoutId: Long): List<TrackPointEntity>

    @Query("SELECT * FROM heart_rate_samples WHERE workoutId = :workoutId ORDER BY timestampMillis ASC")
    suspend fun getHeartRateSamplesForWorkout(workoutId: Long): List<HeartRateSampleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkout(workout: WorkoutEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrackPoints(points: List<TrackPointEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHeartRateSamples(samples: List<HeartRateSampleEntity>)

    @Query("DELETE FROM workouts WHERE id = :workoutId")
    suspend fun deleteWorkoutById(workoutId: Long)

    @Query("UPDATE workouts SET notes = :notes WHERE id = :workoutId")
    suspend fun updateWorkoutNotes(workoutId: Long, notes: String)
}
