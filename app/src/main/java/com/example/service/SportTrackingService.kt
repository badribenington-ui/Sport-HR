package com.example.service

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.SportTrackApp
import com.example.data.model.SportType
import com.example.util.Formatters
import com.example.util.GoalNotificationHelper
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationAvailability
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class SportTrackingService : Service() {

    companion object {
        const val ACTION_START = "id.sporttrack.hr.ACTION_START_TRACKING"
        const val ACTION_STOP = "id.sporttrack.hr.ACTION_STOP_TRACKING"
        const val ACTION_UPDATE_NOTIFICATION = "id.sporttrack.hr.ACTION_UPDATE_NOTIFICATION"
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var sessionManager: TrackingSessionManager
    private var wakeLock: PowerManager.WakeLock? = null
    private var stateCollectorJob: Job? = null
    private var locationUpdatesStarted = false

    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            result.locations.forEach { location ->
                sessionManager.onNewLocation(location)
            }
        }

        override fun onLocationAvailability(availability: LocationAvailability) {
            sessionManager.onGpsAvailabilityChanged(availability.isLocationAvailable)
        }
    }

    override fun onCreate() {
        super.onCreate()
        val app = application as SportTrackApp
        sessionManager = app.trackingSessionManager
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        GoalNotificationHelper.ensureChannels(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopTrackingAndService()
                return START_NOT_STICKY
            }

            ACTION_UPDATE_NOTIFICATION -> {
                updateNotification(sessionManager.state.value)
            }

            ACTION_START, null -> {
                startInForeground()
                acquireWakeLock()
                startLocationUpdatesIfPermitted()
                observeLiveStateForNotification()
            }
        }
        return START_STICKY
    }

    private fun startInForeground() {
        val notification = buildTrackingNotification(sessionManager.state.value)
        val fgType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            var type = ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
            val hasBtConnect = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
            if (hasBtConnect) {
                type = type or ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
            }
            type
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
        } else {
            0
        }

        try {
            ServiceCompat.startForeground(
                this,
                GoalNotificationHelper.TRACKING_NOTIFICATION_ID,
                notification,
                fgType
            )
        } catch (se: SecurityException) {
            sessionManager.onGpsError("Izin Foreground Service / Lokasi ditolak: ${se.message}")
            stopSelf()
        }
    }

    @SuppressLint("MissingPermission")
    private fun startLocationUpdatesIfPermitted() {
        if (locationUpdatesStarted) return
        val hasFine = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasFine && !hasCoarse) {
            sessionManager.onGpsError("Izin lokasi GPS belum diberikan. Aktifkan izin lokasi di Pengaturan.")
            return
        }

        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 2000L)
            .setMinUpdateIntervalMillis(1000L)
            .setMinUpdateDistanceMeters(1.5f)
            .setWaitForAccurateLocation(false)
            .build()

        runCatching {
            fusedLocationClient.requestLocationUpdates(
                request,
                locationCallback,
                Looper.getMainLooper()
            )
            locationUpdatesStarted = true
        }.onFailure { err ->
            sessionManager.onGpsError("Gagal memulai GPS: ${err.message}")
        }
    }

    private fun observeLiveStateForNotification() {
        if (stateCollectorJob != null) return
        stateCollectorJob = serviceScope.launch {
            var lastSecond = -1L
            sessionManager.state.collectLatest { st ->
                val sec = st.elapsedMillis / 1000L
                if (sec != lastSecond || st.status != TrackingStatus.ACTIVE) {
                    lastSecond = sec
                    updateNotification(st)
                }
            }
        }
    }

    private fun updateNotification(state: LiveTrackingState) {
        if (!GoalNotificationHelper.hasNotificationPermission(this)) return
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        manager.notify(
            GoalNotificationHelper.TRACKING_NOTIFICATION_ID,
            buildTrackingNotification(state)
        )
    }

    private fun buildTrackingNotification(state: LiveTrackingState): android.app.Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            101,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val sportTitle = if (state.sportType == SportType.RUNNING) "Lari" else "Bersepeda"
        val statusSuffix = if (state.status == TrackingStatus.PAUSED) " (Dijeda)" else ""
        val metricPart = if (state.sportType == SportType.RUNNING) {
            "Pace ${Formatters.formatPace(state.avgPaceSecPerKm)}"
        } else {
            Formatters.formatSpeedKmh(state.currentSpeedMps.toDouble())
        }
        val hrPart = state.currentBpm?.let { " • $it BPM" } ?: ""
        val content = "${Formatters.formatDuration(state.elapsedMillis)} • ${Formatters.formatDistanceKm(state.distanceMeters)} • $metricPart$hrPart"

        return NotificationCompat.Builder(this, GoalNotificationHelper.TRACKING_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setContentTitle("SportTrack HR: $sportTitle$statusSuffix")
            .setContentText(content)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_WORKOUT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(pendingIntent)
            .build()
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "SportTrackHR::TrackingWakeLock").apply {
            acquire(6 * 60 * 60 * 1000L)
        }
    }

    private fun releaseWakeLock() {
        runCatching {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        }
        wakeLock = null
    }

    private fun stopTrackingAndService() {
        if (locationUpdatesStarted) {
            runCatching { fusedLocationClient.removeLocationUpdates(locationCallback) }
            locationUpdatesStarted = false
        }
        stateCollectorJob?.cancel()
        stateCollectorJob = null
        releaseWakeLock()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        if (locationUpdatesStarted) {
            runCatching { fusedLocationClient.removeLocationUpdates(locationCallback) }
        }
        releaseWakeLock()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
