package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "sporttrack_settings")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val WEEKLY_TARGET_KM = doublePreferencesKey("weekly_target_km")
        val MONTHLY_TARGET_KM = doublePreferencesKey("monthly_target_km")
        val PAIRED_BAND_ADDRESS = stringPreferencesKey("paired_band_address")
        val PAIRED_BAND_NAME = stringPreferencesKey("paired_band_name")
        val AUTO_RECONNECT_BLE = booleanPreferencesKey("auto_reconnect_ble")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val USE_ONLINE_MAP_TILES = booleanPreferencesKey("use_online_map_tiles")
        val GOAL_NOTIFICATIONS_ENABLED = booleanPreferencesKey("goal_notifications_enabled")
        val LAST_NOTIFIED_WEEKLY_KEY = stringPreferencesKey("last_notified_weekly_key")
        val LAST_NOTIFIED_MONTHLY_KEY = stringPreferencesKey("last_notified_monthly_key")
        val HYPEROS_TIP_DISMISSED = booleanPreferencesKey("hyperos_tip_dismissed")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            weeklyTargetKm = prefs[Keys.WEEKLY_TARGET_KM] ?: 25.0,
            monthlyTargetKm = prefs[Keys.MONTHLY_TARGET_KM] ?: 100.0,
            pairedBandAddress = prefs[Keys.PAIRED_BAND_ADDRESS]?.takeIf { it.isNotBlank() },
            pairedBandName = prefs[Keys.PAIRED_BAND_NAME]?.takeIf { it.isNotBlank() },
            autoReconnectBle = prefs[Keys.AUTO_RECONNECT_BLE] ?: true,
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: true,
            useOnlineMapTiles = prefs[Keys.USE_ONLINE_MAP_TILES] ?: true,
            goalNotificationsEnabled = prefs[Keys.GOAL_NOTIFICATIONS_ENABLED] ?: true,
            lastNotifiedWeeklyKey = prefs[Keys.LAST_NOTIFIED_WEEKLY_KEY] ?: "",
            lastNotifiedMonthlyKey = prefs[Keys.LAST_NOTIFIED_MONTHLY_KEY] ?: "",
            hyperOsTipDismissed = prefs[Keys.HYPEROS_TIP_DISMISSED] ?: false
        )
    }

    suspend fun getSettingsOnce(): UserSettings = settingsFlow.first()

    suspend fun updateTargets(weeklyKm: Double, monthlyKm: Double) {
        context.dataStore.edit { prefs ->
            prefs[Keys.WEEKLY_TARGET_KM] = weeklyKm.coerceIn(1.0, 2000.0)
            prefs[Keys.MONTHLY_TARGET_KM] = monthlyKm.coerceIn(1.0, 10000.0)
        }
    }

    suspend fun savePairedBand(address: String?, name: String?) {
        context.dataStore.edit { prefs ->
            if (address.isNullOrBlank()) {
                prefs.remove(Keys.PAIRED_BAND_ADDRESS)
                prefs.remove(Keys.PAIRED_BAND_NAME)
            } else {
                prefs[Keys.PAIRED_BAND_ADDRESS] = address
                prefs[Keys.PAIRED_BAND_NAME] = name ?: "Huawei Band"
            }
        }
    }

    suspend fun setAutoReconnectBle(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_RECONNECT_BLE] = enabled }
    }

    suspend fun setKeepScreenOn(enabled: Boolean) {
        context.dataStore.edit { it[Keys.KEEP_SCREEN_ON] = enabled }
    }

    suspend fun setUseOnlineMapTiles(enabled: Boolean) {
        context.dataStore.edit { it[Keys.USE_ONLINE_MAP_TILES] = enabled }
    }

    suspend fun setGoalNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.GOAL_NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun markWeeklyGoalNotified(weekKey: String) {
        context.dataStore.edit { it[Keys.LAST_NOTIFIED_WEEKLY_KEY] = weekKey }
    }

    suspend fun markMonthlyGoalNotified(monthKey: String) {
        context.dataStore.edit { it[Keys.LAST_NOTIFIED_MONTHLY_KEY] = monthKey }
    }

    suspend fun setHyperOsTipDismissed(dismissed: Boolean) {
        context.dataStore.edit { it[Keys.HYPEROS_TIP_DISMISSED] = dismissed }
    }
}
