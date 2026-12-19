package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.NocturneApp
import com.example.R
import com.example.data.TimeFormatUtils
import com.example.data.WorldCityEntity
import com.example.data.resolvedUse24Hour
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class WorldTimeWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateWidgets(context, appWidgetManager, appWidgetIds)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH_WIDGET) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, WorldTimeWidgetProvider::class.java))
            if (ids.isNotEmpty()) {
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        updateWidgets(context, mgr, ids)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }

    private suspend fun updateWidgets(
        context: Context,
        manager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val app = context.applicationContext as NocturneApp
        val savedCities = app.database.worldCityDao().getAllOnce().ifEmpty {
            listOf(
                WorldCityEntity(cityName = "London", country = "UK", zoneId = "Europe/London", latitude = 51.5072, longitude = -0.1276),
                WorldCityEntity(cityName = "Tokyo", country = "Japan", zoneId = "Asia/Tokyo", latitude = 35.6762, longitude = 139.6503),
                WorldCityEntity(cityName = "New York", country = "USA", zoneId = "America/New_York", latitude = 40.7128, longitude = -74.0060)
            )
        }
        val settings = app.settingsRepository.getSettingsOnce()
        val effectiveUse24h = settings.resolvedUse24Hour(context)

        val slots = listOf(
            Triple(R.id.slot_1, R.id.slot_1_city, Pair(R.id.slot_1_time, R.id.slot_1_meta)),
            Triple(R.id.slot_2, R.id.slot_2_city, Pair(R.id.slot_2_time, R.id.slot_2_meta)),
            Triple(R.id.slot_3, R.id.slot_3_city, Pair(R.id.slot_3_time, R.id.slot_3_meta))
        )

        val openAppPending = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("open_tab", "world")
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val refreshPending = PendingIntent.getBroadcast(
            context,
            1,
            Intent(context, WorldTimeWidgetProvider::class.java).apply {
                action = ACTION_REFRESH_WIDGET
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        for (widgetId in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_world_time)
            views.setOnClickPendingIntent(R.id.widget_root, openAppPending)
            views.setOnClickPendingIntent(R.id.widget_refresh, refreshPending)

            slots.forEachIndexed { index, (containerId, cityId, timeMeta) ->
                val city = savedCities.getOrNull(index)
                if (city == null) {
                    views.setViewVisibility(containerId, View.INVISIBLE)
                } else {
                    val info = TimeFormatUtils.computeWorldTime(city.zoneId, effectiveUse24h)
                    views.setViewVisibility(containerId, View.VISIBLE)
                    views.setTextViewText(cityId, city.cityName)
                    views.setString(timeMeta.first, "setTimeZone", city.zoneId)
                    views.setCharSequence(
                        timeMeta.first,
                        "setFormat12Hour",
                        if (settings.followSystemTimeFormat) "h:mm" else if (effectiveUse24h) "HH:mm" else "h:mm"
                    )
                    views.setCharSequence(
                        timeMeta.first,
                        "setFormat24Hour",
                        if (settings.followSystemTimeFormat) "HH:mm" else if (effectiveUse24h) "HH:mm" else "h:mm"
                    )
                    views.setTextViewText(timeMeta.second, "${info.offsetText} · ${info.shortZone}")
                    views.setTextColor(
                        timeMeta.second,
                        if (info.isDaytime) 0xFFF5B742.toInt() else 0xFF7DD3FC.toInt()
                    )
                }
            }
            manager.updateAppWidget(widgetId, views)
        }
    }

    companion object {
        const val ACTION_REFRESH_WIDGET = "com.aistudio.nocturneclock.kxrvmp.ACTION_REFRESH_WIDGET"

        fun requestUpdateAll(context: Context) {
            val intent = Intent(context, WorldTimeWidgetProvider::class.java).apply {
                action = ACTION_REFRESH_WIDGET
            }
            context.sendBroadcast(intent)
        }
    }
}
