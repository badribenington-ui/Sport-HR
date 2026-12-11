package com.example.data.model

import androidx.room.Embedded
import androidx.room.Relation

data class WorkoutWithDetails(
    @Embedded val workout: WorkoutEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "workoutId"
    )
    val trackPoints: List<TrackPointEntity>,
    @Relation(
        parentColumn = "id",
        entityColumn = "workoutId"
    )
    val heartRateSamples: List<HeartRateSampleEntity>
)
