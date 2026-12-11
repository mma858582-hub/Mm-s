package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.boosterDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "ffmax_booster_prefs",
)

data class StoredBoosterPreferences(
    val performanceMode: PerformanceMode = PerformanceMode.PRO_GAMING,
    val preferredFps: Int = 120,
    val smoothSettings: SmoothGameplaySettings = SmoothGameplaySettings(),
    val lastBoostTimestampMs: Long = 0L,
    val totalBoostsCount: Int = 0,
    val isSymbolicKeyUnlocked: Boolean = false,
    val symbolicKeyLabel: String = "V40E-PRO-KEY",
)

class BoosterPreferencesRepository(context: Context) {

    private val appContext = context.applicationContext

    private object Keys {
        val PERFORMANCE_MODE = stringPreferencesKey("performance_mode")
        val PREFERRED_FPS = intPreferencesKey("preferred_fps")
        val KEEP_SCREEN_AWAKE = booleanPreferencesKey("keep_screen_awake")
        val ENABLE_DND = booleanPreferencesKey("enable_dnd")
        val WIFI_LOW_LATENCY = booleanPreferencesKey("wifi_low_latency")
        val AUTO_TRIM = booleanPreferencesKey("auto_trim_on_boost")
        val LAST_BOOST_TS = longPreferencesKey("last_boost_ts")
        val TOTAL_BOOSTS = intPreferencesKey("total_boosts")
        val SYMBOLIC_KEY_UNLOCKED = booleanPreferencesKey("symbolic_key_unlocked")
        val SYMBOLIC_KEY_LABEL = stringPreferencesKey("symbolic_key_label")
    }

    val preferencesFlow: Flow<StoredBoosterPreferences> =
        appContext.boosterDataStore.data
            .catch { /* Emit default preferences if DataStore read fails */ }
            .map { prefs ->
                val modeName = prefs[Keys.PERFORMANCE_MODE] ?: PerformanceMode.PRO_GAMING.name
                val mode = runCatching { PerformanceMode.valueOf(modeName) }
                    .getOrDefault(PerformanceMode.PRO_GAMING)

                StoredBoosterPreferences(
                    performanceMode = mode,
                    preferredFps = prefs[Keys.PREFERRED_FPS] ?: 120,
                    smoothSettings = SmoothGameplaySettings(
                        keepScreenAwake = prefs[Keys.KEEP_SCREEN_AWAKE] ?: true,
                        enableDndDuringBoost = prefs[Keys.ENABLE_DND] ?: true,
                        wifiLowLatencyLock = prefs[Keys.WIFI_LOW_LATENCY] ?: true,
                        autoTrimOnBoost = prefs[Keys.AUTO_TRIM] ?: true,
                    ),
                    lastBoostTimestampMs = prefs[Keys.LAST_BOOST_TS] ?: 0L,
                    totalBoostsCount = prefs[Keys.TOTAL_BOOSTS] ?: 0,
                    isSymbolicKeyUnlocked = prefs[Keys.SYMBOLIC_KEY_UNLOCKED] ?: false,
                    symbolicKeyLabel = prefs[Keys.SYMBOLIC_KEY_LABEL] ?: "V40E-PRO-KEY",
                )
            }

    suspend fun setPerformanceMode(mode: PerformanceMode) {
        runCatching {
            appContext.boosterDataStore.edit { it[Keys.PERFORMANCE_MODE] = mode.name }
        }
    }

    suspend fun setPreferredFps(fps: Int) {
        runCatching {
            appContext.boosterDataStore.edit { it[Keys.PREFERRED_FPS] = fps }
        }
    }

    suspend fun updateSmoothSettings(settings: SmoothGameplaySettings) {
        runCatching {
            appContext.boosterDataStore.edit { prefs ->
                prefs[Keys.KEEP_SCREEN_AWAKE] = settings.keepScreenAwake
                prefs[Keys.ENABLE_DND] = settings.enableDndDuringBoost
                prefs[Keys.WIFI_LOW_LATENCY] = settings.wifiLowLatencyLock
                prefs[Keys.AUTO_TRIM] = settings.autoTrimOnBoost
            }
        }
    }

    suspend fun recordBoost(timestampMs: Long) {
        runCatching {
            appContext.boosterDataStore.edit { prefs ->
                prefs[Keys.LAST_BOOST_TS] = timestampMs
                prefs[Keys.TOTAL_BOOSTS] = (prefs[Keys.TOTAL_BOOSTS] ?: 0) + 1
            }
        }
    }

    suspend fun setSymbolicKeyState(unlocked: Boolean, label: String) {
        runCatching {
            appContext.boosterDataStore.edit { prefs ->
                prefs[Keys.SYMBOLIC_KEY_UNLOCKED] = unlocked
                if (label.isNotBlank()) {
                    prefs[Keys.SYMBOLIC_KEY_LABEL] = label.trim()
                }
            }
        }
    }
}
