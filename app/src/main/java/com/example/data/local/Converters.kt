package com.example.data.local

import androidx.room.TypeConverter
import com.example.data.model.SportType

class Converters {
    @TypeConverter
    fun fromSportType(value: SportType): String = value.name

    @TypeConverter
    fun toSportType(value: String): SportType =
        runCatching { SportType.valueOf(value) }.getOrDefault(SportType.RUNNING)
}
