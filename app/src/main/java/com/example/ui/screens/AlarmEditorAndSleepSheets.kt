package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alarm.RingtoneOption
import com.example.data.AlarmEntity
import com.example.data.TimeFormatUtils
import com.example.ui.SleepTimerUiState
import com.example.ui.components.DayChipRow
import com.example.ui.components.RingtonePickerSheet
import com.example.ui.components.rememberSystemHaptics
import com.example.ui.theme.MonoPrecisionFont
import com.example.ui.theme.SkyMoonlight
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmEditorSheet(
    initialAlarm: AlarmEntity?,
    existingGroups: List<String>,
    defaultRingtoneUri: String,
    defaultRingtoneTitle: String,
    defaultRingtoneIsCustom: Boolean,
    use24Hour: Boolean,
    hapticsEnabled: Boolean,
    ringtones: List<RingtoneOption>,
    previewingUri: String?,
    onTogglePreview: (String) -> Unit,
    onStopPreview: () -> Unit,
    onRequestPickDeviceAudio: (onPicked: (uri: String, title: String) -> Unit) -> Unit,
    onSave: (AlarmEntity) -> Unit,
    onDuplicate: ((AlarmEntity) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = rememberSystemHaptics(hapticsEnabled)
    val timeState = rememberTimePickerState(
        initialHour = initialAlarm?.hour ?: 7,
        initialMinute = initialAlarm?.minute ?: 0,
        is24Hour = use24Hour
    )
    var didInitTime by remember { mutableStateOf(false) }
    LaunchedEffect(timeState.hour, timeState.minute) {
        if (didInitTime) {
            haptics.clockTick()
        } else {
            didInitTime = true
        }
    }
    var label by remember { mutableStateOf(initialAlarm?.label.orEmpty()) }
    var groupName by remember { mutableStateOf(initialAlarm?.groupName.orEmpty()) }
    val groupSuggestions = remember(existingGroups) {
        (listOf("Morning", "Work", "Fitness", "Evening") + existingGroups)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
    }
    var repeatMask by remember { mutableIntStateOf(initialAlarm?.repeatDaysMask ?: 0) }
    var vibrate by remember { mutableStateOf(initialAlarm?.vibrate ?: true) }
    var ringtoneUri by remember { mutableStateOf(initialAlarm?.ringtoneUri ?: defaultRingtoneUri) }
    var ringtoneTitle by remember { mutableStateOf(initialAlarm?.ringtoneTitle ?: defaultRingtoneTitle) }
    var isCustomAudio by remember { mutableStateOf(initialAlarm?.isCustomAudio ?: defaultRingtoneIsCustom) }
    var showRingtoneSheet by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = {
            onStopPreview()
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (initialAlarm == null) "New Alarm" else "Edit Alarm",
                    style = MaterialTheme.typography.headlineMedium
                )
                IconButton(onClick = {
                    onStopPreview()
                    onDismiss()
                }) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }

            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                TimePicker(
                    state = timeState,
                    colors = TimePickerDefaults.colors(
                        clockDialColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        selectorColor = MaterialTheme.colorScheme.primary,
                        timeSelectorSelectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        timeSelectorSelectedContentColor = MaterialTheme.colorScheme.primary,
                        timeSelectorUnselectedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                )
            }

            OutlinedTextField(
                value = label,
                onValueChange = { label = it },
                label = { Text("Label") },
                placeholder = { Text("Morning run, Work, Flight...") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("alarm_label_input")
            )

            // Optional alarm group
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = groupName,
                    onValueChange = { groupName = it },
                    label = { Text("Group (optional)") },
                    placeholder = { Text("Morning, Work, Fitness...") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("alarm_group_input")
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    groupSuggestions.forEach { suggestion ->
                        val selected = groupName.trim().equals(suggestion, ignoreCase = true)
                        FilterChip(
                            selected = selected,
                            onClick = {
                                haptics.lightTap()
                                groupName = if (selected) "" else suggestion
                            },
                            label = { Text(suggestion, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }
            }

            // Repeat days
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Repeat", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = TimeFormatUtils.formatRepeatDays(repeatMask),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                DayChipRow(
                    mask = repeatMask,
                    onToggleDay = {
                        haptics.lightTap()
                        repeatMask = TimeFormatUtils.toggleDay(repeatMask, it)
                    }
                )
            }

            // Ringtone + Device audio picker trigger
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { showRingtoneSheet = true }
                    .testTag("alarm_ringtone_row")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isCustomAudio) Icons.Rounded.AudioFile else Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Alarm Sound", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = if (isCustomAudio) "$ringtoneTitle (Custom Audio)" else ringtoneTitle,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            // Direct quick button to pick custom audio from device
            OutlinedButton(
                onClick = {
                    onRequestPickDeviceAudio { uri, title ->
                        ringtoneUri = uri
                        ringtoneTitle = title
                        isCustomAudio = true
                    }
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("alarm_pick_device_audio_button")
            ) {
                Icon(Icons.Rounded.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Pick Personalized Audio from Device")
            }

            // Vibrate row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Rounded.Vibration, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Vibrate with alarm", style = MaterialTheme.typography.titleMedium)
                }
                Switch(
                    checked = vibrate,
                    onCheckedChange = {
                        haptics.toggle()
                        vibrate = it
                    },
                    modifier = Modifier.testTag("alarm_vibrate_switch")
                )
            }

            Button(
                onClick = {
                    haptics.confirm()
                    onStopPreview()
                    onSave(
                        AlarmEntity(
                            id = initialAlarm?.id ?: 0,
                            hour = timeState.hour,
                            minute = timeState.minute,
                            label = label.trim(),
                            enabled = true,
                            repeatDaysMask = repeatMask,
                            ringtoneUri = ringtoneUri,
                            ringtoneTitle = ringtoneTitle,
                            isCustomAudio = isCustomAudio,
                            vibrate = vibrate,
                            groupName = groupName.trim()
                        )
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_alarm_button"),
                shape = RoundedCornerShape(27.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text(
                    text = if (initialAlarm == null) "Save Alarm" else "Update Alarm",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            if (initialAlarm != null && onDuplicate != null) {
                OutlinedButton(
                    onClick = {
                        haptics.confirm()
                        onStopPreview()
                        onDuplicate(
                            AlarmEntity(
                                id = 0,
                                hour = timeState.hour,
                                minute = timeState.minute,
                                label = label.trim(),
                                enabled = true,
                                repeatDaysMask = repeatMask,
                                ringtoneUri = ringtoneUri,
                                ringtoneTitle = ringtoneTitle,
                                isCustomAudio = isCustomAudio,
                                vibrate = vibrate,
                                groupName = groupName.trim()
                            )
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("editor_copy_alarm_button"),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Copy as New Alarm")
                }
            }
        }
    }

    if (showRingtoneSheet) {
        RingtonePickerSheet(
            title = "Choose Alarm Sound",
            ringtones = ringtones,
            selectedUri = ringtoneUri,
            selectedTitle = ringtoneTitle,
            selectedIsCustom = isCustomAudio,
            previewingUri = previewingUri,
            onTogglePreview = onTogglePreview,
            onPickFromDevice = {
                onRequestPickDeviceAudio { uri, title ->
                    ringtoneUri = uri
                    ringtoneTitle = title
                    isCustomAudio = true
                }
            },
            onSelectRingtone = { uri, title, custom ->
                ringtoneUri = uri
                ringtoneTitle = title
                isCustomAudio = custom
            },
            onDismiss = {
                onStopPreview()
                showRingtoneSheet = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SleepTimerSheet(
    state: SleepTimerUiState,
    hapticsEnabled: Boolean,
    onSelectMinutes: (Int) -> Unit,
    onStart: (Int) -> Unit,
    onAddFiveMinutes: () -> Unit,
    onCancel: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = rememberSystemHaptics(hapticsEnabled)
    val presets = listOf(5, 15, 30, 45, 60, 90)
    val progress = if (state.running && state.totalMillis > 0L) {
        (state.remainingMillis.toFloat() / state.totalMillis.toFloat()).coerceIn(0f, 1f)
    } else 1f
    val trackColor = MaterialTheme.colorScheme.outlineVariant

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.NightsStay, contentDescription = null, tint = SkyMoonlight)
                    Text("Sleep Timer", style = MaterialTheme.typography.headlineMedium)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }

            // Circular sleep dial
            Box(
                modifier = Modifier.size(210.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 12.dp.toPx()
                    val diameter = size.minDimension - stroke
                    val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = Size(diameter, diameter),
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = SkyMoonlight,
                        startAngle = -90f,
                        sweepAngle = 360f * progress,
                        useCenter = false,
                        topLeft = topLeft,
                        size = Size(diameter, diameter),
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (state.running) {
                            TimeFormatUtils.formatDurationHms(state.remainingMillis)
                        } else {
                            "${state.selectedMinutes}:00"
                        },
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontFamily = MonoPrecisionFont,
                            fontSize = 38.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (state.running) "Pauses audio when done" else "Duration",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (!state.running) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.take(3).forEach { mins ->
                        FilterChip(
                            selected = state.selectedMinutes == mins,
                            onClick = {
                                haptics.lightTap()
                                onSelectMinutes(mins)
                            },
                            label = { Text("${mins}m") },
                            modifier = Modifier.weight(1f),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = SkyMoonlight
                            )
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.drop(3).forEach { mins ->
                        FilterChip(
                            selected = state.selectedMinutes == mins,
                            onClick = {
                                haptics.lightTap()
                                onSelectMinutes(mins)
                            },
                            label = { Text("${mins}m") },
                            modifier = Modifier.weight(1f),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = SkyMoonlight
                            )
                        )
                    }
                }

                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Custom duration", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${state.selectedMinutes} min", style = MaterialTheme.typography.labelLarge, color = SkyMoonlight)
                    }
                    Slider(
                        value = state.selectedMinutes.toFloat(),
                        onValueChange = {
                            val next = it.roundToInt()
                            if (next != state.selectedMinutes) haptics.clockTick()
                            onSelectMinutes(next)
                        },
                        valueRange = 5f..120f,
                        colors = SliderDefaults.colors(
                            thumbColor = SkyMoonlight,
                            activeTrackColor = SkyMoonlight
                        )
                    )
                }

                Button(
                    onClick = {
                        haptics.confirm()
                        onStart(state.selectedMinutes)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("start_sleep_timer_button"),
                    shape = RoundedCornerShape(27.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SkyMoonlight,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    )
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Start Sleep Timer", style = MaterialTheme.typography.titleMedium)
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onAddFiveMinutes,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("sleep_timer_plus_five"),
                        shape = RoundedCornerShape(26.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("+5 min")
                    }
                    Button(
                        onClick = onCancel,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("cancel_sleep_timer_button"),
                        shape = RoundedCornerShape(26.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        )
                    ) {
                        Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Stop")
                    }
                }
            }
        }
    }
}
