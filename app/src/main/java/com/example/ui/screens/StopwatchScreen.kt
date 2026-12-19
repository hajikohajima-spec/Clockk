package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.TimeFormatUtils
import com.example.ui.StopwatchUiState
import com.example.ui.components.GlassCard
import com.example.ui.theme.CoralLapSlow
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.MintLapFast
import com.example.ui.theme.MonoPrecisionFont
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun StopwatchScreen(
    state: StopwatchUiState,
    onStartPause: () -> Unit,
    onLap: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (mainText, fracText) = TimeFormatUtils.formatStopwatchMillis(state.elapsedMillis)
    val isDark = LocalIsDarkTheme.current
    val titleColor = if (isDark) Color.White else Color.Black
    val primary = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.outlineVariant
    val tickColor = MaterialTheme.colorScheme.onSurfaceVariant

    val (fastestLap, slowestLap) = remember(state.laps) {
        if (state.laps.size < 2) null to null
        else {
            val min = state.laps.minByOrNull { it.lapMillis }?.number
            val max = state.laps.maxByOrNull { it.lapMillis }?.number
            min to max
        }
    }

    val sweepFraction = ((state.elapsedMillis % 60_000L) / 60_000f)

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "CHRONOGRAPH",
                    style = MaterialTheme.typography.labelMedium,
                    color = titleColor,
                    letterSpacing = 2.2.sp
                )
                Text(
                    text = "Stopwatch",
                    style = MaterialTheme.typography.headlineLarge,
                    color = titleColor
                )
            }
            if (state.laps.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "${state.laps.size} laps",
                        style = MaterialTheme.typography.labelMedium,
                        color = primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Chronograph Dial
        Box(
            modifier = Modifier.size(276.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val radius = size.minDimension / 2f - 16.dp.toPx()

                // Ambient glow
                if (state.running) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(primary.copy(alpha = 0.14f), Color.Transparent),
                            center = center,
                            radius = radius * 1.1f
                        ),
                        radius = radius * 1.1f,
                        center = center
                    )
                }

                // 60 tick marks
                for (i in 0 until 60) {
                    val angle = (i * 6f - 90f) * (PI / 180f)
                    val isMajor = i % 5 == 0
                    val innerR = radius - (if (isMajor) 14.dp.toPx() else 7.dp.toPx())
                    val outerR = radius - 1.dp.toPx()
                    val start = Offset(
                        x = center.x + (innerR * cos(angle)).toFloat(),
                        y = center.y + (innerR * sin(angle)).toFloat()
                    )
                    val end = Offset(
                        x = center.x + (outerR * cos(angle)).toFloat(),
                        y = center.y + (outerR * sin(angle)).toFloat()
                    )
                    val passed = (i / 60f) <= sweepFraction && state.elapsedMillis > 0L
                    drawLine(
                        color = if (passed) primary else tickColor.copy(alpha = if (isMajor) 0.55f else 0.25f),
                        start = start,
                        end = end,
                        strokeWidth = if (isMajor) 2.5.dp.toPx() else 1.2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Track ring
                val arcSize = Size((radius + 8.dp.toPx()) * 2f, (radius + 8.dp.toPx()) * 2f)
                val arcTopLeft = Offset(center.x - arcSize.width / 2f, center.y - arcSize.height / 2f)
                drawArc(
                    color = trackColor.copy(alpha = 0.55f),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = 4.dp.toPx())
                )

                // Sweep arc
                if (state.elapsedMillis > 0L) {
                    drawArc(
                        color = primary,
                        startAngle = -90f,
                        sweepAngle = 360f * sweepFraction,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                // Active dot on rim
                val headAngle = (sweepFraction * 360f - 90f) * (PI / 180f)
                val headR = radius + 8.dp.toPx()
                val head = Offset(
                    x = center.x + (headR * cos(headAngle)).toFloat(),
                    y = center.y + (headR * sin(headAngle)).toFloat()
                )
                drawCircle(color = primary, radius = 6.dp.toPx(), center = head)
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = mainText,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontFamily = MonoPrecisionFont,
                            fontSize = 44.sp,
                            fontWeight = FontWeight.Normal,
                            letterSpacing = (-1).sp
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.testTag("stopwatch_display")
                    )
                    Text(
                        text = fracText,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = MonoPrecisionFont
                        ),
                        color = primary,
                        modifier = Modifier.padding(bottom = 5.dp)
                    )
                }
                Text(
                    text = when {
                        state.running -> "Running"
                        state.elapsedMillis > 0L -> "Paused"
                        else -> "Ready"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Action Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.running) {
                OutlinedButton(
                    onClick = onLap,
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .testTag("stopwatch_lap_button"),
                    shape = RoundedCornerShape(28.dp)
                ) {
                    Icon(Icons.Rounded.Flag, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Lap", style = MaterialTheme.typography.titleMedium)
                }
            } else {
                OutlinedButton(
                    onClick = onReset,
                    enabled = state.elapsedMillis > 0L,
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .testTag("stopwatch_reset_button"),
                    shape = RoundedCornerShape(28.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Reset", style = MaterialTheme.typography.titleMedium)
                }
            }

            Button(
                onClick = onStartPause,
                modifier = Modifier
                    .weight(1.35f)
                    .height(56.dp)
                    .testTag("stopwatch_start_pause_button"),
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (state.running) MaterialTheme.colorScheme.primaryContainer else primary,
                    contentColor = if (state.running) primary else MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Icon(
                    imageVector = if (state.running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (state.running) "Pause" else if (state.elapsedMillis > 0L) "Resume" else "Start",
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Lap list
        if (state.laps.isNotEmpty()) {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(bottom = 12.dp)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("LAP", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("SPLIT", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("TOTAL", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 8.dp)
                    ) {
                        items(state.laps, key = { it.number }) { lap ->
                            val (splitMain, splitFrac) = TimeFormatUtils.formatStopwatchMillis(lap.lapMillis)
                            val (totMain, totFrac) = TimeFormatUtils.formatStopwatchMillis(lap.totalMillis)
                            val tint = when (lap.number) {
                                fastestLap -> MintLapFast
                                slowestLap -> CoralLapSlow
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "#${lap.number.toString().padStart(2, '0')}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoPrecisionFont),
                                    color = tint
                                )
                                Text(
                                    text = "$splitMain$splitFrac",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoPrecisionFont),
                                    color = tint
                                )
                                Text(
                                    text = "$totMain$totFrac",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoPrecisionFont),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        }
                    }
                }
            }
        } else {
            Spacer(modifier = Modifier.weight(1f))
        }
    }
}
