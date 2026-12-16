package com.example.tracking

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateUtils {
    private val dateFormat: SimpleDateFormat
        get() = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    private val shortDayFormat: SimpleDateFormat
        get() = SimpleDateFormat("EEE", Locale.US)

    private val displayDateFormat: SimpleDateFormat
        get() = SimpleDateFormat("MMM d", Locale.US)

    fun todayKey(nowMs: Long = System.currentTimeMillis()): String =
        dateFormat.format(Date(nowMs))

    fun dateKeyDaysAgo(daysAgo: Int, nowMs: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMs
            add(Calendar.DAY_OF_YEAR, -daysAgo)
        }
        return dateFormat.format(cal.time)
    }

    fun startOfDayMs(nowMs: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun shortDayLabel(dateKey: String): String {
        val parsed = runCatching { dateFormat.parse(dateKey) }.getOrNull() ?: return dateKey
        return shortDayFormat.format(parsed)
    }

    fun friendlyDateLabel(dateKey: String): String {
        val parsed = runCatching { dateFormat.parse(dateKey) }.getOrNull() ?: return dateKey
        return displayDateFormat.format(parsed)
    }

    fun formatDurationMinutes(minutes: Int): String {
        val safe = minutes.coerceAtLeast(0)
        val hours = safe / 60
        val mins = safe % 60
        return if (hours > 0) "${hours}h ${mins}m" else "${mins}m"
    }
}
