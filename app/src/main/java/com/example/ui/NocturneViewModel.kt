package com.example.ui

import android.app.Application
import android.os.SystemClock
import android.text.format.DateFormat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.NocturneApp
import com.example.alarm.AlarmScheduler
import com.example.alarm.RingtoneHelper
import com.example.alarm.RingtoneOption
import com.example.data.AlarmEntity
import com.example.data.AppSettings
import com.example.data.CityPreset
import com.example.data.VibrationPattern
import com.example.data.WeatherRepository
import com.example.data.WeatherSnapshot
import com.example.data.WeatherUiState
import com.example.data.WorldCityEntity
import com.example.widget.WorldTimeWidgetProvider
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class StopwatchLap(
    val number: Int,
    val lapMillis: Long,
    val totalMillis: Long
)

data class StopwatchUiState(
    val running: Boolean = false,
    val elapsedMillis: Long = 0L,
    val laps: List<StopwatchLap> = emptyList()
)

data class SleepTimerUiState(
    val running: Boolean = false,
    val remainingMillis: Long = 0L,
    val totalMillis: Long = 0L,
    val selectedMinutes: Int = 30
)

class NocturneViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as NocturneApp
    private val alarmDao = app.database.alarmDao()
    private val worldCityDao = app.database.worldCityDao()
    private val settingsRepo = app.settingsRepository

    val settings: StateFlow<AppSettings> = settingsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    val alarms: StateFlow<List<AlarmEntity>> = alarmDao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val worldCities: StateFlow<List<WorldCityEntity>> = worldCityDao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _weatherState = MutableStateFlow<WeatherUiState>(WeatherUiState.Loading)
    val weatherState: StateFlow<WeatherUiState> = _weatherState.asStateFlow()

    private var lastGoodWeather: WeatherSnapshot? = null

    private val _systemRingtones = MutableStateFlow<List<RingtoneOption>>(emptyList())
    val systemRingtones: StateFlow<List<RingtoneOption>> = _systemRingtones.asStateFlow()

    private val _previewingUri = MutableStateFlow<String?>(null)
    val previewingUri: StateFlow<String?> = _previewingUri.asStateFlow()

    private val _stopwatchState = MutableStateFlow(StopwatchUiState())
    val stopwatchState: StateFlow<StopwatchUiState> = _stopwatchState.asStateFlow()

    private val _sleepTimerState = MutableStateFlow(SleepTimerUiState())
    val sleepTimerState: StateFlow<SleepTimerUiState> = _sleepTimerState.asStateFlow()

    private val _clockNowMs = MutableStateFlow(System.currentTimeMillis())
    val clockNowMs: StateFlow<Long> = _clockNowMs.asStateFlow()

    private val _systemIs24Hour = MutableStateFlow(DateFormat.is24HourFormat(app))
    val systemIs24Hour: StateFlow<Boolean> = _systemIs24Hour.asStateFlow()

    private var stopwatchJob: Job? = null
    private var stopwatchStartRealtime = 0L
    private var stopwatchAccumulatedMs = 0L
    private var lastLapTotalMs = 0L

    private var sleepTimerJob: Job? = null
    private var previewStopJob: Job? = null

    init {
        startClockTicker()
        loadSystemRingtones()
        initializeSettingsDependentState()
    }

    private fun startClockTicker() {
        viewModelScope.launch {
            while (true) {
                _clockNowMs.value = System.currentTimeMillis()
                delay(1000L)
            }
        }
    }

    private fun loadSystemRingtones() {
        viewModelScope.launch {
            _systemRingtones.value = RingtoneHelper.listSystemRingtones(app)
        }
    }

    private fun initializeSettingsDependentState() {
        viewModelScope.launch {
            val current = settingsRepo.settingsFlow.first()
            _sleepTimerState.value = _sleepTimerState.value.copy(
                selectedMinutes = current.sleepTimerDefaultMinutes
            )
            if (current.sleepTimerEndEpochMs > System.currentTimeMillis()) {
                startSleepTimerTicker(current.sleepTimerEndEpochMs, current.sleepTimerTotalMs)
            } else if (current.sleepTimerEndEpochMs != 0L) {
                settingsRepo.setSleepTimerRunning(0L, 0L)
            }
            refreshWeather(current)
        }
    }

    // ---- Weather ----

    fun refreshWeather(overrideSettings: AppSettings? = null) {
        viewModelScope.launch {
            val cfg = overrideSettings ?: settingsRepo.getSettingsOnce()
            _weatherState.value = if (lastGoodWeather == null) {
                WeatherUiState.Loading
            } else {
                WeatherUiState.Success(lastGoodWeather!!)
            }

            var lat = cfg.weatherLatitude
            var lon = cfg.weatherLongitude
            var city = cfg.weatherCityName

            if (cfg.weatherUseDeviceLocation) {
                val loc = WeatherRepository.getLastKnownLocation(app)
                if (loc != null) {
                    lat = loc.latitude
                    lon = loc.longitude
                    city = "Current Location"
                }
            }

            val result = WeatherRepository.fetchWeather(
                cityName = city,
                latitude = lat,
                longitude = lon,
                useCelsius = cfg.useCelsius
            )
            result.onSuccess { snapshot ->
                lastGoodWeather = snapshot
                _weatherState.value = WeatherUiState.Success(snapshot)
            }.onFailure { err ->
                _weatherState.value = WeatherUiState.Error(
                    message = err.localizedMessage ?: "Unable to load weather",
                    lastSnapshot = lastGoodWeather
                )
            }
        }
    }

    fun selectWeatherCity(preset: CityPreset) {
        viewModelScope.launch {
            settingsRepo.setWeatherCity(preset.cityName, preset.latitude, preset.longitude, useDeviceLocation = false)
            refreshWeather(settingsRepo.getSettingsOnce())
        }
    }

    fun enableDeviceLocationWeather() {
        viewModelScope.launch {
            val current = settingsRepo.getSettingsOnce()
            val loc = WeatherRepository.getLastKnownLocation(app)
            if (loc != null) {
                settingsRepo.setWeatherCity("Current Location", loc.latitude, loc.longitude, useDeviceLocation = true)
            } else {
                settingsRepo.setWeatherCity(current.weatherCityName, current.weatherLatitude, current.weatherLongitude, useDeviceLocation = true)
            }
            refreshWeather(settingsRepo.getSettingsOnce())
        }
    }

    fun setUseCelsius(useCelsius: Boolean) {
        viewModelScope.launch {
            settingsRepo.setUseCelsius(useCelsius)
            refreshWeather(settingsRepo.getSettingsOnce())
        }
    }

    // ---- Alarms ----

    fun saveAlarm(alarm: AlarmEntity) {
        viewModelScope.launch {
            val cfg = settingsRepo.getSettingsOnce()
            val id = if (alarm.id == 0) {
                alarmDao.insert(alarm).toInt()
            } else {
                alarmDao.update(alarm)
                alarm.id
            }
            val persisted = alarm.copy(id = id)
            if (persisted.enabled) {
                AlarmScheduler.scheduleAlarm(app, persisted, cfg)
            } else {
                AlarmScheduler.cancelAlarm(app, persisted.id)
            }
        }
    }

    fun toggleAlarm(alarm: AlarmEntity, enabled: Boolean) {
        viewModelScope.launch {
            val cfg = settingsRepo.getSettingsOnce()
            val updated = alarm.copy(enabled = enabled)
            alarmDao.update(updated)
            if (enabled) {
                AlarmScheduler.scheduleAlarm(app, updated, cfg)
            } else {
                AlarmScheduler.cancelAlarm(app, alarm.id)
            }
        }
    }

    fun toggleAlarmGroup(groupName: String, enabled: Boolean) {
        viewModelScope.launch {
            val cfg = settingsRepo.getSettingsOnce()
            val targetGroup = groupName.trim()
            val groupAlarms = alarms.value.filter { it.groupName.trim() == targetGroup }
            groupAlarms.forEach { alarm ->
                val updated = alarm.copy(enabled = enabled)
                alarmDao.update(updated)
                if (enabled) {
                    AlarmScheduler.scheduleAlarm(app, updated, cfg)
                } else {
                    AlarmScheduler.cancelAlarm(app, alarm.id)
                }
            }
        }
    }

    fun deleteAlarm(alarm: AlarmEntity) {
        viewModelScope.launch {
            AlarmScheduler.cancelAlarm(app, alarm.id)
            alarmDao.delete(alarm)
        }
    }

    fun restoreAlarm(alarm: AlarmEntity) {
        viewModelScope.launch {
            val cfg = settingsRepo.getSettingsOnce()
            val id = alarmDao.insert(alarm).toInt()
            val restored = alarm.copy(id = id)
            if (restored.enabled) {
                AlarmScheduler.scheduleAlarm(app, restored, cfg)
            }
        }
    }

    fun duplicateAlarm(alarm: AlarmEntity) {
        viewModelScope.launch {
            val cfg = settingsRepo.getSettingsOnce()
            val copyLabel = if (alarm.label.isBlank()) "" else "${alarm.label.trim()} (Copy)"
            val copy = alarm.copy(id = 0, label = copyLabel, enabled = true)
            val newId = alarmDao.insert(copy).toInt()
            AlarmScheduler.scheduleAlarm(app, copy.copy(id = newId), cfg)
        }
    }

    // ---- Ringtone Preview ----

    fun togglePreviewSound(uri: String, volumePercent: Int? = null) {
        if (_previewingUri.value == uri) {
            stopPreviewSound()
            return
        }
        viewModelScope.launch {
            val vol = volumePercent ?: settingsRepo.getSettingsOnce().alarmVolume
            _previewingUri.value = uri
            RingtoneHelper.startPreview(app, uri, vol, looping = false)
            previewStopJob?.cancel()
            previewStopJob = viewModelScope.launch {
                delay(6500L)
                stopPreviewSound()
            }
        }
    }

    fun stopPreviewSound() {
        previewStopJob?.cancel()
        previewStopJob = null
        _previewingUri.value = null
        RingtoneHelper.stopPreview()
    }

    // ---- World Cities ----

    fun addWorldCity(preset: CityPreset) {
        viewModelScope.launch {
            val existing = worldCityDao.getAllOnce()
            if (existing.any { it.zoneId == preset.zoneId && it.cityName == preset.cityName }) return@launch
            worldCityDao.insert(
                WorldCityEntity(
                    cityName = preset.cityName,
                    country = preset.country,
                    zoneId = preset.zoneId,
                    latitude = preset.latitude,
                    longitude = preset.longitude,
                    sortOrder = existing.size
                )
            )
            WorldTimeWidgetProvider.requestUpdateAll(app)
        }
    }

    fun removeWorldCity(city: WorldCityEntity) {
        viewModelScope.launch {
            worldCityDao.delete(city)
            WorldTimeWidgetProvider.requestUpdateAll(app)
        }
    }

    // ---- Sleep Timer ----

    fun selectSleepTimerMinutes(minutes: Int) {
        _sleepTimerState.value = _sleepTimerState.value.copy(selectedMinutes = minutes.coerceIn(1, 180))
        viewModelScope.launch {
            settingsRepo.setSleepTimerDefault(minutes)
        }
    }

    fun startSleepTimer(minutes: Int = _sleepTimerState.value.selectedMinutes) {
        val safeMins = minutes.coerceIn(1, 180)
        val totalMs = safeMins * 60_000L
        val endMs = System.currentTimeMillis() + totalMs
        viewModelScope.launch {
            settingsRepo.setSleepTimerDefault(safeMins)
            settingsRepo.setSleepTimerRunning(endMs, totalMs)
            AlarmScheduler.scheduleSleepTimer(app, endMs)
            startSleepTimerTicker(endMs, totalMs)
        }
    }

    fun addSleepTimerMinutes(extraMinutes: Int = 5) {
        val current = _sleepTimerState.value
        if (!current.running) return
        val newTotal = current.totalMillis + extraMinutes * 60_000L
        val newEnd = System.currentTimeMillis() + current.remainingMillis + extraMinutes * 60_000L
        viewModelScope.launch {
            settingsRepo.setSleepTimerRunning(newEnd, newTotal)
            AlarmScheduler.scheduleSleepTimer(app, newEnd)
            startSleepTimerTicker(newEnd, newTotal)
        }
    }

    fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        AlarmScheduler.cancelSleepTimer(app)
        viewModelScope.launch {
            settingsRepo.setSleepTimerRunning(0L, 0L)
        }
        _sleepTimerState.value = _sleepTimerState.value.copy(
            running = false,
            remainingMillis = 0L,
            totalMillis = 0L
        )
    }

    private fun startSleepTimerTicker(endEpochMs: Long, totalMs: Long) {
        sleepTimerJob?.cancel()
        sleepTimerJob = viewModelScope.launch {
            while (true) {
                val remaining = (endEpochMs - System.currentTimeMillis()).coerceAtLeast(0L)
                if (remaining <= 0L) {
                    _sleepTimerState.value = _sleepTimerState.value.copy(
                        running = false,
                        remainingMillis = 0L,
                        totalMillis = 0L
                    )
                    break
                }
                _sleepTimerState.value = _sleepTimerState.value.copy(
                    running = true,
                    remainingMillis = remaining,
                    totalMillis = totalMs.coerceAtLeast(remaining)
                )
                delay(500L)
            }
        }
    }

    // ---- Stopwatch ----

    fun startPauseStopwatch() {
        val current = _stopwatchState.value
        if (current.running) {
            stopwatchAccumulatedMs = current.elapsedMillis
            stopwatchJob?.cancel()
            stopwatchJob = null
            _stopwatchState.value = current.copy(running = false)
        } else {
            stopwatchStartRealtime = SystemClock.elapsedRealtime()
            _stopwatchState.value = current.copy(running = true)
            stopwatchJob?.cancel()
            stopwatchJob = viewModelScope.launch {
                while (true) {
                    val elapsed = stopwatchAccumulatedMs + (SystemClock.elapsedRealtime() - stopwatchStartRealtime)
                    _stopwatchState.value = _stopwatchState.value.copy(elapsedMillis = elapsed)
                    delay(31L)
                }
            }
        }
    }

    fun lapStopwatch() {
        val current = _stopwatchState.value
        if (current.elapsedMillis <= 0L) return
        val lapMs = (current.elapsedMillis - lastLapTotalMs).coerceAtLeast(0L)
        lastLapTotalMs = current.elapsedMillis
        val nextNum = current.laps.size + 1
        val lap = StopwatchLap(number = nextNum, lapMillis = lapMs, totalMillis = current.elapsedMillis)
        _stopwatchState.value = current.copy(laps = listOf(lap) + current.laps)
    }

    fun resetStopwatch() {
        stopwatchJob?.cancel()
        stopwatchJob = null
        stopwatchAccumulatedMs = 0L
        lastLapTotalMs = 0L
        _stopwatchState.value = StopwatchUiState()
    }

    // ---- Settings ----

    fun setAlarmVolume(volume: Int) {
        RingtoneHelper.updatePreviewVolume(volume)
        viewModelScope.launch { settingsRepo.setAlarmVolume(volume) }
    }

    fun setVibrationEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepo.setVibrationEnabled(enabled)
            if (enabled) {
                val pattern = settingsRepo.getSettingsOnce().vibrationPattern
                RingtoneHelper.vibratePattern(app, pattern, repeat = false)
            }
        }
    }

    fun setVibrationPattern(pattern: VibrationPattern) {
        viewModelScope.launch {
            settingsRepo.setVibrationPattern(pattern)
            if (settingsRepo.getSettingsOnce().vibrationEnabled) {
                RingtoneHelper.vibratePattern(app, pattern, repeat = false)
            }
        }
    }

    fun setSnoozeDuration(minutes: Int) {
        viewModelScope.launch { settingsRepo.setSnoozeDuration(minutes) }
    }

    fun refreshSystemTimeFormat() {
        _systemIs24Hour.value = DateFormat.is24HourFormat(app)
        WorldTimeWidgetProvider.requestUpdateAll(app)
    }

    fun setFollowSystemTimeFormat(follow: Boolean) {
        viewModelScope.launch {
            settingsRepo.setFollowSystemTimeFormat(follow)
            WorldTimeWidgetProvider.requestUpdateAll(app)
        }
    }

    fun setUse24HourFormat(use24h: Boolean) {
        viewModelScope.launch {
            settingsRepo.setUse24HourFormat(use24h)
            WorldTimeWidgetProvider.requestUpdateAll(app)
        }
    }

    fun setDefaultRingtone(uri: String, title: String, isCustom: Boolean) {
        viewModelScope.launch { settingsRepo.setDefaultRingtone(uri, title, isCustom) }
    }

    fun updateBedtime(enabled: Boolean, hour: Int, minute: Int, daysMask: Int) {
        viewModelScope.launch {
            settingsRepo.setBedtimeConfig(enabled, hour, minute, daysMask)
            val updated = settingsRepo.getSettingsOnce()
            if (enabled) {
                AlarmScheduler.scheduleBedtimeReminder(app, updated)
            } else {
                AlarmScheduler.cancelBedtimeReminder(app)
            }
        }
    }

    fun setSleepTimerFadeOut(fadeOut: Boolean) {
        viewModelScope.launch { settingsRepo.setSleepTimerFadeOut(fadeOut) }
    }

    fun setSleekDarkTheme(dark: Boolean) {
        viewModelScope.launch { settingsRepo.setSleekDarkTheme(dark) }
    }

    fun setMaterialYouEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setMaterialYouEnabled(enabled) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setHapticsEnabled(enabled) }
    }

    override fun onCleared() {
        super.onCleared()
        stopPreviewSound()
    }
}
