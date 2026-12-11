package com.example.data.model

data class UserSettings(
    val weeklyTargetKm: Double = 25.0,
    val monthlyTargetKm: Double = 100.0,
    val pairedBandAddress: String? = null,
    val pairedBandName: String? = null,
    val autoReconnectBle: Boolean = true,
    val keepScreenOn: Boolean = true,
    val useOnlineMapTiles: Boolean = true,
    val goalNotificationsEnabled: Boolean = true,
    val lastNotifiedWeeklyKey: String = "",
    val lastNotifiedMonthlyKey: String = "",
    val hyperOsTipDismissed: Boolean = false
)

data class DashboardSummary(
    val todayDistanceKm: Double = 0.0,
    val weekDistanceKm: Double = 0.0,
    val monthDistanceKm: Double = 0.0,
    val totalDurationMillis: Long = 0L,
    val avgRunningPaceSecPerKm: Double = 0.0,
    val avgCyclingSpeedKmh: Double = 0.0,
    val avgHeartRateBpm: Int? = null,
    val totalSessions: Int = 0,
    val runningSessions: Int = 0,
    val cyclingSessions: Int = 0
)

data class PersonalRecords(
    val bestRun1KmMillis: Long? = null,
    val bestRun1KmWorkoutId: Long? = null,
    val bestRun5KmMillis: Long? = null,
    val bestRun5KmWorkoutId: Long? = null,
    val bestRun10KmMillis: Long? = null,
    val bestRun10KmWorkoutId: Long? = null,
    val longestRunKm: Double = 0.0,
    val longestRunWorkoutId: Long? = null,
    val fastestRunAvgPaceSecPerKm: Double? = null,
    val longestCycleKm: Double = 0.0,
    val longestCycleWorkoutId: Long? = null,
    val maxCycleSpeedKmh: Double = 0.0,
    val maxCycleSpeedWorkoutId: Long? = null,
    val fastestCycleAvgSpeedKmh: Double = 0.0
)

data class ProgressBucket(
    val label: String,
    val runDistanceKm: Double,
    val cycleDistanceKm: Double
) {
    val totalKm: Double get() = runDistanceKm + cycleDistanceKm
}
