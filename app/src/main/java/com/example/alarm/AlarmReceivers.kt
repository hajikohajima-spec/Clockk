package com.example.alarm

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.NocturneApp
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

private const val NOTIF_ALARM_BASE = 20_000
const val NOTIF_BEDTIME_ID = 30_001
const val NOTIF_SLEEP_TIMER_DONE_ID = 30_002

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val alarmId = intent.getIntExtra(AlarmScheduler.EXTRA_ALARM_ID, -1)
        val label = intent.getStringExtra(AlarmScheduler.EXTRA_ALARM_LABEL).orEmpty()
        val ringtoneUri = intent.getStringExtra(AlarmScheduler.EXTRA_RINGTONE_URI).orEmpty()
        val vibrate = intent.getBooleanExtra(AlarmScheduler.EXTRA_VIBRATE, true)
        val isSnooze = intent.getBooleanExtra(AlarmScheduler.EXTRA_IS_SNOOZE, false)

        // Immediately wake CPU & screen so locked/dozing devices display the ringing alarm
        AlarmWakeLockManager.acquire(context)

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as NocturneApp
                val settings = app.settingsRepository.getSettingsOnce()
                val alarm = if (alarmId > 0) app.database.alarmDao().getById(alarmId) else null

                if (alarm != null && !isSnooze) {
                    if (alarm.repeatDaysMask == 0) {
                        app.database.alarmDao().update(alarm.copy(enabled = false))
                    } else {
                        AlarmScheduler.scheduleAlarm(context, alarm, settings)
                    }
                }

                // Start alarm sound & vibration immediately via full-screen notification + Activity launch
                val ringingIntent = Intent(context, AlarmRingingActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
                    putExtra(AlarmScheduler.EXTRA_ALARM_LABEL, label)
                    putExtra(AlarmScheduler.EXTRA_RINGTONE_URI, ringtoneUri)
                    putExtra(AlarmScheduler.EXTRA_VIBRATE, vibrate)
                }

                val fullScreenPending = PendingIntent.getActivity(
                    context,
                    alarmId.coerceAtLeast(1),
                    ringingIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                val dismissIntent = Intent(context, AlarmActionReceiver::class.java).apply {
                    putExtra(AlarmScheduler.EXTRA_ACTION, AlarmScheduler.ACTION_DISMISS)
                    putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
                }
                val dismissPending = PendingIntent.getBroadcast(
                    context,
                    alarmId.coerceAtLeast(1) + 1000,
                    dismissIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                val snoozeIntent = Intent(context, AlarmActionReceiver::class.java).apply {
                    putExtra(AlarmScheduler.EXTRA_ACTION, AlarmScheduler.ACTION_SNOOZE)
                    putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
                    putExtra(AlarmScheduler.EXTRA_ALARM_LABEL, label)
                    putExtra(AlarmScheduler.EXTRA_RINGTONE_URI, ringtoneUri)
                    putExtra(AlarmScheduler.EXTRA_VIBRATE, vibrate)
                }
                val snoozePending = PendingIntent.getBroadcast(
                    context,
                    alarmId.coerceAtLeast(1) + 2000,
                    snoozeIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                val notification = NotificationCompat.Builder(context, NocturneApp.CHANNEL_ALARMS)
                    .setSmallIcon(R.mipmap.ic_launcher)
                    .setContentTitle(if (label.isBlank()) "Alarm" else label)
                    .setContentText("Tap to open or dismiss")
                    .setPriority(NotificationCompat.PRIORITY_MAX)
                    .setCategory(NotificationCompat.CATEGORY_ALARM)
                    .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                    .setOngoing(true)
                    .setAutoCancel(false)
                    .setFullScreenIntent(fullScreenPending, true)
                    .setContentIntent(fullScreenPending)
                    .addAction(0, context.getString(R.string.alarm_snooze), snoozePending)
                    .addAction(0, context.getString(R.string.alarm_dismiss), dismissPending)
                    .build()

                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                nm.notify(NOTIF_ALARM_BASE + alarmId.coerceAtLeast(1), notification)

                RingtoneHelper.startPreview(
                    context = context,
                    uriString = ringtoneUri,
                    volumePercent = settings.alarmVolume,
                    looping = true
                )
                if (vibrate && settings.vibrationEnabled) {
                    RingtoneHelper.vibratePattern(context, settings.vibrationPattern, repeat = true)
                }

                runCatching { context.startActivity(ringingIntent) }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class AlarmActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.getStringExtra(AlarmScheduler.EXTRA_ACTION).orEmpty()
        val alarmId = intent.getIntExtra(AlarmScheduler.EXTRA_ALARM_ID, -1)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        when (action) {
            AlarmScheduler.ACTION_DISMISS -> {
                RingtoneHelper.stopPreview()
                RingtoneHelper.cancelVibration(context)
                AlarmWakeLockManager.releaseAll()
                nm.cancel(NOTIF_ALARM_BASE + alarmId.coerceAtLeast(1))
            }

            AlarmScheduler.ACTION_SNOOZE -> {
                val label = intent.getStringExtra(AlarmScheduler.EXTRA_ALARM_LABEL).orEmpty()
                val ringtoneUri = intent.getStringExtra(AlarmScheduler.EXTRA_RINGTONE_URI).orEmpty()
                val vibrate = intent.getBooleanExtra(AlarmScheduler.EXTRA_VIBRATE, true)
                RingtoneHelper.stopPreview()
                RingtoneHelper.cancelVibration(context)
                AlarmWakeLockManager.releaseAll()
                nm.cancel(NOTIF_ALARM_BASE + alarmId.coerceAtLeast(1))
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val app = context.applicationContext as NocturneApp
                        val settings = app.settingsRepository.getSettingsOnce()
                        AlarmScheduler.scheduleSnooze(
                            context = context,
                            alarmId = alarmId.coerceAtLeast(1),
                            label = label,
                            ringtoneUri = ringtoneUri,
                            vibrate = vibrate,
                            snoozeMinutes = settings.snoozeDurationMinutes
                        )
                    } finally {
                        pendingResult.finish()
                    }
                }
            }

            AlarmScheduler.ACTION_DISMISS_BEDTIME -> {
                nm.cancel(NOTIF_BEDTIME_ID)
            }
        }
    }
}

class BedtimeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as NocturneApp
                val settings = app.settingsRepository.getSettingsOnce()
                if (settings.bedtimeEnabled) {
                    AlarmScheduler.scheduleBedtimeReminder(context, settings)

                    val openAppIntent = Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        putExtra("open_sleep_timer", true)
                    }
                    val openPending = PendingIntent.getActivity(
                        context,
                        NOTIF_BEDTIME_ID,
                        openAppIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    val dismissIntent = Intent(context, AlarmActionReceiver::class.java).apply {
                        putExtra(AlarmScheduler.EXTRA_ACTION, AlarmScheduler.ACTION_DISMISS_BEDTIME)
                    }
                    val dismissPending = PendingIntent.getBroadcast(
                        context,
                        NOTIF_BEDTIME_ID + 1,
                        dismissIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )

                    val notif = NotificationCompat.Builder(context, NocturneApp.CHANNEL_BEDTIME)
                        .setSmallIcon(R.mipmap.ic_launcher)
                        .setContentTitle(context.getString(R.string.bedtime_notif_title))
                        .setContentText(context.getString(R.string.bedtime_notif_body))
                        .setStyle(
                            NotificationCompat.BigTextStyle()
                                .bigText("It's your scheduled wind-down time. Tap to open the sleep timer and prepare for restful sleep.")
                        )
                        .setAutoCancel(true)
                        .setContentIntent(openPending)
                        .addAction(0, context.getString(R.string.sleep_timer), openPending)
                        .addAction(0, context.getString(R.string.bedtime_action_dismiss), dismissPending)
                        .build()

                    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    nm.notify(NOTIF_BEDTIME_ID, notif)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class SleepTimerReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        RingtoneHelper.requestPauseBackgroundAudio(context)
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as NocturneApp
                app.settingsRepository.setSleepTimerRunning(0L, 0L)
                val openPending = PendingIntent.getActivity(
                    context,
                    NOTIF_SLEEP_TIMER_DONE_ID,
                    Intent(context, MainActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val notif = NotificationCompat.Builder(context, NocturneApp.CHANNEL_SLEEP_TIMER)
                    .setSmallIcon(R.mipmap.ic_launcher)
                    .setContentTitle(context.getString(R.string.sleep_timer_done_title))
                    .setContentText(context.getString(R.string.sleep_timer_done_body))
                    .setAutoCancel(true)
                    .setContentIntent(openPending)
                    .build()
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                nm.notify(NOTIF_SLEEP_TIMER_DONE_ID, notif)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as NocturneApp
                val settings = app.settingsRepository.getSettingsOnce()
                val alarms = app.database.alarmDao().getAllOnce()
                alarms.filter { it.enabled }.forEach {
                    AlarmScheduler.scheduleAlarm(context, it, settings)
                }
                if (settings.bedtimeEnabled) {
                    AlarmScheduler.scheduleBedtimeReminder(context, settings)
                }
                val endMs = settings.sleepTimerEndEpochMs
                if (endMs > System.currentTimeMillis()) {
                    AlarmScheduler.scheduleSleepTimer(context, endMs)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
