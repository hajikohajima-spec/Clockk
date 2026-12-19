package com.example.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.MainActivity
import com.example.data.AlarmEntity
import com.example.data.AppSettings
import com.example.data.TimeFormatUtils

object AlarmScheduler {

    const val EXTRA_ALARM_ID = "extra_alarm_id"
    const val EXTRA_ALARM_LABEL = "extra_alarm_label"
    const val EXTRA_RINGTONE_URI = "extra_ringtone_uri"
    const val EXTRA_VIBRATE = "extra_vibrate"
    const val EXTRA_IS_SNOOZE = "extra_is_snooze"
    const val EXTRA_ACTION = "extra_action"
    const val ACTION_DISMISS = "action_dismiss"
    const val ACTION_SNOOZE = "action_snooze"
    const val ACTION_DISMISS_BEDTIME = "action_dismiss_bedtime"

    private const val REQUEST_BEDTIME = 900_001
    private const val REQUEST_SLEEP_TIMER = 900_002
    private const val REQUEST_SNOOZE_OFFSET = 50_000

    fun scheduleAlarm(context: Context, alarm: AlarmEntity, settings: AppSettings): Long {
        if (!alarm.enabled) {
            cancelAlarm(context, alarm.id)
            return 0L
        }
        val triggerAt = TimeFormatUtils.computeNextTriggerMillis(
            hour = alarm.hour,
            minute = alarm.minute,
            repeatDaysMask = alarm.repeatDaysMask
        )
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra(EXTRA_ALARM_ID, alarm.id)
            putExtra(EXTRA_ALARM_LABEL, alarm.label)
            putExtra(EXTRA_RINGTONE_URI, alarm.ringtoneUri.ifBlank { settings.defaultRingtoneUri })
            putExtra(EXTRA_VIBRATE, alarm.vibrate && settings.vibrationEnabled)
            putExtra(EXTRA_IS_SNOOZE, false)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            alarm.id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        setExactAlarmClock(context, triggerAt, pending)
        return triggerAt
    }

    fun scheduleSnooze(
        context: Context,
        alarmId: Int,
        label: String,
        ringtoneUri: String,
        vibrate: Boolean,
        snoozeMinutes: Int
    ): Long {
        val triggerAt = System.currentTimeMillis() + snoozeMinutes.coerceAtLeast(1) * 60_000L
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra(EXTRA_ALARM_ID, alarmId)
            putExtra(EXTRA_ALARM_LABEL, if (label.isBlank()) "Snoozed alarm" else "$label (Snoozed)")
            putExtra(EXTRA_RINGTONE_URI, ringtoneUri)
            putExtra(EXTRA_VIBRATE, vibrate)
            putExtra(EXTRA_IS_SNOOZE, true)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            REQUEST_SNOOZE_OFFSET + alarmId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        setExactAlarmClock(context, triggerAt, pending)
        return triggerAt
    }

    fun cancelAlarm(context: Context, alarmId: Int) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, AlarmReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            context,
            alarmId,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pending != null) am.cancel(pending)

        val snoozePending = PendingIntent.getBroadcast(
            context,
            REQUEST_SNOOZE_OFFSET + alarmId,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (snoozePending != null) am.cancel(snoozePending)
    }

    fun scheduleBedtimeReminder(context: Context, settings: AppSettings): Long {
        if (!settings.bedtimeEnabled) {
            cancelBedtimeReminder(context)
            return 0L
        }
        val triggerAt = TimeFormatUtils.computeNextTriggerMillis(
            hour = settings.bedtimeHour,
            minute = settings.bedtimeMinute,
            repeatDaysMask = settings.bedtimeDaysMask
        )
        val intent = Intent(context, BedtimeReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            context,
            REQUEST_BEDTIME,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleExactOrFallback(context, triggerAt, pending)
        return triggerAt
    }

    fun cancelBedtimeReminder(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, BedtimeReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            context,
            REQUEST_BEDTIME,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pending != null) am.cancel(pending)
    }

    fun scheduleSleepTimer(context: Context, endEpochMs: Long) {
        val intent = Intent(context, SleepTimerReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            context,
            REQUEST_SLEEP_TIMER,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleExactOrFallback(context, endEpochMs, pending)
    }

    fun cancelSleepTimer(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, SleepTimerReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            context,
            REQUEST_SLEEP_TIMER,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pending != null) am.cancel(pending)
    }

    private fun setExactAlarmClock(context: Context, triggerAt: Long, operation: PendingIntent) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val showIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, operation)
            } else {
                am.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAt, showIntent), operation)
            }
        }.onFailure {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, operation)
        }
    }

    private fun scheduleExactOrFallback(context: Context, triggerAt: Long, operation: PendingIntent) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, operation)
            } else {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, operation)
            }
        }.onFailure {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, operation)
        }
    }
}
