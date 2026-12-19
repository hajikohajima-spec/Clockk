package com.example.ui.screens

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.TimeFormatUtils
import com.example.data.WorldCityEntity
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.SkyMoonlight
import com.example.widget.WorldTimeWidgetProvider
import java.util.TimeZone

@Composable
fun WorldTimeScreen(
    cities: List<WorldCityEntity>,
    use24Hour: Boolean,
    nowMs: Long,
    onAddCity: () -> Unit,
    onRemoveCity: (WorldCityEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val titleColor = if (isDark) Color.White else Color.Black
    val localZone = TimeZone.getDefault()
    val localDisplay = TimeFormatUtils.computeWorldTime(localZone.id, use24Hour, nowMs)
    val primary = MaterialTheme.colorScheme.primary

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("world_time_list"),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "WORLD TIME",
                        style = MaterialTheme.typography.labelMedium,
                        color = titleColor,
                        letterSpacing = 2.2.sp
                    )
                    Text(
                        text = "Global Time Zones",
                        style = MaterialTheme.typography.headlineLarge,
                        color = titleColor
                    )
                }
                IconButton(
                    onClick = onAddCity,
                    modifier = Modifier.testTag("add_world_city_top_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Add city",
                        tint = primary
                    )
                }
            }
        }

        // Local Time Reference Hero
        item {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(SkyMoonlight.copy(alpha = 0.14f), Color.Transparent),
                                center = Offset(size.width * 0.18f, size.height * 0.3f),
                                radius = size.width * 0.7f
                            )
                        )
                    },
                accentBorder = primary.copy(alpha = 0.28f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "LOCAL · ${localDisplay.shortZone}",
                            style = MaterialTheme.typography.labelMedium,
                            color = primary
                        )
                        Text(
                            text = localDisplay.dateText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = localDisplay.timeText,
                            style = MaterialTheme.typography.displaySmall.copy(fontSize = 40.sp, fontWeight = FontWeight.Light),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (localDisplay.periodText.isNotEmpty()) {
                            Text(
                                text = localDisplay.periodText,
                                style = MaterialTheme.typography.titleSmall,
                                color = primary,
                                modifier = Modifier.padding(start = 4.dp, bottom = 7.dp)
                            )
                        }
                    }
                }
            }
        }

        // Home Screen Widget Preview & Pin Action
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentBorder = MaterialTheme.colorScheme.outlineVariant
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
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
                            Icon(
                                Icons.Rounded.Widgets,
                                contentDescription = null,
                                tint = primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text("Home Screen Widget", style = MaterialTheme.typography.titleSmall)
                        }

                        TextButton(
                            onClick = { pinWorldTimeWidget(context) },
                            colors = ButtonDefaults.textButtonColors(contentColor = primary),
                            modifier = Modifier.testTag("pin_widget_button")
                        ) {
                            Text("Add Widget")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val previewCities = cities.take(3)
                        if (previewCities.isEmpty()) {
                            Text(
                                text = "Add cities below to populate your quick timezone widget.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            previewCities.forEach { city ->
                                val info = TimeFormatUtils.computeWorldTime(city.zoneId, use24Hour, nowMs)
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = city.cityName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = info.timeText,
                                            style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = info.offsetText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (info.isDaytime) primary else SkyMoonlight
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(2.dp))
            SectionHeader(title = "Saved Cities (${cities.size})")
        }

        if (cities.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp, horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Public,
                            contentDescription = null,
                            tint = SkyMoonlight,
                            modifier = Modifier.size(34.dp)
                        )
                        Text("No world clocks added", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Tap + to track cities around the globe and sync them with your widget.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(cities, key = { it.id }) { city ->
                WorldCityCard(
                    city = city,
                    use24Hour = use24Hour,
                    nowMs = nowMs,
                    onRemove = { onRemoveCity(city) }
                )
            }
        }
    }
}

@Composable
private fun WorldCityCard(
    city: WorldCityEntity,
    use24Hour: Boolean,
    nowMs: Long,
    onRemove: () -> Unit
) {
    val info = TimeFormatUtils.computeWorldTime(city.zoneId, use24Hour, nowMs)
    val accent = if (info.isDaytime) MaterialTheme.colorScheme.primary else SkyMoonlight

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("world_city_card_${city.id}"),
        accentBorder = accent.copy(alpha = 0.22f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 6.dp, top = 16.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(accent.copy(alpha = 0.14f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (info.isDaytime) Icons.Rounded.WbSunny else Icons.Rounded.NightsStay,
                    contentDescription = if (info.isDaytime) "Daytime" else "Nighttime",
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = city.cityName,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${info.offsetText} · ${info.dateText}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = info.timeText,
                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Light),
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (info.periodText.isNotEmpty()) {
                    Text(
                        text = info.periodText,
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        modifier = Modifier.padding(start = 3.dp, bottom = 5.dp)
                    )
                }
            }

            IconButton(
                onClick = onRemove,
                modifier = Modifier.testTag("remove_city_${city.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Remove city",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

fun pinWorldTimeWidget(context: android.content.Context) {
    WorldTimeWidgetProvider.requestUpdateAll(context)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val manager = AppWidgetManager.getInstance(context)
        val provider = ComponentName(context, WorldTimeWidgetProvider::class.java)
        if (manager.isRequestPinAppWidgetSupported) {
            manager.requestPinAppWidget(provider, null, null)
            return
        }
    }
    Toast.makeText(
        context,
        "Long-press your home screen and add the Nocturne World Time widget.",
        Toast.LENGTH_LONG
    ).show()
}
