package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAlarm
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.data.WeatherUiState
import com.example.media.NowPlayingState
import com.example.ui.SleepTimerUiState
import com.example.ui.components.GlassCard
import com.example.ui.components.MiniMusicPlayerCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.rememberSystemHaptics
import com.example.ui.components.weatherIconForCode
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.MonoPrecisionFont
import com.example.ui.theme.SkyMoonlight

private const val UNGROUPED_LABEL = "Ungrouped"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmsScreen(
    alarms: List<AlarmEntity>,
    settings: AppSettings,
    effectiveUse24Hour: Boolean,
    nowMs: Long,
    weatherState: WeatherUiState,
    sleepTimerState: SleepTimerUiState,
    nowPlaying: NowPlayingState,
    onConnectMusicAccess: () -> Unit,
    onMusicPrevious: () -> Unit,
    onMusicPlayPause: () -> Unit,
    onMusicNext: () -> Unit,
    onRefreshWeather: () -> Unit,
    onOpenWeatherCityPicker: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenBedtimeSettings: () -> Unit,
    onAddAlarm: () -> Unit,
    onEditAlarm: (AlarmEntity) -> Unit,
    onToggleAlarm: (AlarmEntity, Boolean) -> Unit,
    onToggleAlarmGroup: (String, Boolean) -> Unit,
    onDuplicateAlarm: (AlarmEntity) -> Unit,
    onDeleteAlarm: (AlarmEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = rememberSystemHaptics(settings.hapticsEnabled)
    val nextAlarmTrigger = remember(alarms, nowMs) {
        alarms.filter { it.enabled }
            .minOfOrNull {
                TimeFormatUtils.computeNextTriggerMillis(it.hour, it.minute, it.repeatDaysMask, nowMs)
            }
    }

    // Group alarms cleanly by groupName (named groups sorted alphabetically, ungrouped last)
    val groupedAlarms = remember(alarms) {
        val grouped = alarms.groupBy { it.groupName.trim() }
        val sortedKeys = grouped.keys.sortedWith(
            compareBy<String> { it.isEmpty() }.thenBy { it.lowercase() }
        )
        sortedKeys.map { key -> key to grouped[key].orEmpty() }
    }
    val hasNamedGroups = remember(groupedAlarms) {
        groupedAlarms.any { it.first.isNotEmpty() }
    }
    val collapsedGroups = remember { mutableStateMapOf<String, Boolean>() }
    var selectedFilterGroup by remember { mutableStateOf<String?>(null) }

    // Reset filter if that group no longer exists
    LaunchedEffect(groupedAlarms) {
        val currentFilter = selectedFilterGroup
        if (currentFilter != null && groupedAlarms.none { it.first == currentFilter }) {
            selectedFilterGroup = null
        }
    }

    val visibleGroups = remember(groupedAlarms, selectedFilterGroup) {
        val filter = selectedFilterGroup
        if (filter == null) groupedAlarms else groupedAlarms.filter { it.first == filter }
    }

    val isDark = LocalIsDarkTheme.current
    val titleColor = if (isDark) Color.White else Color.Black
    val primary = MaterialTheme.colorScheme.primary
    val (clockTime, clockSec, clockPeriod) = TimeFormatUtils.formatLocalClockParts(effectiveUse24Hour, nowMs)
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
                        color = titleColor,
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

        // Compact Music Player Card on Main Menu
        item {
            MiniMusicPlayerCard(
                state = nowPlaying,
                onConnectAccess = {
                    haptics.lightTap()
                    onConnectMusicAccess()
                },
                onPrevious = {
                    haptics.lightTap()
                    onMusicPrevious()
                },
                onPlayPause = {
                    haptics.toggle()
                    onMusicPlayPause()
                },
                onNext = {
                    haptics.lightTap()
                    onMusicNext()
                }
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
                    accent = MaterialTheme.colorScheme.secondary,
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
                        effectiveUse24Hour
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
                            text = "Swipe left to delete",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            )
        }

        // Group filter chips (shown when named groups exist)
        if (hasNamedGroups) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GroupFilterPill(
                        label = "All",
                        count = alarms.size,
                        selected = selectedFilterGroup == null,
                        onClick = {
                            haptics.lightTap()
                            selectedFilterGroup = null
                        }
                    )
                    groupedAlarms.forEach { (key, list) ->
                        val title = key.ifEmpty { UNGROUPED_LABEL }
                        GroupFilterPill(
                            label = title,
                            count = list.size,
                            selected = selectedFilterGroup == key,
                            onClick = {
                                haptics.lightTap()
                                selectedFilterGroup = if (selectedFilterGroup == key) null else key
                            }
                        )
                    }
                }
            }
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
                            text = "Tap the + button to set wake-up alarms, assign them to groups, and pick custom audio files.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            visibleGroups.forEach { (groupKey, groupList) ->
                val isCollapsed = collapsedGroups[groupKey] == true
                if (hasNamedGroups) {
                    item(key = "group_header_${groupKey.ifEmpty { "_ungrouped" }}") {
                        AlarmGroupHeaderCard(
                            groupName = groupKey.ifEmpty { UNGROUPED_LABEL },
                            activeCount = groupList.count { it.enabled },
                            totalCount = groupList.size,
                            allEnabled = groupList.any { it.enabled },
                            collapsed = isCollapsed,
                            onToggleExpand = {
                                haptics.lightTap()
                                collapsedGroups[groupKey] = !isCollapsed
                            },
                            onToggleAll = { enableAll ->
                                haptics.toggle()
                                onToggleAlarmGroup(groupKey, enableAll)
                            }
                        )
                    }
                }

                if (!isCollapsed || !hasNamedGroups) {
                    items(groupList, key = { it.id }) { alarm ->
                        SwipeableAlarmItem(
                            alarm = alarm,
                            use24Hour = effectiveUse24Hour,
                            globalVibration = settings.vibrationEnabled,
                            hapticsEnabled = settings.hapticsEnabled,
                            showGroupBadge = !hasNamedGroups && alarm.groupName.isNotBlank(),
                            onClick = { onEditAlarm(alarm) },
                            onToggle = {
                                haptics.toggle()
                                onToggleAlarm(alarm, it)
                            },
                            onDuplicate = {
                                haptics.confirm()
                                onDuplicateAlarm(alarm)
                            },
                            onDelete = {
                                haptics.deleteFeedback()
                                onDeleteAlarm(alarm)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupFilterPill(
    label: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
            else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .height(40.dp)
            .clip(CircleShape)
            .clickable { onClick() }
            .testTag("group_filter_${label.lowercase()}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = "$count",
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
            )
        }
    }
}

@Composable
private fun AlarmGroupHeaderCard(
    groupName: String,
    activeCount: Int,
    totalCount: Int,
    allEnabled: Boolean,
    collapsed: Boolean,
    onToggleExpand: () -> Unit,
    onToggleAll: (Boolean) -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.78f),
        border = BorderStroke(
            1.dp,
            if (allEnabled) primary.copy(alpha = 0.3f) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable { onToggleExpand() }
            .testTag("alarm_group_header_${groupName.lowercase()}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.FolderOpen,
                    contentDescription = null,
                    tint = if (allEnabled) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(
                        text = groupName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$activeCount of $totalCount active",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (activeCount > 0) primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Switch(
                    checked = allEnabled,
                    onCheckedChange = onToggleAll,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                        checkedTrackColor = primary
                    ),
                    modifier = Modifier.testTag("alarm_group_switch_${groupName.lowercase()}")
                )
                Icon(
                    imageVector = if (collapsed) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
                    contentDescription = if (collapsed) "Expand group" else "Collapse group",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableAlarmItem(
    alarm: AlarmEntity,
    use24Hour: Boolean,
    globalVibration: Boolean,
    hapticsEnabled: Boolean,
    showGroupBadge: Boolean,
    onClick: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    val haptics = rememberSystemHaptics(hapticsEnabled)
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                haptics.deleteFeedback()
                onDelete()
                true
            } else {
                false
            }
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        enableDismissFromEndToStart = true,
        backgroundContent = {
            val isDeleting = dismissState.targetValue == SwipeToDismissBoxValue.EndToStart
            val bgColor by animateColorAsState(
                targetValue = if (isDeleting) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.error.copy(alpha = 0.25f),
                label = "swipe_delete_bg"
            )
            val contentTint = if (isDeleting) MaterialTheme.colorScheme.onError
            else MaterialTheme.colorScheme.error

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(24.dp))
                    .background(bgColor)
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete alarm",
                        tint = contentTint,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "Delete",
                        style = MaterialTheme.typography.labelLarge,
                        color = contentTint
                    )
                }
            }
        },
        modifier = Modifier.testTag("swipe_alarm_${alarm.id}")
    ) {
        AlarmRowCard(
            alarm = alarm,
            use24Hour = use24Hour,
            globalVibration = globalVibration,
            showGroupBadge = showGroupBadge,
            onClick = onClick,
            onToggle = onToggle,
            onDuplicate = onDuplicate,
            onDelete = onDelete
        )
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
    showGroupBadge: Boolean,
    onClick: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onDuplicate: () -> Unit,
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
                        if (showGroupBadge) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.tertiaryContainer
                            ) {
                                Text(
                                    text = alarm.groupName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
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

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onDuplicate,
                        modifier = Modifier.testTag("alarm_copy_${alarm.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Copy alarm",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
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
}
