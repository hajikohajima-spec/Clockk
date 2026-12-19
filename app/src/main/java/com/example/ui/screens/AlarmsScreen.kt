package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAlarm
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AlarmEntity
import com.example.data.AppSettings
import com.example.data.TimeFormatUtils
import com.example.data.WeatherSnapshot
import com.example.data.WeatherUiState
import com.example.ui.SleepTimerUiState
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.weatherIconForCode
import com.example.ui.theme.MonoPrecisionFont
import com.example.ui.theme.SkyMoonlight

@Composable
fun AlarmsScreen(
    alarms: List<AlarmEntity>,
    settings: AppSettings,
    nowMs: Long,
    weatherState: WeatherUiState,
    sleepTimerState: SleepTimerUiState,
    onRefreshWeather: () -> Unit,
    onOpenWeatherCityPicker: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenBedtimeSettings: () -> Unit,
    onAddAlarm: () -> Unit,
    onEditAlarm: (AlarmEntity) -> Unit,
    onToggleAlarm: (AlarmEntity, Boolean) -> Unit,
    onDeleteAlarm: (AlarmEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val nextAlarmTrigger = remember(alarms, nowMs) {
        alarms.filter { it.enabled }
            .minOfOrNull {
                TimeFormatUtils.computeNextTriggerMillis(it.hour, it.minute, it.repeatDaysMask, nowMs)
            }
    }

    val primary = MaterialTheme.colorScheme.primary
    val (clockTime, clockSec, clockPeriod) = TimeFormatUtils.formatLocalClockParts(settings.use24HourFormat, nowMs)
    val dateLabel = TimeFormatUtils.formatFullDate(nowMs)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("alarms_list"),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top header bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "NOCTURNE",
                        style = MaterialTheme.typography.labelMedium,
                        color = primary,
                        letterSpacing = 2.4.sp
                    )
                    Text(
                        text = dateLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Live Sleep Timer pill
                Surface(
                    shape = CircleShape,
                    color = if (sleepTimerState.running) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    border = BorderStroke(
                        1.dp,
                        if (sleepTimerState.running) SkyMoonlight.copy(alpha = 0.55f)
                        else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { onOpenSleepTimer() }
                        .testTag("header_sleep_timer_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = "Sleep Timer",
                            tint = if (sleepTimerState.running) SkyMoonlight else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (sleepTimerState.running) {
                                TimeFormatUtils.formatDurationHms(sleepTimerState.remainingMillis)
                            } else {
                                "Sleep"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = if (sleepTimerState.running) MonoPrecisionFont else MaterialTheme.typography.labelLarge.fontFamily
                            ),
                            color = if (sleepTimerState.running) SkyMoonlight else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Atmospheric Hero Clock
        item {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(primary.copy(alpha = 0.16f), Color.Transparent),
                                center = Offset(size.width * 0.85f, size.height * 0.25f),
                                radius = size.width * 0.72f
                            )
                        )
                    },
                accentBorder = primary.copy(alpha = 0.22f),
                containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.94f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 22.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = clockTime,
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontSize = 64.sp,
                                    lineHeight = 64.sp,
                                    fontWeight = FontWeight.Light
                                ),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Column(
                                modifier = Modifier.padding(start = 8.dp, bottom = 9.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                if (clockPeriod.isNotEmpty()) {
                                    Text(
                                        text = clockPeriod,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = primary
                                    )
                                }
                                Text(
                                    text = ":$clockSec",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(
                                    if (nextAlarmTrigger != null) primary else MaterialTheme.colorScheme.outline,
                                    CircleShape
                                )
                        )
                        Text(
                            text = if (nextAlarmTrigger != null) {
                                "Next alarm in ${TimeFormatUtils.formatCountdown(nextAlarmTrigger, nowMs)}"
                            } else {
                                "No active alarm scheduled"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (nextAlarmTrigger != null) primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Live Weather Card on Main Screen
        item {
            WeatherHeroCard(
                weatherState = weatherState,
                onRefresh = onRefreshWeather,
                onChangeCity = onOpenWeatherCityPicker
            )
        }

        // Quick Strip: Sleep Timer & Bedtime Reminder
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                QuickNightCard(
                    icon = Icons.Rounded.Timer,
                    title = "Sleep Timer",
                    value = if (sleepTimerState.running) {
                        TimeFormatUtils.formatDurationHms(sleepTimerState.remainingMillis)
                    } else {
                        "${sleepTimerState.selectedMinutes} min"
                    },
                    subtitle = if (sleepTimerState.running) "Counting down" else "Fade audio & rest",
                    accent = SkyMoonlight,
                    active = sleepTimerState.running,
                    onClick = onOpenSleepTimer,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_sleep_timer_card")
                )

                QuickNightCard(
                    icon = Icons.Rounded.Bedtime,
                    title = "Bedtime",
                    value = TimeFormatUtils.formatTimeInline(
                        settings.bedtimeHour,
                        settings.bedtimeMinute,
                        settings.use24HourFormat
                    ),
                    subtitle = if (settings.bedtimeEnabled) {
                        "Remind ${TimeFormatUtils.formatMinutesUntilBedtime(settings.bedtimeHour, settings.bedtimeMinute)}"
                    } else {
                        "Reminder off"
                    },
                    accent = MaterialTheme.colorScheme.tertiary,
                    active = settings.bedtimeEnabled,
                    onClick = onOpenBedtimeSettings,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_bedtime_card")
                )
            }
        }

        // Alarms section header
        item {
            Spacer(modifier = Modifier.height(4.dp))
            SectionHeader(
                title = "Alarms (${alarms.count { it.enabled }} active)",
                trailing = {
                    if (alarms.isNotEmpty()) {
                        Text(
                            text = "Snooze ${settings.snoozeDurationMinutes}m",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            )
        }

        if (alarms.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp, horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(56.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.AddAlarm,
                                    contentDescription = null,
                                    tint = primary,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                        Text(
                            text = "No alarms yet",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Tap the + button to set a wake-up alarm with custom ringtones or your own audio files.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(alarms, key = { it.id }) { alarm ->
                AlarmRowCard(
                    alarm = alarm,
                    use24Hour = settings.use24HourFormat,
                    globalVibration = settings.vibrationEnabled,
                    onClick = { onEditAlarm(alarm) },
                    onToggle = { onToggleAlarm(alarm, it) },
                    onDelete = { onDeleteAlarm(alarm) }
                )
            }
        }
    }
}

@Composable
private fun WeatherHeroCard(
    weatherState: WeatherUiState,
    onRefresh: () -> Unit,
    onChangeCity: () -> Unit
) {
    val snapshot = when (weatherState) {
        is WeatherUiState.Success -> weatherState.snapshot
        is WeatherUiState.Error -> weatherState.lastSnapshot
        WeatherUiState.Loading -> null
    }
    val unitSuffix = if (snapshot?.isCelsius == true) "°C" else "°F"
    val windUnit = if (snapshot?.isCelsius == true) "km/h" else "mph"

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("weather_card"),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        accentBorder = MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.48f),
                            Color.Transparent
                        )
                    )
                )
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            when {
                weatherState is WeatherUiState.Loading && snapshot == null -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = "Fetching live weather updates...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                snapshot != null -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onChangeCity() }
                                    .padding(vertical = 4.dp, horizontal = 2.dp)
                                    .testTag("weather_city_button")
                            ) {
                                Icon(
                                    Icons.Rounded.LocationOn,
                                    contentDescription = "Change weather location",
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = snapshot.cityName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            IconButton(
                                onClick = onRefresh,
                                modifier = Modifier.testTag("weather_refresh_button")
                            ) {
                                Icon(
                                    Icons.Rounded.Refresh,
                                    contentDescription = "Refresh weather",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = weatherIconForCode(snapshot.weatherCode, snapshot.isDay),
                                    contentDescription = snapshot.conditionLabel,
                                    tint = if (snapshot.isDay) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(36.dp)
                                )
                                Row(verticalAlignment = Alignment.Top) {
                                    Text(
                                        text = "${snapshot.temperature}",
                                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Normal),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = unitSuffix,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = snapshot.conditionLabel,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "H ${snapshot.high}° · L ${snapshot.low}°",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.WaterDrop,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "${snapshot.humidity}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Air,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "${snapshot.windSpeed} $windUnit",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                else -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Weather unavailable",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Check connection or pick a city",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = onRefresh) {
                            Icon(
                                Icons.Rounded.Refresh,
                                contentDescription = "Retry weather",
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickNightCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    value: String,
    subtitle: String,
    accent: Color,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val border by animateColorAsState(
        targetValue = if (active) accent.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "quick_card_border"
    )
    GlassCard(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .clickable { onClick() },
        accentBorder = border,
        containerColor = if (active) accent.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (active) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (active) accent else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AlarmRowCard(
    alarm: AlarmEntity,
    use24Hour: Boolean,
    globalVibration: Boolean,
    onClick: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit
) {
    val (timeText, periodText) = TimeFormatUtils.formatTime(alarm.hour, alarm.minute, use24Hour)
    val contentAlpha = if (alarm.enabled) 1f else 0.52f
    val borderColor by animateColorAsState(
        targetValue = if (alarm.enabled) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
        } else {
            MaterialTheme.colorScheme.outlineVariant
        },
        label = "alarm_border"
    )

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable { onClick() }
            .testTag("alarm_card_${alarm.id}"),
        accentBorder = borderColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 12.dp, top = 14.dp, bottom = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha)
                    )
                    if (periodText.isNotEmpty()) {
                        Text(
                            text = periodText,
                            style = MaterialTheme.typography.labelLarge,
                            color = (if (alarm.enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                                .copy(alpha = contentAlpha),
                            modifier = Modifier.padding(start = 6.dp, bottom = 6.dp)
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(
                        checked = alarm.enabled,
                        onCheckedChange = onToggle,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                            checkedTrackColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.testTag("alarm_switch_${alarm.id}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (alarm.label.isNotBlank()) {
                            Text(
                                text = alarm.label,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "·",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = TimeFormatUtils.formatRepeatDays(alarm.repeatDaysMask),
                            style = MaterialTheme.typography.bodySmall,
                            color = (if (alarm.enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                                .copy(alpha = contentAlpha)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (alarm.isCustomAudio) Icons.Rounded.AudioFile else Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = contentAlpha),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = alarm.ringtoneTitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = contentAlpha),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (alarm.vibrate && globalVibration) {
                            Icon(
                                imageVector = Icons.Rounded.Vibration,
                                contentDescription = "Vibrate enabled",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = contentAlpha),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("alarm_delete_${alarm.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete alarm",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
