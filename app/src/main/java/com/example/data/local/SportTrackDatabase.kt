package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.data.model.HeartRateSampleEntity
import com.example.data.model.TrackPointEntity
import com.example.data.model.WorkoutEntity

@Database(
    entities = [
        WorkoutEntity::class,
        TrackPointEntity::class,
        HeartRateSampleEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class SportTrackDatabase : RoomDatabase() {
    abstract fun workoutDao(): WorkoutDao

    companion object {
        @Volatile
        private var INSTANCE: SportTrackDatabase? = null

        fun getInstance(context: Context): SportTrackDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SportTrackDatabase::class.java,
                    "sporttrack_hr.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
