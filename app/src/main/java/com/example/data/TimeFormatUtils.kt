package com.example.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlin.math.abs

object TimeFormatUtils {

    val DAY_SHORT_LABELS = listOf("S", "M", "T", "W", "T", "F", "S")
    val DAY_NAMES = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")

    const val WEEKDAYS_MASK = 0b0111110 // Mon..Fri
    const val WEEKENDS_MASK = 0b1000001 // Sun, Sat
    const val EVERYDAY_MASK = 0b1111111

    fun formatTime(hour: Int, minute: Int, use24Hour: Boolean): Pair<String, String> {
        return if (use24Hour) {
            String.format(Locale.US, "%02d:%02d", hour, minute) to ""
        } else {
            val isPm = hour >= 12
            val h12 = when {
                hour == 0 -> 12
                hour > 12 -> hour - 12
                else -> hour
            }
            String.format(Locale.US, "%d:%02d", h12, minute) to if (isPm) "PM" else "AM"
        }
    }

    fun formatTimeInline(hour: Int, minute: Int, use24Hour: Boolean): String {
        val (time, period) = formatTime(hour, minute, use24Hour)
        return if (period.isEmpty()) time else "$time $period"
    }

    fun formatRepeatDays(mask: Int): String {
        return when (mask) {
            0 -> "Once"
            EVERYDAY_MASK -> "Every day"
            WEEKDAYS_MASK -> "Weekdays"
            WEEKENDS_MASK -> "Weekends"
            else -> {
                val active = (0..6).filter { (mask and (1 shl it)) != 0 }
                active.joinToString(", ") { DAY_NAMES[it] }
            }
        }
    }

    fun isDaySelected(mask: Int, dayIndex: Int): Boolean {
        return (mask and (1 shl dayIndex)) != 0
    }

    fun toggleDay(mask: Int, dayIndex: Int): Int {
        return mask xor (1 shl dayIndex)
    }

    /**
     * Computes the next epoch milliseconds when an alarm or bedtime schedule should fire.
     * dayIndex 0 = Sunday (Calendar.SUNDAY - 1), ..., 6 = Saturday.
     */
    fun computeNextTriggerMillis(
        hour: Int,
        minute: Int,
        repeatDaysMask: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        val candidate = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        if (repeatDaysMask == 0) {
            if (candidate.timeInMillis <= nowMillis) {
                candidate.add(Calendar.DAY_OF_YEAR, 1)
            }
            return candidate.timeInMillis
        }

        for (dayOffset in 0..7) {
            val check = (candidate.clone() as Calendar).apply {
                if (dayOffset > 0) add(Calendar.DAY_OF_YEAR, dayOffset)
            }
            val dayIndex = check.get(Calendar.DAY_OF_WEEK) - 1 // 0=Sun..6=Sat
            val matchesDay = isDaySelected(repeatDaysMask, dayIndex)
            if (matchesDay && check.timeInMillis > nowMillis) {
                return check.timeInMillis
            }
        }
        candidate.add(Calendar.DAY_OF_YEAR, 1)
        return candidate.timeInMillis
    }

    fun formatCountdown(targetMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val diff = (targetMillis - nowMillis).coerceAtLeast(0L)
        val totalMinutes = (diff / 60_000L)
        val days = totalMinutes / (24 * 60)
        val hours = (totalMinutes % (24 * 60)) / 60
        val mins = totalMinutes % 60
        return when {
            totalMinutes == 0L -> "Less than 1 min"
            days > 0 -> "${days}d ${hours}h ${mins}m"
            hours > 0 -> "${hours}h ${mins}m"
            else -> "${mins}m"
        }
    }

    fun formatDurationHms(millis: Long): String {
        val totalSeconds = (millis / 1000L).coerceAtLeast(0L)
        val hours = totalSeconds / 3600
        val mins = (totalSeconds % 3600) / 60
        val secs = totalSeconds % 60
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, mins, secs)
        } else {
            String.format(Locale.US, "%02d:%02d", mins, secs)
        }
    }

    fun formatStopwatchMillis(elapsedMillis: Long): Pair<String, String> {
        val safe = elapsedMillis.coerceAtLeast(0L)
        val hours = safe / 3_600_000L
        val minutes = (safe % 3_600_000L) / 60_000L
        val seconds = (safe % 60_000L) / 1000L
        val centis = (safe % 1000L) / 10L
        val main = if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
        val frac = String.format(Locale.US, ".%02d", centis)
        return main to frac
    }

    data class WorldTimeDisplay(
        val timeText: String,
        val periodText: String,
        val dateText: String,
        val offsetText: String,
        val shortZone: String,
        val isDaytime: Boolean,
        val hourOfDay: Int
    )

    fun computeWorldTime(
        zoneId: String,
        use24Hour: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ): WorldTimeDisplay {
        val targetZone = TimeZone.getTimeZone(zoneId)
        val localZone = TimeZone.getDefault()
        val cal = Calendar.getInstance(targetZone).apply { timeInMillis = nowMillis }
        val localCal = Calendar.getInstance(localZone).apply { timeInMillis = nowMillis }

        val timeFmt = SimpleDateFormat(if (use24Hour) "HH:mm" else "h:mm", Locale.US).apply {
            timeZone = targetZone
        }
        val periodFmt = SimpleDateFormat("a", Locale.US).apply {
            timeZone = targetZone
        }
        val dateFmt = SimpleDateFormat("EEE, MMM d", Locale.US).apply {
            timeZone = targetZone
        }

        val targetOffsetMs = targetZone.getOffset(nowMillis)
        val localOffsetMs = localZone.getOffset(nowMillis)
        val diffMinutes = (targetOffsetMs - localOffsetMs) / 60_000

        val dayRelation = when {
            cal.get(Calendar.YEAR) > localCal.get(Calendar.YEAR) ||
                (cal.get(Calendar.YEAR) == localCal.get(Calendar.YEAR) &&
                    cal.get(Calendar.DAY_OF_YEAR) > localCal.get(Calendar.DAY_OF_YEAR)) -> "Tomorrow"
            cal.get(Calendar.YEAR) < localCal.get(Calendar.YEAR) ||
                (cal.get(Calendar.YEAR) == localCal.get(Calendar.YEAR) &&
                    cal.get(Calendar.DAY_OF_YEAR) < localCal.get(Calendar.DAY_OF_YEAR)) -> "Yesterday"
            else -> "Today"
        }

        val diffText = when {
            diffMinutes == 0 -> "Same time"
            diffMinutes % 60 == 0 -> {
                val h = diffMinutes / 60
                if (h > 0) "+${h}h" else "${h}h"
            }
            else -> {
                val sign = if (diffMinutes > 0) "+" else "-"
                val absMin = abs(diffMinutes)
                val h = absMin / 60
                val m = absMin % 60
                "$sign${h}h ${m}m"
            }
        }

        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val isDay = hour in 6..18
        val shortZone = targetZone.getDisplayName(targetZone.inDaylightTime(cal.time), TimeZone.SHORT, Locale.US)

        return WorldTimeDisplay(
            timeText = timeFmt.format(cal.time),
            periodText = if (use24Hour) "" else periodFmt.format(cal.time),
            dateText = "$dayRelation · ${dateFmt.format(cal.time)}",
            offsetText = diffText,
            shortZone = shortZone,
            isDaytime = isDay,
            hourOfDay = hour
        )
    }

    fun formatLocalClockParts(use24Hour: Boolean, nowMillis: Long = System.currentTimeMillis()): Triple<String, String, String> {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val timeFmt = SimpleDateFormat(if (use24Hour) "HH:mm" else "h:mm", Locale.US)
        val secFmt = SimpleDateFormat("ss", Locale.US)
        val periodFmt = SimpleDateFormat("a", Locale.US)
        return Triple(
            timeFmt.format(cal.time),
            secFmt.format(cal.time),
            if (use24Hour) "" else periodFmt.format(cal.time)
        )
    }

    fun formatFullDate(nowMillis: Long = System.currentTimeMillis()): String {
        return SimpleDateFormat("EEEE, MMMM d", Locale.US).format(nowMillis)
    }

    fun formatMinutesUntilBedtime(hour: Int, minute: Int): String {
        val next = computeNextTriggerMillis(hour, minute, EVERYDAY_MASK)
        val hours = TimeUnit.MILLISECONDS.toHours(next - System.currentTimeMillis())
        val mins = TimeUnit.MILLISECONDS.toMinutes(next - System.currentTimeMillis()) % 60
        return if (hours > 0) "in ${hours}h ${mins}m" else "in ${mins}m"
    }
}
