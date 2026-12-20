package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alarm.RingtoneHelper
import com.example.data.AlarmEntity
import com.example.media.NocturneMediaController
import com.example.ui.NocturneViewModel
import com.example.ui.components.CityPickerSheet
import com.example.ui.screens.AlarmEditorSheet
import com.example.ui.screens.AlarmsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SleepTimerSheet
import com.example.ui.screens.StopwatchScreen
import com.example.ui.screens.WorldTimeScreen
import com.example.ui.theme.NocturneTheme

enum class NocturneTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    ALARMS("Alarms", Icons.Rounded.Alarm, Icons.Outlined.Alarm),
    WORLD("World", Icons.Rounded.Public, Icons.Outlined.Public),
    STOPWATCH("Stopwatch", Icons.Rounded.Timer, Icons.Outlined.Timer),
    SETTINGS("Settings", Icons.Rounded.Settings, Icons.Outlined.Settings)
}

class MainActivity : ComponentActivity() {

    private val viewModel: NocturneViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val startTab = when (intent?.getStringExtra("open_tab")) {
            "world" -> NocturneTab.WORLD
            "stopwatch" -> NocturneTab.STOPWATCH
            "settings" -> NocturneTab.SETTINGS
            else -> NocturneTab.ALARMS
        }
        val startSleepTimer = intent?.getBooleanExtra("open_sleep_timer", false) == true

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            NocturneTheme(
                darkTheme = settings.sleekDarkTheme,
                dynamicColor = settings.materialYouEnabled
            ) {
                NocturneRoot(
                    viewModel = viewModel,
                    initialTab = startTab,
                    initialOpenSleepTimer = startSleepTimer
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshSystemTimeFormat()
        NocturneMediaController.refresh(this)
    }
}

@Composable
private fun NocturneRoot(
    viewModel: NocturneViewModel,
    initialTab: NocturneTab,
    initialOpenSleepTimer: Boolean
) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val alarms by viewModel.alarms.collectAsStateWithLifecycle()
    val worldCities by viewModel.worldCities.collectAsStateWithLifecycle()
    val weatherState by viewModel.weatherState.collectAsStateWithLifecycle()
    val sleepTimerState by viewModel.sleepTimerState.collectAsStateWithLifecycle()
    val stopwatchState by viewModel.stopwatchState.collectAsStateWithLifecycle()
    val systemRingtones by viewModel.systemRingtones.collectAsStateWithLifecycle()
    val previewingUri by viewModel.previewingUri.collectAsStateWithLifecycle()
    val nowMs by viewModel.clockNowMs.collectAsStateWithLifecycle()
    val systemIs24Hour by viewModel.systemIs24Hour.collectAsStateWithLifecycle()
    val effectiveUse24Hour = if (settings.followSystemTimeFormat) systemIs24Hour else settings.use24HourFormat
    val nowPlaying by NocturneMediaController.state.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        NocturneMediaController.refresh(context)
    }

    var currentTab by rememberSaveable { mutableStateOf(initialTab) }
    var editingAlarm by remember { mutableStateOf<AlarmEntity?>(null) }
    var showAlarmEditor by remember { mutableStateOf(false) }
    var showSleepTimerSheet by remember { mutableStateOf(initialOpenSleepTimer) }
    var showAddWorldCitySheet by remember { mutableStateOf(false) }
    var showWeatherCitySheet by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val existingGroups = remember(alarms) {
        alarms.map { it.groupName.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
            .sortedBy { it.lowercase() }
    }

    // Return to Alarms tab on back press from secondary tabs
    BackHandler(enabled = currentTab != NocturneTab.ALARMS) {
        currentTab = NocturneTab.ALARMS
    }

    // Zero-permission SAF audio file picker with persistent read access
    var pendingAudioCallback by remember { mutableStateOf<((String, String) -> Unit)?>(null) }
    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val title = RingtoneHelper.resolveDisplayName(context, uri)
            pendingAudioCallback?.invoke(uri.toString(), title)
        }
        pendingAudioCallback = null
    }

    val requestPickDeviceAudio: ((String, String) -> Unit) -> Unit = { callback ->
        pendingAudioCallback = callback
        audioPickerLauncher.launch(arrayOf("audio/*"))
    }

    // Runtime notification permission (Android 13+) for alarms & bedtime reminders
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    val ensureNotificationPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    // Optional coarse location permission for live local weather
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.enableDeviceLocationWeather()
        }
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && alarms.isNotEmpty()) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val bg = MaterialTheme.colorScheme.background
    val glowTop = if (settings.materialYouEnabled) {
        MaterialTheme.colorScheme.surfaceContainerHigh
    } else if (settings.sleekDarkTheme) {
        Color(0xFF141B29)
    } else {
        Color(0xFFEAEFF8)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(glowTop, bg, bg)))
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            floatingActionButton = {
                when (currentTab) {
                    NocturneTab.ALARMS -> {
                        FloatingActionButton(
                            onClick = {
                                editingAlarm = null
                                showAlarmEditor = true
                            },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.testTag("add_alarm_fab")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add alarm")
                        }
                    }

                    NocturneTab.WORLD -> {
                        FloatingActionButton(
                            onClick = { showAddWorldCitySheet = true },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.testTag("add_city_fab")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add city")
                        }
                    }

                    else -> Unit
                }
            },
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.96f),
                    tonalElevation = 0.dp,
                    modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                ) {
                    NocturneTab.entries.forEach { tab ->
                        val selected = currentTab == tab
                        NavigationBarItem(
                            selected = selected,
                            onClick = { currentTab = tab },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label
                                )
                            },
                            label = {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (currentTab) {
                    NocturneTab.ALARMS -> AlarmsScreen(
                        alarms = alarms,
                        settings = settings,
                        effectiveUse24Hour = effectiveUse24Hour,
                        nowMs = nowMs,
                        weatherState = weatherState,
                        sleepTimerState = sleepTimerState,
                        nowPlaying = nowPlaying,
                        onConnectMusicAccess = { NocturneMediaController.openNotificationAccessSettings(context) },
                        onMusicPrevious = { NocturneMediaController.skipPrevious(context) },
                        onMusicPlayPause = { NocturneMediaController.playPause(context) },
                        onMusicNext = { NocturneMediaController.skipNext(context) },
                        onRefreshWeather = { viewModel.refreshWeather() },
                        onOpenWeatherCityPicker = { showWeatherCitySheet = true },
                        onOpenSleepTimer = { showSleepTimerSheet = true },
                        onOpenBedtimeSettings = { currentTab = NocturneTab.SETTINGS },
                        onAddAlarm = {
                            editingAlarm = null
                            showAlarmEditor = true
                        },
                        onEditAlarm = {
                            editingAlarm = it
                            showAlarmEditor = true
                        },
                        onToggleAlarm = { alarm, enabled ->
                            if (enabled) ensureNotificationPermission()
                            viewModel.toggleAlarm(alarm, enabled)
                        },
                        onToggleAlarmGroup = { groupName, enabled ->
                            if (enabled) ensureNotificationPermission()
                            viewModel.toggleAlarmGroup(groupName, enabled)
                        },
                        onDuplicateAlarm = { original ->
                            ensureNotificationPermission()
                            viewModel.duplicateAlarm(original)
                            coroutineScope.launch {
                                snackbarHostState.currentSnackbarData?.dismiss()
                                snackbarHostState.showSnackbar(
                                    message = if (original.label.isNotBlank()) "Copied \"${original.label}\"" else "Alarm copied",
                                    duration = SnackbarDuration.Short
                                )
                            }
                        },
                        onDeleteAlarm = { deleted ->
                            viewModel.deleteAlarm(deleted)
                            coroutineScope.launch {
                                snackbarHostState.currentSnackbarData?.dismiss()
                                val res = snackbarHostState.showSnackbar(
                                    message = if (deleted.label.isNotBlank()) "Deleted \"${deleted.label}\"" else "Alarm deleted",
                                    actionLabel = "Undo",
                                    duration = SnackbarDuration.Short
                                )
                                if (res == SnackbarResult.ActionPerformed) {
                                    viewModel.restoreAlarm(deleted)
                                }
                            }
                        }
                    )

                    NocturneTab.WORLD -> WorldTimeScreen(
                        cities = worldCities,
                        use24Hour = effectiveUse24Hour,
                        nowMs = nowMs,
                        onAddCity = { showAddWorldCitySheet = true },
                        onRemoveCity = { viewModel.removeWorldCity(it) }
                    )

                    NocturneTab.STOPWATCH -> StopwatchScreen(
                        state = stopwatchState,
                        onStartPause = { viewModel.startPauseStopwatch() },
                        onLap = { viewModel.lapStopwatch() },
                        onReset = { viewModel.resetStopwatch() }
                    )

                    NocturneTab.SETTINGS -> SettingsScreen(
                        settings = settings,
                        effectiveUse24Hour = effectiveUse24Hour,
                        systemIs24Hour = systemIs24Hour,
                        ringtones = systemRingtones,
                        previewingUri = previewingUri,
                        onVolumeChange = { viewModel.setAlarmVolume(it) },
                        onVibrationToggle = { viewModel.setVibrationEnabled(it) },
                        onVibrationPatternChange = { viewModel.setVibrationPattern(it) },
                        onSnoozeDurationChange = { viewModel.setSnoozeDuration(it) },
                        onFollowSystemTimeFormatToggle = { viewModel.setFollowSystemTimeFormat(it) },
                        onUse24HourToggle = { viewModel.setUse24HourFormat(it) },
                        onDefaultRingtoneChange = { uri, title, isCustom ->
                            viewModel.setDefaultRingtone(uri, title, isCustom)
                        },
                        onRequestPickDeviceAudio = requestPickDeviceAudio,
                        onTogglePreview = { viewModel.togglePreviewSound(it) },
                        onStopPreview = { viewModel.stopPreviewSound() },
                        onBedtimeChange = { enabled, hour, minute, mask ->
                            if (enabled) ensureNotificationPermission()
                            viewModel.updateBedtime(enabled, hour, minute, mask)
                        },
                        onOpenWeatherCityPicker = { showWeatherCitySheet = true },
                        onToggleCelsius = { viewModel.setUseCelsius(it) },
                        onToggleDarkTheme = { viewModel.setSleekDarkTheme(it) },
                        onToggleMaterialYou = { viewModel.setMaterialYouEnabled(it) },
                        onToggleHaptics = { viewModel.setHapticsEnabled(it) }
                    )
                }
            }
        }
    }

    if (showAlarmEditor) {
        AlarmEditorSheet(
            initialAlarm = editingAlarm,
            existingGroups = existingGroups,
            defaultRingtoneUri = settings.defaultRingtoneUri,
            defaultRingtoneTitle = settings.defaultRingtoneTitle,
            defaultRingtoneIsCustom = settings.defaultRingtoneIsCustom,
            use24Hour = effectiveUse24Hour,
            hapticsEnabled = settings.hapticsEnabled,
            ringtones = systemRingtones,
            previewingUri = previewingUri,
            onTogglePreview = { viewModel.togglePreviewSound(it) },
            onStopPreview = { viewModel.stopPreviewSound() },
            onRequestPickDeviceAudio = requestPickDeviceAudio,
            onSave = { saved ->
                ensureNotificationPermission()
                viewModel.saveAlarm(saved)
                showAlarmEditor = false
                editingAlarm = null
            },
            onDuplicate = { copy ->
                ensureNotificationPermission()
                viewModel.duplicateAlarm(copy)
                showAlarmEditor = false
                editingAlarm = null
                coroutineScope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(
                        message = if (copy.label.isNotBlank()) "Copied \"${copy.label}\"" else "Alarm copied",
                        duration = SnackbarDuration.Short
                    )
                }
            },
            onDismiss = {
                viewModel.stopPreviewSound()
                showAlarmEditor = false
                editingAlarm = null
            }
        )
    }

    if (showSleepTimerSheet) {
        SleepTimerSheet(
            state = sleepTimerState,
            hapticsEnabled = settings.hapticsEnabled,
            onSelectMinutes = { viewModel.selectSleepTimerMinutes(it) },
            onStart = { mins ->
                ensureNotificationPermission()
                viewModel.startSleepTimer(mins)
            },
            onAddFiveMinutes = { viewModel.addSleepTimerMinutes(5) },
            onCancel = { viewModel.cancelSleepTimer() },
            onDismiss = { showSleepTimerSheet = false }
        )
    }

    if (showAddWorldCitySheet) {
        CityPickerSheet(
            title = "Add World City",
            onSelectCity = { viewModel.addWorldCity(it) },
            onDismiss = { showAddWorldCitySheet = false }
        )
    }

    if (showWeatherCitySheet) {
        CityPickerSheet(
            title = "Weather Location",
            showUseDeviceLocation = true,
            onUseDeviceLocation = {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED
                if (granted) {
                    viewModel.enableDeviceLocationWeather()
                } else {
                    locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                }
            },
            onSelectCity = { viewModel.selectWeatherCity(it) },
            onDismiss = { showWeatherCitySheet = false }
        )
    }
}
