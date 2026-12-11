package com.example.service

import android.content.Context
import android.content.Intent
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import com.example.ble.BleConnectionStatus
import com.example.ble.BleHeartRateManager
import com.example.data.model.HeartRateSampleEntity
import com.example.data.model.SportType
import com.example.data.model.TrackPointEntity
import com.example.data.model.WorkoutEntity
import com.example.data.repository.WorkoutRepository
import com.example.util.Formatters
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class TrackingStatus {
    IDLE,
    ACTIVE,
    PAUSED
}

sealed class GpsSignalState {
    data object Idle : GpsSignalState()
    data object Searching : GpsSignalState()
    data class Locked(val accuracyMeters: Float) : GpsSignalState()
    data class Unavailable(val reason: String) : GpsSignalState()
}

data class LiveTrackingState(
    val status: TrackingStatus = TrackingStatus.IDLE,
    val sportType: SportType = SportType.RUNNING,
    val startTimeMillis: Long = 0L,
    val elapsedMillis: Long = 0L,
    val distanceMeters: Double = 0.0,
    val currentSpeedMps: Float = 0f,
    val avgSpeedMps: Double = 0.0,
    val maxSpeedMps: Double = 0.0,
    val currentPaceSecPerKm: Double = 0.0,
    val avgPaceSecPerKm: Double = 0.0,
    val bestPaceSecPerKm: Double = 0.0,
    val currentBpm: Int? = null,
    val avgBpm: Int? = null,
    val maxBpm: Int? = null,
    val minBpm: Int? = null,
    val gpsState: GpsSignalState = GpsSignalState.Idle,
    val trackPoints: List<TrackPointEntity> = emptyList(),
    val heartRateSamples: List<HeartRateSampleEntity> = emptyList(),
    val lastLocation: TrackPointEntity? = null,
    val errorMessage: String? = null
)

class TrackingSessionManager(
    private val context: Context,
    private val workoutRepository: WorkoutRepository,
    private val bleHeartRateManager: BleHeartRateManager
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(LiveTrackingState())
    val state: StateFlow<LiveTrackingState> = _state.asStateFlow()

    private var timerJob: Job? = null
    private var hrObserverJob: Job? = null
    private var lastTickMillis: Long = 0L
    private var lastValidLocation: Location? = null
    private var lastSampledHrMillis: Long = 0L

    fun startWorkout(sportType: SportType) {
        if (_state.value.status != TrackingStatus.IDLE) return

        val now = System.currentTimeMillis()
        lastValidLocation = null
        lastTickMillis = now
        lastSampledHrMillis = 0L

        val gpsEnabled = isGpsProviderEnabled()
        _state.value = LiveTrackingState(
            status = TrackingStatus.ACTIVE,
            sportType = sportType,
            startTimeMillis = now,
            gpsState = if (gpsEnabled) GpsSignalState.Searching else GpsSignalState.Unavailable(
                "GPS perangkat nonaktif. Aktifkan Lokasi di pengaturan cepat POCO X6 Pro."
            )
        )

        startTimer()
        startObservingHeartRate()
        bleHeartRateManager.tryReconnectSavedDevice()

        val intent = Intent(context, SportTrackingService::class.java).apply {
            action = SportTrackingService.ACTION_START
        }
        ContextCompat.startForegroundService(context, intent)
    }

    fun pauseWorkout() {
        if (_state.value.status != TrackingStatus.ACTIVE) return
        timerJob?.cancel()
        _state.update {
            it.copy(
                status = TrackingStatus.PAUSED,
                currentSpeedMps = 0f,
                currentPaceSecPerKm = 0.0
            )
        }
        notifyServiceUpdate()
    }

    fun resumeWorkout() {
        if (_state.value.status != TrackingStatus.PAUSED) return
        lastTickMillis = System.currentTimeMillis()
        lastValidLocation = null // avoid connecting jump across pause gap
        _state.update { it.copy(status = TrackingStatus.ACTIVE) }
        startTimer()
        notifyServiceUpdate()
    }

    suspend fun stopAndSaveWorkout(notes: String = ""): Long? {
        val snapshot = _state.value
        if (snapshot.status == TrackingStatus.IDLE) return null

        stopInternal()

        // Only discard empty sub-3-second clicks with zero movement and zero HR
        if (snapshot.elapsedMillis < 2000L && snapshot.distanceMeters < 1.0 && snapshot.heartRateSamples.isEmpty()) {
            resetState()
            return null
        }

        val endTime = System.currentTimeMillis()
        val durationSec = (snapshot.elapsedMillis / 1000.0).coerceAtLeast(1.0)
        val avgSpeed = snapshot.distanceMeters / durationSec
        val avgPace = if (snapshot.distanceMeters >= 20.0) {
            durationSec / (snapshot.distanceMeters / 1000.0)
        } else {
            0.0
        }

        val connectedBandName = (bleHeartRateManager.state.value.status as? BleConnectionStatus.Connected)?.deviceName
        val calories = estimateCalories(
            sportType = snapshot.sportType,
            durationMillis = snapshot.elapsedMillis,
            distanceMeters = snapshot.distanceMeters,
            avgBpm = snapshot.avgBpm
        )

        val workout = WorkoutEntity(
            sportType = snapshot.sportType,
            startTimeMillis = snapshot.startTimeMillis,
            endTimeMillis = endTime,
            durationMillis = snapshot.elapsedMillis,
            distanceMeters = snapshot.distanceMeters,
            avgSpeedMps = avgSpeed,
            maxSpeedMps = snapshot.maxSpeedMps,
            avgPaceSecPerKm = avgPace,
            bestPaceSecPerKm = snapshot.bestPaceSecPerKm,
            avgBpm = snapshot.avgBpm,
            maxBpm = snapshot.maxBpm,
            minBpm = snapshot.minBpm,
            hrDeviceName = connectedBandName,
            notes = notes,
            caloriesEstimate = calories
        )

        val savedId = workoutRepository.saveCompletedWorkout(
            workout = workout,
            trackPoints = snapshot.trackPoints,
            heartRateSamples = snapshot.heartRateSamples
        )
        resetState()
        return savedId
    }

    fun discardWorkout() {
        stopInternal()
        resetState()
    }

    private fun stopInternal() {
        timerJob?.cancel()
        timerJob = null
        hrObserverJob?.cancel()
        hrObserverJob = null
        val intent = Intent(context, SportTrackingService::class.java).apply {
            action = SportTrackingService.ACTION_STOP
        }
        runCatching { context.startService(intent) }
    }

    private fun resetState() {
        lastValidLocation = null
        _state.value = LiveTrackingState()
    }

    private fun notifyServiceUpdate() {
        val intent = Intent(context, SportTrackingService::class.java).apply {
            action = SportTrackingService.ACTION_UPDATE_NOTIFICATION
        }
        runCatching { context.startService(intent) }
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = scope.launch {
            while (true) {
                delay(1000L)
                val now = System.currentTimeMillis()
                val delta = (now - lastTickMillis).coerceIn(0L, 5000L)
                lastTickMillis = now
                _state.update { current ->
                    if (current.status != TrackingStatus.ACTIVE) return@update current
                    val newElapsed = current.elapsedMillis + delta
                    val durationSec = (newElapsed / 1000.0).coerceAtLeast(1.0)
                    val avgSpeed = current.distanceMeters / durationSec
                    val avgPace = if (current.distanceMeters >= 20.0) {
                        durationSec / (current.distanceMeters / 1000.0)
                    } else {
                        0.0
                    }
                    current.copy(
                        elapsedMillis = newElapsed,
                        avgSpeedMps = avgSpeed,
                        avgPaceSecPerKm = avgPace
                    )
                }
            }
        }
    }

    private fun startObservingHeartRate() {
        hrObserverJob?.cancel()
        hrObserverJob = scope.launch {
            bleHeartRateManager.liveHeartRateSamples.collect { sample ->
                if (sample == null) return@collect
                val st = _state.value
                if (st.status != TrackingStatus.ACTIVE) return@collect
                if (sample.timestampMillis <= lastSampledHrMillis) return@collect
                lastSampledHrMillis = sample.timestampMillis

                _state.update { current ->
                    val updatedList = current.heartRateSamples + sample
                    val avg = updatedList.map { it.bpm }.average().toInt()
                    val max = updatedList.maxOf { it.bpm }
                    val min = updatedList.minOf { it.bpm }
                    current.copy(
                        currentBpm = sample.bpm,
                        avgBpm = avg,
                        maxBpm = max,
                        minBpm = min,
                        heartRateSamples = updatedList
                    )
                }
            }
        }
    }

    fun onNewLocation(location: Location) {
        val current = _state.value
        if (current.status != TrackingStatus.ACTIVE) return

        // Filter noisy indoor / low-accuracy fixes
        if (location.hasAccuracy() && location.accuracy > 35f) {
            _state.update {
                it.copy(gpsState = GpsSignalState.Searching)
            }
            return
        }

        val maxRealisticSpeedMps = if (current.sportType == SportType.RUNNING) 12.5f else 35.0f
        val prev = lastValidLocation
        var deltaMeters = 0.0
        var derivedSpeedMps = if (location.hasSpeed()) location.speed else 0f

        if (prev != null) {
            val dist = Formatters.haversineDistanceMeters(
                prev.latitude,
                prev.longitude,
                location.latitude,
                location.longitude
            )
            val dtSec = ((location.time - prev.time) / 1000.0).coerceAtLeast(0.5)
            val impliedSpeed = (dist / dtSec).toFloat()

            // Reject impossible GPS teleport spikes
            if (impliedSpeed > maxRealisticSpeedMps && dist > 30f) {
                return
            }
            // Ignore stationary GPS drift < 1.5m unless clearly moving
            if (dist >= 1.5f || (location.hasSpeed() && location.speed >= 0.5f)) {
                deltaMeters = dist.toDouble()
                if (!location.hasSpeed() || derivedSpeedMps <= 0f) {
                    derivedSpeedMps = impliedSpeed
                }
            } else {
                derivedSpeedMps = 0f
            }
        }

        lastValidLocation = location
        val newDistance = current.distanceMeters + deltaMeters
        val speedMps = derivedSpeedMps.coerceIn(0f, maxRealisticSpeedMps)
        val paceSecPerKm = if (speedMps > 0.35f) 1000.0 / speedMps else 0.0

        val newPoint = TrackPointEntity(
            workoutId = 0L,
            timestampMillis = System.currentTimeMillis(),
            latitude = location.latitude,
            longitude = location.longitude,
            altitudeMeters = if (location.hasAltitude()) location.altitude else 0.0,
            speedMps = speedMps,
            accuracyMeters = if (location.hasAccuracy()) location.accuracy else 0f,
            cumulativeDistanceMeters = newDistance
        )

        _state.update { stateNow ->
            val durationSec = (stateNow.elapsedMillis / 1000.0).coerceAtLeast(1.0)
            val avgSpeed = newDistance / durationSec
            val avgPace = if (newDistance >= 20.0) durationSec / (newDistance / 1000.0) else 0.0
            val bestPace = when {
                paceSecPerKm <= 0.0 || newDistance < 50.0 -> stateNow.bestPaceSecPerKm
                stateNow.bestPaceSecPerKm <= 0.0 -> paceSecPerKm
                else -> minOf(stateNow.bestPaceSecPerKm, paceSecPerKm)
            }
            stateNow.copy(
                distanceMeters = newDistance,
                currentSpeedMps = speedMps,
                avgSpeedMps = avgSpeed,
                maxSpeedMps = maxOf(stateNow.maxSpeedMps, speedMps.toDouble()),
                currentPaceSecPerKm = paceSecPerKm,
                avgPaceSecPerKm = avgPace,
                bestPaceSecPerKm = bestPace,
                gpsState = GpsSignalState.Locked(location.accuracy),
                trackPoints = stateNow.trackPoints + newPoint,
                lastLocation = newPoint,
                errorMessage = null
            )
        }
    }

    fun onGpsAvailabilityChanged(available: Boolean) {
        if (_state.value.status == TrackingStatus.IDLE) return
        if (!available && !isGpsProviderEnabled()) {
            _state.update {
                it.copy(
                    gpsState = GpsSignalState.Unavailable(
                        "Sinyal GPS tidak tersedia. Pastikan Lokasi aktif dan berada di area terbuka."
                    )
                )
            }
        }
    }

    fun onGpsError(message: String) {
        _state.update {
            it.copy(
                gpsState = GpsSignalState.Unavailable(message),
                errorMessage = message
            )
        }
    }

    private fun isGpsProviderEnabled(): Boolean {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return false
        return runCatching {
            lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        }.getOrDefault(false)
    }

    private fun estimateCalories(
        sportType: SportType,
        durationMillis: Long,
        distanceMeters: Double,
        avgBpm: Int?
    ): Int {
        val hours = durationMillis / 3_600_000.0
        val km = distanceMeters / 1000.0
        val met = when (sportType) {
            SportType.RUNNING -> if (avgBpm != null && avgBpm > 155) 11.0 else 9.5
            SportType.CYCLING -> if (avgBpm != null && avgBpm > 145) 9.0 else 7.5
        }
        val byTime = (met * 70.0 * hours).toInt()
        val byDist = if (sportType == SportType.RUNNING) (km * 65).toInt() else (km * 30).toInt()
        return maxOf(byTime, byDist)
    }
}
