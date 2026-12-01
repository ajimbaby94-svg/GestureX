package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.gestureSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "gesturex_settings"
)

data class GestureSettings(
    val confidenceThreshold: Float = 0.60f,
    val holdDurationMs: Long = 380L,
    val cooldownMs: Long = 1200L,
    val useFrontCamera: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val autoPauseLowBattery: Boolean = true,
    val lowBatteryThresholdPct: Int = 15
)

class SettingsDataStore(private val context: Context) {
    private object Keys {
        val CONFIDENCE_THRESHOLD = floatPreferencesKey("confidence_threshold")
        val HOLD_DURATION_MS = longPreferencesKey("hold_duration_ms")
        val COOLDOWN_MS = longPreferencesKey("cooldown_ms")
        val USE_FRONT_CAMERA = booleanPreferencesKey("use_front_camera")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val AUTO_PAUSE_LOW_BATTERY = booleanPreferencesKey("auto_pause_low_battery")
        val LOW_BATTERY_THRESHOLD_PCT = intPreferencesKey("low_battery_threshold_pct")
    }

    val settingsFlow: Flow<GestureSettings> = context.gestureSettingsDataStore.data.map { prefs ->
        GestureSettings(
            confidenceThreshold = (prefs[Keys.CONFIDENCE_THRESHOLD] ?: 0.60f).coerceIn(0.40f, 0.90f),
            holdDurationMs = (prefs[Keys.HOLD_DURATION_MS] ?: 380L).coerceIn(150L, 1000L),
            cooldownMs = (prefs[Keys.COOLDOWN_MS] ?: 1200L).coerceIn(500L, 3000L),
            useFrontCamera = prefs[Keys.USE_FRONT_CAMERA] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            autoPauseLowBattery = prefs[Keys.AUTO_PAUSE_LOW_BATTERY] ?: true,
            lowBatteryThresholdPct = (prefs[Keys.LOW_BATTERY_THRESHOLD_PCT] ?: 15).coerceIn(5, 35)
        )
    }

    suspend fun updateConfidenceThreshold(value: Float) {
        context.gestureSettingsDataStore.edit {
            it[Keys.CONFIDENCE_THRESHOLD] = value.coerceIn(0.40f, 0.90f)
        }
    }

    suspend fun updateHoldDurationMs(value: Long) {
        context.gestureSettingsDataStore.edit {
            it[Keys.HOLD_DURATION_MS] = value.coerceIn(150L, 1000L)
        }
    }

    suspend fun updateCooldownMs(value: Long) {
        context.gestureSettingsDataStore.edit {
            it[Keys.COOLDOWN_MS] = value.coerceIn(500L, 3000L)
        }
    }

    suspend fun updateUseFrontCamera(useFront: Boolean) {
        context.gestureSettingsDataStore.edit {
            it[Keys.USE_FRONT_CAMERA] = useFront
        }
    }

    suspend fun updateHapticsEnabled(enabled: Boolean) {
        context.gestureSettingsDataStore.edit {
            it[Keys.HAPTICS_ENABLED] = enabled
        }
    }

    suspend fun updateAutoPauseLowBattery(enabled: Boolean) {
        context.gestureSettingsDataStore.edit {
            it[Keys.AUTO_PAUSE_LOW_BATTERY] = enabled
        }
    }

    suspend fun updateLowBatteryThreshold(pct: Int) {
        context.gestureSettingsDataStore.edit {
            it[Keys.LOW_BATTERY_THRESHOLD_PCT] = pct.coerceIn(5, 35)
        }
    }
}
