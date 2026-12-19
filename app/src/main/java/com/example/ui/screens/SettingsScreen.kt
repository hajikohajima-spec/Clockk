package com.example.ui.screens

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ScreenLockPortrait
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alarm.RingtoneOption
import com.example.data.AppSettings
import com.example.data.TimeFormatUtils
import com.example.data.VibrationPattern
import com.example.ui.components.DayChipRow
import com.example.ui.components.GlassCard
import com.example.ui.components.RingtonePickerSheet
import com.example.ui.components.SectionHeader
import com.example.ui.components.rememberSystemHaptics
import com.example.ui.theme.LocalIsDarkTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    effectiveUse24Hour: Boolean,
    systemIs24Hour: Boolean,
    ringtones: List<RingtoneOption>,
    previewingUri: String?,
    onVolumeChange: (Int) -> Unit,
    onVibrationToggle: (Boolean) -> Unit,
    onVibrationPatternChange: (VibrationPattern) -> Unit,
    onSnoozeDurationChange: (Int) -> Unit,
    onFollowSystemTimeFormatToggle: (Boolean) -> Unit,
    onUse24HourToggle: (Boolean) -> Unit,
    onDefaultRingtoneChange: (uri: String, title: String, isCustom: Boolean) -> Unit,
    onRequestPickDeviceAudio: (onPicked: (uri: String, title: String) -> Unit) -> Unit,
    onTogglePreview: (String) -> Unit,
    onStopPreview: () -> Unit,
    onBedtimeChange: (enabled: Boolean, hour: Int, minute: Int, daysMask: Int) -> Unit,
    onOpenWeatherCityPicker: () -> Unit,
    onToggleCelsius: (Boolean) -> Unit,
    onToggleDarkTheme: (Boolean) -> Unit,
    onToggleMaterialYou: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val titleColor = if (isDark) Color.White else Color.Black
    val haptics = rememberSystemHaptics(settings.hapticsEnabled)
    val primary = MaterialTheme.colorScheme.primary
    val snoozeOptions = listOf(5, 10, 15, 20, 30)

    var showDefaultRingtoneSheet by remember { mutableStateOf(false) }
    var showBedtimeTimeDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("settings_list"),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "PREFERENCES",
                    style = MaterialTheme.typography.labelMedium,
                    color = titleColor,
                    letterSpacing = 2.2.sp
                )
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineLarge,
                    color = titleColor
                )
            }
        }

        // Sound & Alerts
        item { SectionHeader(title = "Sound, Volume & Snooze") }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    // Alarm volume slider
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = primary)
                                Text("Alarm Volume", style = MaterialTheme.typography.titleMedium)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "${settings.alarmVolume}%",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = primary
                                )
                                IconButton(
                                    onClick = { onTogglePreview(settings.defaultRingtoneUri) },
                                    modifier = Modifier.testTag("settings_volume_preview_button")
                                ) {
                                    val playing = previewingUri == settings.defaultRingtoneUri
                                    Icon(
                                        imageVector = if (playing) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                        contentDescription = if (playing) "Stop preview" else "Test volume",
                                        tint = primary
                                    )
                                }
                            }
                        }
                        Slider(
                            value = settings.alarmVolume.toFloat(),
                            onValueChange = {
                                val next = it.toInt()
                                if (next / 5 != settings.alarmVolume / 5) haptics.clockTick()
                                onVolumeChange(next)
                            },
                            valueRange = 0f..100f,
                            colors = SliderDefaults.colors(
                                thumbColor = primary,
                                activeTrackColor = primary
                            ),
                            modifier = Modifier.testTag("settings_volume_slider")
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // System Haptics toggle (follows device system touch vibration)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.TouchApp, contentDescription = null, tint = primary)
                            Column {
                                Text("Alarm & Time Haptics", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Follows your system touch vibration setting",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = settings.hapticsEnabled,
                            onCheckedChange = {
                                onToggleHaptics(it)
                                if (it) haptics.confirm()
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                checkedTrackColor = primary
                            ),
                            modifier = Modifier.testTag("settings_haptics_switch")
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Vibration toggle + pattern
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.Vibration, contentDescription = null, tint = primary)
                                Column {
                                    Text("Vibration", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = if (settings.vibrationEnabled) settings.vibrationPattern.label else "Off",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = settings.vibrationEnabled,
                                onCheckedChange = onVibrationToggle,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                    checkedTrackColor = primary
                                ),
                                modifier = Modifier.testTag("settings_vibration_switch")
                            )
                        }

                        if (settings.vibrationEnabled) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                VibrationPattern.entries.forEach { pattern ->
                                    val selected = settings.vibrationPattern == pattern
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surfaceContainerHigh,
                                        border = androidx.compose.foundation.BorderStroke(
                                            1.dp,
                                            if (selected) primary.copy(alpha = 0.6f)
                                            else MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable {
                                                haptics.lightTap()
                                                onVibrationPatternChange(pattern)
                                            }
                                    ) {
                                        androidx.compose.foundation.layout.Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 4.dp)
                                        ) {
                                            Text(
                                                text = pattern.label.substringAfter(" "),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (selected) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Snooze Duration
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.Snooze, contentDescription = null, tint = primary)
                            Text("Snooze Duration", style = MaterialTheme.typography.titleMedium)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            snoozeOptions.forEach { mins ->
                                val selected = settings.snoozeDurationMinutes == mins
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = androidx.compose.foundation.BorderStroke(
                                        1.dp,
                                        if (selected) primary.copy(alpha = 0.6f)
                                        else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            haptics.lightTap()
                                            onSnoozeDurationChange(mins)
                                        }
                                        .testTag("snooze_option_$mins")
                                ) {
                                    androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "${mins}m",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Default Ringtone row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showDefaultRingtoneSheet = true }
                            .padding(vertical = 4.dp)
                            .testTag("settings_default_ringtone_row"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (settings.defaultRingtoneIsCustom) Icons.Rounded.AudioFile else Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = primary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Default Ringtone", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = settings.defaultRingtoneTitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // Bedtime Reminder
        item { SectionHeader(title = "Bedtime Reminder") }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Bedtime, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                            Column {
                                Text("Evening Notification", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Reminds you to wind down and start your sleep timer",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = settings.bedtimeEnabled,
                            onCheckedChange = { enabled ->
                                onBedtimeChange(enabled, settings.bedtimeHour, settings.bedtimeMinute, settings.bedtimeDaysMask)
                            },
                            modifier = Modifier.testTag("settings_bedtime_switch")
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showBedtimeTimeDialog = true }
                            .padding(vertical = 4.dp)
                            .testTag("settings_bedtime_time_row"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Reminder Time", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = TimeFormatUtils.formatTimeInline(
                                settings.bedtimeHour,
                                settings.bedtimeMinute,
                                effectiveUse24Hour
                            ),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }

                    DayChipRow(
                        mask = settings.bedtimeDaysMask,
                        onToggleDay = { idx ->
                            val newMask = TimeFormatUtils.toggleDay(settings.bedtimeDaysMask, idx)
                            onBedtimeChange(settings.bedtimeEnabled, settings.bedtimeHour, settings.bedtimeMinute, newMask)
                        }
                    )
                }
            }
        }

        // Weather, Display & Widget
        item { SectionHeader(title = "Weather, Display & Widget") }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onOpenWeatherCityPicker() }
                            .padding(vertical = 4.dp)
                            .testTag("settings_weather_city_row"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Weather Location", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = settings.weatherCityName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Rounded.Thermostat, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Text("Use Celsius (°C)", style = MaterialTheme.typography.titleMedium)
                        }
                        Switch(
                            checked = settings.useCelsius,
                            onCheckedChange = onToggleCelsius,
                            modifier = Modifier.testTag("settings_celsius_switch")
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Schedule, contentDescription = null, tint = primary)
                            Column {
                                Text("Use Device Time Format", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Detected: ${if (systemIs24Hour) "24-hour" else "12-hour"} format",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = settings.followSystemTimeFormat,
                            onCheckedChange = {
                                haptics.toggle()
                                onFollowSystemTimeFormatToggle(it)
                            },
                            modifier = Modifier.testTag("settings_follow_system_time_switch")
                        )
                    }

                    if (!settings.followSystemTimeFormat) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Icon(Icons.Rounded.Schedule, contentDescription = null, tint = primary)
                                Text("24-Hour Format", style = MaterialTheme.typography.titleMedium)
                            }
                            Switch(
                                checked = settings.use24HourFormat,
                                onCheckedChange = {
                                    haptics.toggle()
                                    onUse24HourToggle(it)
                                },
                                modifier = Modifier.testTag("settings_24h_switch")
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Rounded.DarkMode, contentDescription = null, tint = primary)
                            Text("Sleek Dark Mode", style = MaterialTheme.typography.titleMedium)
                        }
                        Switch(
                            checked = settings.sleekDarkTheme,
                            onCheckedChange = onToggleDarkTheme,
                            modifier = Modifier.testTag("settings_dark_mode_switch")
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    val supportsDynamic = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Palette, contentDescription = null, tint = primary)
                            Column {
                                Text("Material You Theme", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = if (supportsDynamic) "Adapt colors to your wallpaper"
                                    else "Requires Android 12 or newer",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = settings.materialYouEnabled && supportsDynamic,
                            enabled = supportsDynamic,
                            onCheckedChange = onToggleMaterialYou,
                            modifier = Modifier.testTag("settings_material_you_switch")
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { pinWorldTimeWidget(context) }
                            .padding(vertical = 4.dp)
                            .testTag("settings_pin_widget_row"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Widgets, contentDescription = null, tint = primary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("World Time Widget", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Pin quick timezone checks to your home screen",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    val canFullScreen = remember(context) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                            nm.canUseFullScreenIntent()
                        } else {
                            true
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                haptics.lightTap()
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                                    runCatching {
                                        val intent = Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
                                            data = Uri.parse("package:${context.packageName}")
                                        }
                                        context.startActivity(intent)
                                    }
                                }
                            }
                            .padding(vertical = 4.dp)
                            .testTag("settings_lock_screen_wake_row"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.ScreenLockPortrait, contentDescription = null, tint = primary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Wake Screen on Lock", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = if (canFullScreen) "Enabled · Alarms light up locked screen"
                                else "Tap to allow full-screen alarms when locked",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (canFullScreen) MaterialTheme.colorScheme.onSurfaceVariant
                                else MaterialTheme.colorScheme.primary
                            )
                        }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }

    if (showDefaultRingtoneSheet) {
        RingtonePickerSheet(
            title = "Default Alarm Sound",
            ringtones = ringtones,
            selectedUri = settings.defaultRingtoneUri,
            selectedTitle = settings.defaultRingtoneTitle,
            selectedIsCustom = settings.defaultRingtoneIsCustom,
            previewingUri = previewingUri,
            onTogglePreview = onTogglePreview,
            onPickFromDevice = {
                onRequestPickDeviceAudio { uri, title ->
                    onDefaultRingtoneChange(uri, title, true)
                }
            },
            onSelectRingtone = { uri, title, custom ->
                onDefaultRingtoneChange(uri, title, custom)
            },
            onDismiss = {
                onStopPreview()
                showDefaultRingtoneSheet = false
            }
        )
    }

    if (showBedtimeTimeDialog) {
        val pickerState = rememberTimePickerState(
            initialHour = settings.bedtimeHour,
            initialMinute = settings.bedtimeMinute,
            is24Hour = effectiveUse24Hour
        )
        var didInitBedtime by remember { mutableStateOf(false) }
        LaunchedEffect(pickerState.hour, pickerState.minute) {
            if (didInitBedtime) {
                haptics.clockTick()
            } else {
                didInitBedtime = true
            }
        }
        AlertDialog(
            onDismissRequest = { showBedtimeTimeDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text("Bedtime Reminder Time") },
            text = { TimePicker(state = pickerState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        haptics.confirm()
                        onBedtimeChange(true, pickerState.hour, pickerState.minute, settings.bedtimeDaysMask)
                        showBedtimeTimeDialog = false
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showBedtimeTimeDialog = false }) { Text("Cancel") }
            }
        )
    }
}
