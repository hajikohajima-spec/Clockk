package com.example

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import com.example.data.NocturneDatabase
import com.example.data.SettingsRepository
import com.example.data.WorldCityEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class NocturneApp : Application() {

    lateinit var database: NocturneDatabase
        private set

    lateinit var settingsRepository: SettingsRepository
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        database = NocturneDatabase.getInstance(this)
        settingsRepository = SettingsRepository(this)
        createNotificationChannels()
        seedDefaultWorldCitiesIfEmpty()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val alarmChannel = NotificationChannel(
                CHANNEL_ALARMS,
                getString(R.string.notification_channel_alarm),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = getString(R.string.notification_channel_alarm_desc)
                enableVibration(true)
                setSound(null, null) // Audio is controlled directly by AlarmRingingActivity
                setBypassDnd(true)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            }

            val bedtimeChannel = NotificationChannel(
                CHANNEL_BEDTIME,
                getString(R.string.notification_channel_bedtime),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = getString(R.string.notification_channel_bedtime_desc)
                enableVibration(true)
            }

            val sleepTimerChannel = NotificationChannel(
                CHANNEL_SLEEP_TIMER,
                getString(R.string.notification_channel_sleep_timer),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_sleep_timer_desc)
            }

            nm.createNotificationChannel(alarmChannel)
            nm.createNotificationChannel(bedtimeChannel)
            nm.createNotificationChannel(sleepTimerChannel)
        }
    }

    private fun seedDefaultWorldCitiesIfEmpty() {
        appScope.launch {
            val dao = database.worldCityDao()
            if (dao.count() == 0) {
                dao.insert(
                    WorldCityEntity(
                        cityName = "London",
                        country = "UK",
                        zoneId = "Europe/London",
                        latitude = 51.5072,
                        longitude = -0.1276,
                        sortOrder = 0
                    )
                )
                dao.insert(
                    WorldCityEntity(
                        cityName = "Tokyo",
                        country = "Japan",
                        zoneId = "Asia/Tokyo",
                        latitude = 35.6762,
                        longitude = 139.6503,
                        sortOrder = 1
                    )
                )
                dao.insert(
                    WorldCityEntity(
                        cityName = "New York",
                        country = "USA",
                        zoneId = "America/New_York",
                        latitude = 40.7128,
                        longitude = -74.0060,
                        sortOrder = 2
                    )
                )
            }
        }
    }

    companion object {
        const val CHANNEL_ALARMS = "nocturne_alarms"
        const val CHANNEL_BEDTIME = "nocturne_bedtime"
        const val CHANNEL_SLEEP_TIMER = "nocturne_sleep_timer"
    }
}
