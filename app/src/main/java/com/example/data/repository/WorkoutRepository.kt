package com.example.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.example.data.local.PreferencesRepository
import com.example.data.local.SportTrackDatabase
import com.example.data.model.DashboardSummary
import com.example.data.model.HeartRateSampleEntity
import com.example.data.model.PersonalRecords
import com.example.data.model.ProgressBucket
import com.example.data.model.SportType
import com.example.data.model.TrackPointEntity
import com.example.data.model.WorkoutEntity
import com.example.data.model.WorkoutWithDetails
import com.example.util.Formatters
import com.example.util.GoalNotificationHelper
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class WorkoutRepository(
    private val context: Context,
    private val database: SportTrackDatabase,
    private val preferencesRepository: PreferencesRepository
) {
    private val workoutDao = database.workoutDao()

    fun observeAllWorkouts(): Flow<List<WorkoutEntity>> = workoutDao.observeAllWorkouts()

    fun observeAllWorkoutsWithDetails(): Flow<List<WorkoutWithDetails>> =
        workoutDao.observeAllWorkoutsWithDetails()

    fun observeWorkoutWithDetails(workoutId: Long): Flow<WorkoutWithDetails?> =
        workoutDao.observeWorkoutWithDetails(workoutId)

    suspend fun saveCompletedWorkout(
        workout: WorkoutEntity,
        trackPoints: List<TrackPointEntity>,
        heartRateSamples: List<HeartRateSampleEntity>
    ): Long {
        val insertedId = database.withTransaction {
            val workoutId = workoutDao.insertWorkout(workout)
            if (trackPoints.isNotEmpty()) {
                workoutDao.insertTrackPoints(trackPoints.map { it.copy(workoutId = workoutId) })
            }
            if (heartRateSamples.isNotEmpty()) {
                workoutDao.insertHeartRateSamples(heartRateSamples.map { it.copy(workoutId = workoutId) })
            }
            workoutId
        }
        checkAndNotifyGoals()
        return insertedId
    }

    suspend fun deleteWorkout(workoutId: Long) {
        workoutDao.deleteWorkoutById(workoutId)
    }

    suspend fun updateWorkoutNotes(workoutId: Long, notes: String) {
        workoutDao.updateWorkoutNotes(workoutId, notes)
    }

    suspend fun checkAndNotifyGoals() {
        val settings = preferencesRepository.getSettingsOnce()
        if (!settings.goalNotificationsEnabled) return

        val workouts = workoutDao.getAllWorkoutsOnce()
        val now = System.currentTimeMillis()
        val weekStart = Formatters.startOfWeekMillis(now)
        val monthStart = Formatters.startOfMonthMillis(now)

        val weekKm = workouts.filter { it.startTimeMillis >= weekStart }.sumOf { it.distanceMeters } / 1000.0
        val monthKm = workouts.filter { it.startTimeMillis >= monthStart }.sumOf { it.distanceMeters } / 1000.0

        val weekKey = Formatters.currentWeekKey(now)
        if (weekKm >= settings.weeklyTargetKm && settings.lastNotifiedWeeklyKey != weekKey) {
            GoalNotificationHelper.sendGoalAchievedNotification(
                context = context,
                isWeekly = true,
                achievedKm = weekKm,
                targetKm = settings.weeklyTargetKm
            )
            preferencesRepository.markWeeklyGoalNotified(weekKey)
        }

        val monthKey = Formatters.currentMonthKey(now)
        if (monthKm >= settings.monthlyTargetKm && settings.lastNotifiedMonthlyKey != monthKey) {
            GoalNotificationHelper.sendGoalAchievedNotification(
                context = context,
                isWeekly = false,
                achievedKm = monthKm,
                targetKm = settings.monthlyTargetKm
            )
            preferencesRepository.markMonthlyGoalNotified(monthKey)
        }
    }

    fun computeDashboardSummary(workouts: List<WorkoutEntity>, nowMillis: Long = System.currentTimeMillis()): DashboardSummary {
        if (workouts.isEmpty()) return DashboardSummary()

        val todayStart = Formatters.startOfTodayMillis(nowMillis)
        val weekStart = Formatters.startOfWeekMillis(nowMillis)
        val monthStart = Formatters.startOfMonthMillis(nowMillis)

        val todayKm = workouts.filter { it.startTimeMillis >= todayStart }.sumOf { it.distanceMeters } / 1000.0
        val weekKm = workouts.filter { it.startTimeMillis >= weekStart }.sumOf { it.distanceMeters } / 1000.0
        val monthKm = workouts.filter { it.startTimeMillis >= monthStart }.sumOf { it.distanceMeters } / 1000.0
        val totalDuration = workouts.sumOf { it.durationMillis }

        val runs = workouts.filter { it.sportType == SportType.RUNNING && it.distanceMeters >= 50.0 && it.durationMillis > 0 }
        val totalRunDistKm = runs.sumOf { it.distanceMeters } / 1000.0
        val totalRunSec = runs.sumOf { it.durationMillis } / 1000.0
        val avgRunPace = if (totalRunDistKm > 0.05) totalRunSec / totalRunDistKm else 0.0

        val cycles = workouts.filter { it.sportType == SportType.CYCLING && it.distanceMeters >= 50.0 && it.durationMillis > 0 }
        val totalCycleDistKm = cycles.sumOf { it.distanceMeters } / 1000.0
        val totalCycleHours = cycles.sumOf { it.durationMillis } / 3_600_000.0
        val avgCycleSpeedKmh = if (totalCycleHours > 0.001) totalCycleDistKm / totalCycleHours else 0.0

        val hrWorkouts = workouts.mapNotNull { it.avgBpm }
        val avgHr = if (hrWorkouts.isNotEmpty()) hrWorkouts.average().toInt() else null

        return DashboardSummary(
            todayDistanceKm = todayKm,
            weekDistanceKm = weekKm,
            monthDistanceKm = monthKm,
            totalDurationMillis = totalDuration,
            avgRunningPaceSecPerKm = avgRunPace,
            avgCyclingSpeedKmh = avgCycleSpeedKmh,
            avgHeartRateBpm = avgHr,
            totalSessions = workouts.size,
            runningSessions = workouts.count { it.sportType == SportType.RUNNING },
            cyclingSessions = workouts.count { it.sportType == SportType.CYCLING }
        )
    }

    fun computePersonalRecords(workoutsWithDetails: List<WorkoutWithDetails>): PersonalRecords {
        var best1Km: Pair<Long, Long>? = null
        var best5Km: Pair<Long, Long>? = null
        var best10Km: Pair<Long, Long>? = null
        var longestRun: Pair<Double, Long>? = null
        var fastestRunPace: Double? = null

        var longestCycle: Pair<Double, Long>? = null
        var maxCycleSpeed: Pair<Double, Long>? = null
        var fastestCycleAvgSpeed = 0.0

        for (item in workoutsWithDetails) {
            val w = item.workout
            val distKm = w.distanceMeters / 1000.0
            when (w.sportType) {
                SportType.RUNNING -> {
                    if (longestRun == null || distKm > longestRun.first) {
                        if (distKm > 0.0) longestRun = distKm to w.id
                    }
                    if (w.avgPaceSecPerKm > 0.0 && w.distanceMeters >= 200.0) {
                        if (fastestRunPace == null || w.avgPaceSecPerKm < fastestRunPace) {
                            fastestRunPace = w.avgPaceSecPerKm
                        }
                    }

                    val split1k = findBestSplitMillis(w, item.trackPoints, 1000.0)
                    if (split1k != null && (best1Km == null || split1k < best1Km.first)) {
                        best1Km = split1k to w.id
                    }
                    val split5k = findBestSplitMillis(w, item.trackPoints, 5000.0)
                    if (split5k != null && (best5Km == null || split5k < best5Km.first)) {
                        best5Km = split5k to w.id
                    }
                    val split10k = findBestSplitMillis(w, item.trackPoints, 10000.0)
                    if (split10k != null && (best10Km == null || split10k < best10Km.first)) {
                        best10Km = split10k to w.id
                    }
                }

                SportType.CYCLING -> {
                    if (longestCycle == null || distKm > longestCycle.first) {
                        if (distKm > 0.0) longestCycle = distKm to w.id
                    }
                    val maxKmh = w.maxSpeedMps * 3.6
                    if (maxKmh > 0.0 && (maxCycleSpeed == null || maxKmh > maxCycleSpeed.first)) {
                        maxCycleSpeed = maxKmh to w.id
                    }
                    val avgKmh = w.avgSpeedMps * 3.6
                    if (avgKmh > fastestCycleAvgSpeed) {
                        fastestCycleAvgSpeed = avgKmh
                    }
                }
            }
        }

        return PersonalRecords(
            bestRun1KmMillis = best1Km?.first,
            bestRun1KmWorkoutId = best1Km?.second,
            bestRun5KmMillis = best5Km?.first,
            bestRun5KmWorkoutId = best5Km?.second,
            bestRun10KmMillis = best10Km?.first,
            bestRun10KmWorkoutId = best10Km?.second,
            longestRunKm = longestRun?.first ?: 0.0,
            longestRunWorkoutId = longestRun?.second,
            fastestRunAvgPaceSecPerKm = fastestRunPace,
            longestCycleKm = longestCycle?.first ?: 0.0,
            longestCycleWorkoutId = longestCycle?.second,
            maxCycleSpeedKmh = maxCycleSpeed?.first ?: 0.0,
            maxCycleSpeedWorkoutId = maxCycleSpeed?.second,
            fastestCycleAvgSpeedKmh = fastestCycleAvgSpeed
        )
    }

    private fun findBestSplitMillis(
        workout: WorkoutEntity,
        points: List<TrackPointEntity>,
        targetMeters: Double
    ): Long? {
        if (workout.distanceMeters < targetMeters) return null
        if (points.size < 2) {
            return (workout.durationMillis * (targetMeters / workout.distanceMeters)).toLong()
        }

        val sorted = points.sortedBy { it.timestampMillis }
        var left = 0
        var bestMillis: Long? = null

        for (right in 1 until sorted.size) {
            while (left < right &&
                (sorted[right].cumulativeDistanceMeters - sorted[left].cumulativeDistanceMeters) >= targetMeters
            ) {
                val spanDist = sorted[right].cumulativeDistanceMeters - sorted[left].cumulativeDistanceMeters
                val spanTime = (sorted[right].timestampMillis - sorted[left].timestampMillis).coerceAtLeast(1L)
                val normalized = (spanTime * (targetMeters / spanDist)).toLong()
                if (normalized > 0L && (bestMillis == null || normalized < bestMillis)) {
                    bestMillis = normalized
                }
                left++
            }
        }
        return bestMillis ?: (workout.durationMillis * (targetMeters / workout.distanceMeters)).toLong()
    }

    fun computeDailyBuckets(workouts: List<WorkoutEntity>, days: Int = 7): List<ProgressBucket> {
        val locale = Locale("id", "ID")
        val labelFormat = SimpleDateFormat("EEE", locale)
        val result = mutableListOf<ProgressBucket>()
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, -(days - 1))
        }

        repeat(days) {
            val dayStart = cal.timeInMillis
            cal.add(Calendar.DAY_OF_YEAR, 1)
            val dayEnd = cal.timeInMillis

            val inDay = workouts.filter { it.startTimeMillis in dayStart until dayEnd }
            val runKm = inDay.filter { it.sportType == SportType.RUNNING }.sumOf { it.distanceMeters } / 1000.0
            val cycleKm = inDay.filter { it.sportType == SportType.CYCLING }.sumOf { it.distanceMeters } / 1000.0
            result.add(
                ProgressBucket(
                    label = labelFormat.format(Date(dayStart)).take(3),
                    runDistanceKm = runKm,
                    cycleDistanceKm = cycleKm
                )
            )
        }
        return result
    }

    fun computeWeeklyBuckets(workouts: List<WorkoutEntity>, weeks: Int = 6): List<ProgressBucket> {
        val result = mutableListOf<ProgressBucket>()
        val currentWeekStart = Formatters.startOfWeekMillis()
        val cal = Calendar.getInstance().apply {
            timeInMillis = currentWeekStart
            add(Calendar.WEEK_OF_YEAR, -(weeks - 1))
        }
        val fmt = SimpleDateFormat("dd/MM", Locale.US)

        repeat(weeks) {
            val start = cal.timeInMillis
            cal.add(Calendar.WEEK_OF_YEAR, 1)
            val end = cal.timeInMillis

            val inWeek = workouts.filter { it.startTimeMillis in start until end }
            val runKm = inWeek.filter { it.sportType == SportType.RUNNING }.sumOf { it.distanceMeters } / 1000.0
            val cycleKm = inWeek.filter { it.sportType == SportType.CYCLING }.sumOf { it.distanceMeters } / 1000.0
            result.add(
                ProgressBucket(
                    label = fmt.format(Date(start)),
                    runDistanceKm = runKm,
                    cycleDistanceKm = cycleKm
                )
            )
        }
        return result
    }

    fun computeMonthlyBuckets(workouts: List<WorkoutEntity>, months: Int = 6): List<ProgressBucket> {
        val locale = Locale("id", "ID")
        val fmt = SimpleDateFormat("MMM", locale)
        val result = mutableListOf<ProgressBucket>()
        val currentMonthStart = Formatters.startOfMonthMillis()
        val cal = Calendar.getInstance().apply {
            timeInMillis = currentMonthStart
            add(Calendar.MONTH, -(months - 1))
        }

        repeat(months) {
            val start = cal.timeInMillis
            cal.add(Calendar.MONTH, 1)
            val end = cal.timeInMillis

            val inMonth = workouts.filter { it.startTimeMillis in start until end }
            val runKm = inMonth.filter { it.sportType == SportType.RUNNING }.sumOf { it.distanceMeters } / 1000.0
            val cycleKm = inMonth.filter { it.sportType == SportType.CYCLING }.sumOf { it.distanceMeters } / 1000.0
            result.add(
                ProgressBucket(
                    label = fmt.format(Date(start)),
                    runDistanceKm = runKm,
                    cycleDistanceKm = cycleKm
                )
            )
        }
        return result
    }
}
