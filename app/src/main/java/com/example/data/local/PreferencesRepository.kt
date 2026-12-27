package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.AppPreferences
import com.example.domain.RateKey
import com.example.domain.SyncInterval
import com.example.domain.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
  name = "tasa_real_prefs",
)

class PreferencesRepository(private val context: Context) {

  private object Keys {
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val ECO_MODE = booleanPreferencesKey("eco_mode")
    val WIFI_ONLY = booleanPreferencesKey("wifi_only_sync")
    val SYNC_INTERVAL_MINUTES = intPreferencesKey("sync_interval_minutes")
    val DEFAULT_RATE_KEY = stringPreferencesKey("default_rate_key")
    val DECIMALS = intPreferencesKey("decimals")
    val MANUAL_RATE = doublePreferencesKey("manual_rate")
    val LAST_SYNC_MILLIS = longPreferencesKey("last_sync_millis")
    val LAST_HISTORY_SYNC_MILLIS = longPreferencesKey("last_history_sync_millis")
  }

  val preferences: Flow<AppPreferences> = context.dataStore.data
    .catch { e ->
      if (e is IOException) emit(emptyPreferences()) else throw e
    }
    .map { prefs ->
      AppPreferences(
        themeMode = ThemeMode.fromStorage(prefs[Keys.THEME_MODE] ?: ThemeMode.OLED.storageValue),
        ecoMode = prefs[Keys.ECO_MODE] ?: false,
        wifiOnlySync = prefs[Keys.WIFI_ONLY] ?: false,
        syncInterval = SyncInterval.fromMinutes(prefs[Keys.SYNC_INTERVAL_MINUTES] ?: 15),
        defaultRateKey = RateKey.fromStorage(prefs[Keys.DEFAULT_RATE_KEY]),
        decimals = (prefs[Keys.DECIMALS] ?: 2).let { if (it == 4) 4 else 2 },
        manualRate = prefs[Keys.MANUAL_RATE]?.takeIf { it > 0.0 },
        lastSyncMillis = prefs[Keys.LAST_SYNC_MILLIS] ?: 0L,
        lastHistorySyncMillis = prefs[Keys.LAST_HISTORY_SYNC_MILLIS] ?: 0L,
      )
    }

  suspend fun current(): AppPreferences = preferences.first()

  suspend fun setThemeMode(mode: ThemeMode) {
    context.dataStore.edit { it[Keys.THEME_MODE] = mode.storageValue }
  }

  suspend fun setEcoMode(enabled: Boolean) {
    context.dataStore.edit {
      it[Keys.ECO_MODE] = enabled
      if (enabled) {
        it[Keys.THEME_MODE] = ThemeMode.OLED.storageValue
      }
    }
  }

  suspend fun setWifiOnly(enabled: Boolean) {
    context.dataStore.edit { it[Keys.WIFI_ONLY] = enabled }
  }

  suspend fun setSyncInterval(interval: SyncInterval) {
    context.dataStore.edit { it[Keys.SYNC_INTERVAL_MINUTES] = interval.minutes }
  }

  suspend fun setDefaultRateKey(key: RateKey) {
    context.dataStore.edit { it[Keys.DEFAULT_RATE_KEY] = key.storageKey }
  }

  suspend fun setDecimals(decimals: Int) {
    context.dataStore.edit { it[Keys.DECIMALS] = if (decimals == 4) 4 else 2 }
  }

  suspend fun setManualRate(rate: Double?) {
    context.dataStore.edit { prefs ->
      if (rate != null && rate > 0.0) {
        prefs[Keys.MANUAL_RATE] = rate
      } else {
        prefs.remove(Keys.MANUAL_RATE)
      }
    }
  }

  suspend fun setLastSyncMillis(millis: Long) {
    context.dataStore.edit { it[Keys.LAST_SYNC_MILLIS] = millis }
  }

  suspend fun setLastHistorySyncMillis(millis: Long) {
    context.dataStore.edit { it[Keys.LAST_HISTORY_SYNC_MILLIS] = millis }
  }
}
