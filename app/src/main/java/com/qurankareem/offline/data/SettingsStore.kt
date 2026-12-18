package com.qurankareem.offline.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

data class AppSettings(
    val wifiOnly: Boolean = false,
    val lowQuality: Boolean = false,
    val lastTrack: TrackItem? = null,
    val lastPosition: Long = 0L,
    val lastRefreshAt: Long = 0L,
    val lastUpdateCheck: Long = 0L
)

class SettingsStore(context: Context) {
    private val appContext = context.applicationContext
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val _state = MutableStateFlow(AppSettings())
    val state: StateFlow<AppSettings> = _state.asStateFlow()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    init {
        scope.launch {
            appContext.dataStore.data.collect { p ->
                val raw = p[KEY_LAST_TRACK]
                val track = if (raw != null) runCatching { json.decodeFromString<TrackItem>(raw) }.getOrNull() else null
                _state.value = AppSettings(
                    wifiOnly = p[KEY_WIFI_ONLY] ?: false,
                    lowQuality = p[KEY_LOW_QUALITY] ?: false,
                    lastTrack = track,
                    lastPosition = p[KEY_LAST_POS] ?: 0L,
                    lastRefreshAt = p[KEY_LAST_REFRESH] ?: 0L,
                    lastUpdateCheck = p[KEY_LAST_UPDATE_CHECK] ?: 0L
                )
            }
        }
    }

    fun current(): AppSettings = _state.value

    suspend fun setWifiOnly(value: Boolean) {
        appContext.dataStore.edit { it[KEY_WIFI_ONLY] = value }
    }

    suspend fun setLowQuality(value: Boolean) {
        appContext.dataStore.edit { it[KEY_LOW_QUALITY] = value }
    }

    suspend fun saveLast(track: TrackItem, position: Long) {
        appContext.dataStore.edit {
            it[KEY_LAST_TRACK] = json.encodeToString(track)
            it[KEY_LAST_POS] = position.coerceAtLeast(0L)
        }
    }

    suspend fun setLastRefreshAt(value: Long) {
        appContext.dataStore.edit { it[KEY_LAST_REFRESH] = value }
    }

    suspend fun setLastUpdateCheck(value: Long) {
        appContext.dataStore.edit { it[KEY_LAST_UPDATE_CHECK] = value }
    }

    private companion object {
        val KEY_WIFI_ONLY = booleanPreferencesKey("wifi_only")
        val KEY_LOW_QUALITY = booleanPreferencesKey("low_quality")
        val KEY_LAST_TRACK = stringPreferencesKey("last_track")
        val KEY_LAST_POS = longPreferencesKey("last_position")
        val KEY_LAST_REFRESH = longPreferencesKey("last_refresh")
        val KEY_LAST_UPDATE_CHECK = longPreferencesKey("last_update_check")
    }
}
