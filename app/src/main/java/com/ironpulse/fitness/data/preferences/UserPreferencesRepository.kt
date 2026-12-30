package com.ironpulse.fitness.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "ironpulse_prefs")

enum class WeightUnit(val symbol: String, val label: String) {
    KG("kg", "Kilograms (kg)"),
    LB("lb", "Pounds (lb)")
}

enum class ThemeMode(val label: String) {
    SYSTEM("System Default"),
    LIGHT("Light"),
    DARK("Dark")
}

data class UserPreferences(
    val weightUnit: WeightUnit = WeightUnit.KG,
    val defaultRestSeconds: Int = 90,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val autoStartRestTimer: Boolean = true,
    val vibrateOnTimerEnd: Boolean = true,
    val lastHealthSyncEpochMs: Long = 0L
)

class UserPreferencesRepository(private val context: Context) {
    private object Keys {
        val WEIGHT_UNIT = stringPreferencesKey("weight_unit")
        val DEFAULT_REST_SECONDS = intPreferencesKey("default_rest_seconds")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val AUTO_START_REST_TIMER = booleanPreferencesKey("auto_start_rest_timer")
        val VIBRATE_ON_TIMER_END = booleanPreferencesKey("vibrate_on_timer_end")
        val LAST_HEALTH_SYNC_EPOCH_MS = stringPreferencesKey("last_health_sync_epoch_ms")
    }

    val preferences: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val unit = runCatching {
            WeightUnit.valueOf(prefs[Keys.WEIGHT_UNIT] ?: WeightUnit.KG.name)
        }.getOrDefault(WeightUnit.KG)

        val theme = runCatching {
            ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name)
        }.getOrDefault(ThemeMode.SYSTEM)

        UserPreferences(
            weightUnit = unit,
            defaultRestSeconds = prefs[Keys.DEFAULT_REST_SECONDS] ?: 90,
            themeMode = theme,
            autoStartRestTimer = prefs[Keys.AUTO_START_REST_TIMER] ?: true,
            vibrateOnTimerEnd = prefs[Keys.VIBRATE_ON_TIMER_END] ?: true,
            lastHealthSyncEpochMs = prefs[Keys.LAST_HEALTH_SYNC_EPOCH_MS]?.toLongOrNull() ?: 0L
        )
    }

    suspend fun setWeightUnit(unit: WeightUnit) {
        context.dataStore.edit { it[Keys.WEIGHT_UNIT] = unit.name }
    }

    suspend fun setDefaultRestSeconds(seconds: Int) {
        context.dataStore.edit { it[Keys.DEFAULT_REST_SECONDS] = seconds.coerceIn(15, 600) }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAutoStartRestTimer(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_START_REST_TIMER] = enabled }
    }

    suspend fun setVibrateOnTimerEnd(enabled: Boolean) {
        context.dataStore.edit { it[Keys.VIBRATE_ON_TIMER_END] = enabled }
    }

    suspend fun setLastHealthSyncEpochMs(epochMs: Long) {
        context.dataStore.edit { it[Keys.LAST_HEALTH_SYNC_EPOCH_MS] = epochMs.toString() }
    }
}
