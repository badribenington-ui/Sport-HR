package com.example

import android.app.Application
import com.example.ble.BleHeartRateManager
import com.example.data.local.PreferencesRepository
import com.example.data.local.SportTrackDatabase
import com.example.data.repository.WorkoutRepository
import com.example.service.TrackingSessionManager
import com.example.util.GoalNotificationHelper
import com.example.worker.GoalCheckWorker
import org.osmdroid.config.Configuration
import java.io.File

class SportTrackApp : Application() {
    lateinit var database: SportTrackDatabase
        private set
    lateinit var preferencesRepository: PreferencesRepository
        private set
    lateinit var workoutRepository: WorkoutRepository
        private set
    lateinit var bleHeartRateManager: BleHeartRateManager
        private set
    lateinit var trackingSessionManager: TrackingSessionManager
        private set

    override fun onCreate() {
        super.onCreate()
        database = SportTrackDatabase.getInstance(this)
        preferencesRepository = PreferencesRepository(this)
        workoutRepository = WorkoutRepository(this, database, preferencesRepository)
        bleHeartRateManager = BleHeartRateManager(this, preferencesRepository)
        trackingSessionManager = TrackingSessionManager(this, workoutRepository, bleHeartRateManager)

        GoalNotificationHelper.ensureChannels(this)
        GoalCheckWorker.schedule(this)

        // Configure osmdroid using app-private cache directories (no storage permission needed on Android 16)
        val osmConfig = Configuration.getInstance()
        osmConfig.userAgentValue = packageName
        osmConfig.osmdroidBasePath = File(cacheDir, "osmdroid").apply { mkdirs() }
        osmConfig.osmdroidTileCache = File(cacheDir, "osmdroid/tiles").apply { mkdirs() }
    }
}
