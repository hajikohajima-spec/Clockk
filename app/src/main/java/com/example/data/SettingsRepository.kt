package com.example.data

import android.content.Context
import android.text.format.DateFormat
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.nocturneDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "nocturne_settings"
)

enum class VibrationPattern(val label: String) {
    PULSE("Gentle Pulse"),
    STEADY("Steady"),
    ESCALATING("Escalating")
}

data class AppSettings(
    val alarmVolume: Int = 80,
    val vibrationEnabled: Boolean = true,
    val vibrationPattern: VibrationPattern = VibrationPattern.PULSE,
    val snoozeDurationMinutes: Int = 10,
    val followSystemTimeFormat: Boolean = true,
    val use24HourFormat: Boolean = false,
    val defaultRingtoneUri: String = "",
    val defaultRingtoneTitle: String = "Default Alarm",
    val defaultRingtoneIsCustom: Boolean = false,
    val bedtimeEnabled: Boolean = false,
    val bedtimeHour: Int = 22,
    val bedtimeMinute: Int = 30,
    val bedtimeDaysMask: Int = 0b1111111,
    val weatherUseDeviceLocation: Boolean = false,
    val weatherCityName: String = "San Francisco",
    val weatherLatitude: Double = 37.7749,
    val weatherLongitude: Double = -122.4194,
    val useCelsius: Boolean = false,
    val sleepTimerDefaultMinutes: Int = 30,
    val sleepTimerEndEpochMs: Long = 0L,
    val sleepTimerTotalMs: Long = 0L,
    val sleepTimerFadeOut: Boolean = true,
    val sleekDarkTheme: Boolean = true,
    val materialYouEnabled: Boolean = false,
    val hapticsEnabled: Boolean = true
)

fun AppSettings.resolvedUse24Hour(context: Context): Boolean {
    return if (followSystemTimeFormat) DateFormat.is24HourFormat(context) else use24HourFormat
}

class SettingsRepository(private val context: Context) {

    private object Keys {
        val ALARM_VOLUME = intPreferencesKey("alarm_volume")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val VIBRATION_PATTERN = stringPreferencesKey("vibration_pattern")
        val SNOOZE_MINUTES = intPreferencesKey("snooze_minutes")
        val FOLLOW_SYSTEM_TIME_FORMAT = booleanPreferencesKey("follow_system_time_format")
        val USE_24H = booleanPreferencesKey("use_24h")
        val DEFAULT_RINGTONE_URI = stringPreferencesKey("default_ringtone_uri")
        val DEFAULT_RINGTONE_TITLE = stringPreferencesKey("default_ringtone_title")
        val DEFAULT_RINGTONE_CUSTOM = booleanPreferencesKey("default_ringtone_custom")
        val BEDTIME_ENABLED = booleanPreferencesKey("bedtime_enabled")
        val BEDTIME_HOUR = intPreferencesKey("bedtime_hour")
        val BEDTIME_MINUTE = intPreferencesKey("bedtime_minute")
        val BEDTIME_DAYS = intPreferencesKey("bedtime_days")
        val WEATHER_USE_LOCATION = booleanPreferencesKey("weather_use_location")
        val WEATHER_CITY = stringPreferencesKey("weather_city")
        val WEATHER_LAT = doublePreferencesKey("weather_lat")
        val WEATHER_LON = doublePreferencesKey("weather_lon")
        val USE_CELSIUS = booleanPreferencesKey("use_celsius")
        val SLEEP_TIMER_DEFAULT = intPreferencesKey("sleep_timer_default")
        val SLEEP_TIMER_END = longPreferencesKey("sleep_timer_end")
        val SLEEP_TIMER_TOTAL = longPreferencesKey("sleep_timer_total")
        val SLEEP_TIMER_FADE = booleanPreferencesKey("sleep_timer_fade")
        val SLEEK_DARK_THEME = booleanPreferencesKey("sleek_dark_theme")
        val MATERIAL_YOU_ENABLED = booleanPreferencesKey("material_you_enabled")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
    }

    val settingsFlow: Flow<AppSettings> = context.nocturneDataStore.data.map { prefs ->
        val patternName = prefs[Keys.VIBRATION_PATTERN] ?: VibrationPattern.PULSE.name
        val pattern = VibrationPattern.entries.firstOrNull { it.name == patternName }
            ?: VibrationPattern.PULSE
        AppSettings(
            alarmVolume = (prefs[Keys.ALARM_VOLUME] ?: 80).coerceIn(0, 100),
            vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
            vibrationPattern = pattern,
            snoozeDurationMinutes = prefs[Keys.SNOOZE_MINUTES] ?: 10,
            followSystemTimeFormat = prefs[Keys.FOLLOW_SYSTEM_TIME_FORMAT] ?: true,
            use24HourFormat = prefs[Keys.USE_24H] ?: false,
            defaultRingtoneUri = prefs[Keys.DEFAULT_RINGTONE_URI] ?: "",
            defaultRingtoneTitle = prefs[Keys.DEFAULT_RINGTONE_TITLE] ?: "Default Alarm",
            defaultRingtoneIsCustom = prefs[Keys.DEFAULT_RINGTONE_CUSTOM] ?: false,
            bedtimeEnabled = prefs[Keys.BEDTIME_ENABLED] ?: false,
            bedtimeHour = prefs[Keys.BEDTIME_HOUR] ?: 22,
            bedtimeMinute = prefs[Keys.BEDTIME_MINUTE] ?: 30,
            bedtimeDaysMask = prefs[Keys.BEDTIME_DAYS] ?: 0b1111111,
            weatherUseDeviceLocation = prefs[Keys.WEATHER_USE_LOCATION] ?: false,
            weatherCityName = prefs[Keys.WEATHER_CITY] ?: "San Francisco",
            weatherLatitude = prefs[Keys.WEATHER_LAT] ?: 37.7749,
            weatherLongitude = prefs[Keys.WEATHER_LON] ?: -122.4194,
            useCelsius = prefs[Keys.USE_CELSIUS] ?: false,
            sleepTimerDefaultMinutes = prefs[Keys.SLEEP_TIMER_DEFAULT] ?: 30,
            sleepTimerEndEpochMs = prefs[Keys.SLEEP_TIMER_END] ?: 0L,
            sleepTimerTotalMs = prefs[Keys.SLEEP_TIMER_TOTAL] ?: 0L,
            sleepTimerFadeOut = prefs[Keys.SLEEP_TIMER_FADE] ?: true,
            sleekDarkTheme = prefs[Keys.SLEEK_DARK_THEME] ?: true,
            materialYouEnabled = prefs[Keys.MATERIAL_YOU_ENABLED] ?: false,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true
        )
    }

    suspend fun getSettingsOnce(): AppSettings = settingsFlow.first()

    suspend fun setAlarmVolume(volume: Int) {
        context.nocturneDataStore.edit { it[Keys.ALARM_VOLUME] = volume.coerceIn(0, 100) }
    }

    suspend fun setVibrationEnabled(enabled: Boolean) {
        context.nocturneDataStore.edit { it[Keys.VIBRATION_ENABLED] = enabled }
    }

    suspend fun setVibrationPattern(pattern: VibrationPattern) {
        context.nocturneDataStore.edit { it[Keys.VIBRATION_PATTERN] = pattern.name }
    }

    suspend fun setSnoozeDuration(minutes: Int) {
        context.nocturneDataStore.edit { it[Keys.SNOOZE_MINUTES] = minutes.coerceIn(1, 60) }
    }

    suspend fun setFollowSystemTimeFormat(follow: Boolean) {
        context.nocturneDataStore.edit { it[Keys.FOLLOW_SYSTEM_TIME_FORMAT] = follow }
    }

    suspend fun setUse24HourFormat(use24h: Boolean) {
        context.nocturneDataStore.edit { it[Keys.USE_24H] = use24h }
    }

    suspend fun setDefaultRingtone(uri: String, title: String, isCustom: Boolean) {
        context.nocturneDataStore.edit {
            it[Keys.DEFAULT_RINGTONE_URI] = uri
            it[Keys.DEFAULT_RINGTONE_TITLE] = title
            it[Keys.DEFAULT_RINGTONE_CUSTOM] = isCustom
        }
    }

    suspend fun setBedtimeConfig(enabled: Boolean, hour: Int, minute: Int, daysMask: Int) {
        context.nocturneDataStore.edit {
            it[Keys.BEDTIME_ENABLED] = enabled
            it[Keys.BEDTIME_HOUR] = hour.coerceIn(0, 23)
            it[Keys.BEDTIME_MINUTE] = minute.coerceIn(0, 59)
            it[Keys.BEDTIME_DAYS] = daysMask
        }
    }

    suspend fun setWeatherCity(name: String, lat: Double, lon: Double, useDeviceLocation: Boolean = false) {
        context.nocturneDataStore.edit {
            it[Keys.WEATHER_CITY] = name
            it[Keys.WEATHER_LAT] = lat
            it[Keys.WEATHER_LON] = lon
            it[Keys.WEATHER_USE_LOCATION] = useDeviceLocation
        }
    }

    suspend fun setUseCelsius(useCelsius: Boolean) {
        context.nocturneDataStore.edit { it[Keys.USE_CELSIUS] = useCelsius }
    }

    suspend fun setSleepTimerDefault(minutes: Int) {
        context.nocturneDataStore.edit { it[Keys.SLEEP_TIMER_DEFAULT] = minutes.coerceIn(1, 180) }
    }

    suspend fun setSleepTimerRunning(endEpochMs: Long, totalMs: Long) {
        context.nocturneDataStore.edit {
            it[Keys.SLEEP_TIMER_END] = endEpochMs
            it[Keys.SLEEP_TIMER_TOTAL] = totalMs
        }
    }

    suspend fun setSleepTimerFadeOut(fadeOut: Boolean) {
        context.nocturneDataStore.edit { it[Keys.SLEEP_TIMER_FADE] = fadeOut }
    }

    suspend fun setSleekDarkTheme(dark: Boolean) {
        context.nocturneDataStore.edit { it[Keys.SLEEK_DARK_THEME] = dark }
    }

    suspend fun setMaterialYouEnabled(enabled: Boolean) {
        context.nocturneDataStore.edit { it[Keys.MATERIAL_YOU_ENABLED] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.nocturneDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }
}
