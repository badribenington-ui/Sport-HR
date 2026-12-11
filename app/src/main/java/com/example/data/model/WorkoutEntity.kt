package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "workouts")
data class WorkoutEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val sportType: SportType,
    val startTimeMillis: Long,
    val endTimeMillis: Long,
    val durationMillis: Long,
    val distanceMeters: Double,
    val avgSpeedMps: Double,
    val maxSpeedMps: Double,
    val avgPaceSecPerKm: Double,
    val bestPaceSecPerKm: Double,
    val avgBpm: Int?,
    val maxBpm: Int?,
    val minBpm: Int?,
    val hrDeviceName: String?,
    val notes: String = "",
    val caloriesEstimate: Int = 0
)
