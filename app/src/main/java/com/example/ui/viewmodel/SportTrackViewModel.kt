package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.SportTrackApp
import com.example.ble.BleHeartRateUiState
import com.example.data.model.DashboardSummary
import com.example.data.model.PersonalRecords
import com.example.data.model.ProgressBucket
import com.example.data.model.SportType
import com.example.data.model.UserSettings
import com.example.data.model.WorkoutEntity
import com.example.data.model.WorkoutWithDetails
import com.example.service.LiveTrackingState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SportTrackViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as SportTrackApp
    private val workoutRepo = app.workoutRepository
    private val prefsRepo = app.preferencesRepository
    private val bleManager = app.bleHeartRateManager
    private val trackingManager = app.trackingSessionManager

    val workouts: StateFlow<List<WorkoutEntity>> = workoutRepo.observeAllWorkouts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val workoutsWithDetails: StateFlow<List<WorkoutWithDetails>> = workoutRepo.observeAllWorkoutsWithDetails()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<UserSettings> = prefsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettings())

    val dashboardSummary: StateFlow<DashboardSummary> = workouts
        .map { workoutRepo.computeDashboardSummary(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardSummary())

    val personalRecords: StateFlow<PersonalRecords> = workoutsWithDetails
        .map { workoutRepo.computePersonalRecords(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PersonalRecords())

    val dailyBuckets: StateFlow<List<ProgressBucket>> = workouts
        .map { workoutRepo.computeDailyBuckets(it, 7) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val weeklyBuckets: StateFlow<List<ProgressBucket>> = workouts
        .map { workoutRepo.computeWeeklyBuckets(it, 6) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val monthlyBuckets: StateFlow<List<ProgressBucket>> = workouts
        .map { workoutRepo.computeMonthlyBuckets(it, 6) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val liveTracking: StateFlow<LiveTrackingState> = trackingManager.state
    val bleState: StateFlow<BleHeartRateUiState> = bleManager.state

    private val _isOnline = MutableStateFlow(checkCurrentNetwork())
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val connectivityManager =
        app.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            _isOnline.value = true
        }

        override fun onLost(network: Network) {
            _isOnline.value = checkCurrentNetwork()
        }
    }

    init {
        runCatching {
            val req = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            connectivityManager?.registerNetworkCallback(req, networkCallback)
        }
    }

    override fun onCleared() {
        runCatching { connectivityManager?.unregisterNetworkCallback(networkCallback) }
        super.onCleared()
    }

    private fun checkCurrentNetwork(): Boolean {
        val cm = app.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val active = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(active) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun observeWorkoutDetail(workoutId: Long): Flow<WorkoutWithDetails?> =
        workoutRepo.observeWorkoutWithDetails(workoutId)

    // Tracking controls
    fun startWorkout(sportType: SportType) {
        trackingManager.startWorkout(sportType)
    }

    fun pauseWorkout() {
        trackingManager.pauseWorkout()
    }

    fun resumeWorkout() {
        trackingManager.resumeWorkout()
    }

    fun stopAndSaveWorkout(notes: String = "", onSaved: (Long?) -> Unit = {}) {
        viewModelScope.launch {
            val savedId = trackingManager.stopAndSaveWorkout(notes)
            onSaved(savedId)
        }
    }

    fun discardWorkout() {
        trackingManager.discardWorkout()
    }

    fun deleteWorkout(workoutId: Long) {
        viewModelScope.launch {
            workoutRepo.deleteWorkout(workoutId)
        }
    }

    fun updateWorkoutNotes(workoutId: Long, notes: String) {
        viewModelScope.launch {
            workoutRepo.updateWorkoutNotes(workoutId, notes)
        }
    }

    // BLE Controls
    fun refreshBleEnvironment() {
        bleManager.refreshEnvironmentState()
    }

    fun startBleScan() {
        bleManager.startScan()
    }

    fun stopBleScan() {
        bleManager.stopScan()
    }

    fun connectBleDevice(address: String, name: String) {
        bleManager.connectToDevice(address, name)
    }

    fun reconnectSavedBand() {
        bleManager.tryReconnectSavedDevice()
    }

    fun disconnectBle(clearSaved: Boolean = false) {
        bleManager.disconnect(clearSaved)
    }

    // Settings & Goals
    fun updateTargets(weeklyKm: Double, monthlyKm: Double) {
        viewModelScope.launch {
            prefsRepo.updateTargets(weeklyKm, monthlyKm)
            workoutRepo.checkAndNotifyGoals()
        }
    }

    fun setAutoReconnectBle(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setAutoReconnectBle(enabled) }
    }

    fun setKeepScreenOn(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setKeepScreenOn(enabled) }
    }

    fun setUseOnlineMapTiles(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setUseOnlineMapTiles(enabled) }
    }

    fun setGoalNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setGoalNotificationsEnabled(enabled) }
    }

    fun dismissHyperOsTip() {
        viewModelScope.launch { prefsRepo.setHyperOsTipDismissed(true) }
    }
}
