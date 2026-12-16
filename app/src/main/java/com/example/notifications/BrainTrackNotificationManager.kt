package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.entity.NotificationPreferenceEntity
import java.util.Calendar

class BrainTrackNotificationManager(private val context: Context) {

    fun ensureChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val channels = listOf(
                NotificationChannel(
                    CHANNEL_ALERTS,
                    "Wellbeing & Limit Alerts",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Limit warnings and break reminders for mindful scrolling."
                },
                NotificationChannel(
                    CHANNEL_FOCUS,
                    "Focus Sessions",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Focus timer milestones and completion alerts."
                },
                NotificationChannel(
                    CHANNEL_DAILY,
                    "Daily Reminders & Summaries",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Daily check-ins, streak protection, and evening summaries."
                }
            )
            manager.createNotificationChannels(channels)
        }
    }

    fun hasNotificationPermission(): Boolean {
        val runtimeGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        return runtimeGranted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun showLimitWarning(usedMinutes: Int, limitMinutes: Int) {
        sendNotification(
            channelId = CHANNEL_ALERTS,
            notificationId = ID_LIMIT_WARNING,
            title = "Approaching Daily Scroll Limit",
            body = "You've tracked ${usedMinutes}m of your ${limitMinutes}m daily target. Consider a mindful pause."
        )
    }

    fun showBreakReminder(intervalMinutes: Int) {
        sendNotification(
            channelId = CHANNEL_ALERTS,
            notificationId = ID_BREAK_REMINDER,
            title = "Time for a Screen Break",
            body = "You've been active for ${intervalMinutes}m. Rest your eyes and stretch for 60 seconds."
        )
    }

    fun showFocusCompleted(durationMinutes: Int) {
        sendNotification(
            channelId = CHANNEL_FOCUS,
            notificationId = ID_FOCUS_COMPLETE,
            title = "Focus Session Complete",
            body = "Great work! You completed ${durationMinutes}m of intentional focus."
        )
    }

    fun showDailyReminder() {
        sendNotification(
            channelId = CHANNEL_DAILY,
            notificationId = ID_DAILY_REMINDER,
            title = "Daily BrainTrack Check-In",
            body = "Set today's intention and keep your Brain Evolution healthy."
        )
    }

    fun showDailySummary(trackedMinutes: Int, focusMinutes: Int, stageTitle: String) {
        sendNotification(
            channelId = CHANNEL_DAILY,
            notificationId = ID_DAILY_SUMMARY,
            title = "Today's BrainTrack Summary",
            body = "Tracked ${trackedMinutes}m, completed ${focusMinutes}m focus. Stage: $stageTitle."
        )
    }

    fun showStreakReminder(streakDays: Int) {
        sendNotification(
            channelId = CHANNEL_DAILY,
            notificationId = ID_STREAK_REMINDER,
            title = "Protect Your $streakDays-Day Streak",
            body = "Keep your remaining scroll time balanced today to lock in your streak."
        )
    }

    fun scheduleFromPreferences(prefs: NotificationPreferenceEntity) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        scheduleDailyAlarm(
            alarmManager = alarmManager,
            enabled = prefs.dailyReminderEnabled,
            hour = prefs.dailyReminderHour,
            minute = prefs.dailyReminderMinute,
            actionType = ACTION_DAILY_REMINDER,
            requestCode = 1001
        )
        scheduleDailyAlarm(
            alarmManager = alarmManager,
            enabled = prefs.dailySummaryEnabled,
            hour = prefs.dailySummaryHour,
            minute = prefs.dailySummaryMinute,
            actionType = ACTION_DAILY_SUMMARY,
            requestCode = 1002
        )
    }

    private fun scheduleDailyAlarm(
        alarmManager: AlarmManager,
        enabled: Boolean,
        hour: Int,
        minute: Int,
        actionType: String,
        requestCode: Int
    ) {
        val intent = Intent(context, BrainTrackAlarmReceiver::class.java).apply {
            putExtra(EXTRA_ALARM_TYPE, actionType)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        if (!enabled) {
            alarmManager.cancel(pendingIntent)
            return
        }
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            cal.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            pendingIntent
        )
    }

    private fun sendNotification(
        channelId: String,
        notificationId: Int,
        title: String,
        body: String
    ) {
        if (!hasNotificationPermission()) return
        ensureChannels()

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(notificationId, notification)
    }

    companion object {
        const val CHANNEL_ALERTS = "braintrack_alerts"
        const val CHANNEL_FOCUS = "braintrack_focus"
        const val CHANNEL_DAILY = "braintrack_daily"

        const val EXTRA_ALARM_TYPE = "extra_alarm_type"
        const val ACTION_DAILY_REMINDER = "daily_reminder"
        const val ACTION_DAILY_SUMMARY = "daily_summary"

        private const val ID_LIMIT_WARNING = 2001
        private const val ID_BREAK_REMINDER = 2002
        private const val ID_FOCUS_COMPLETE = 2003
        private const val ID_DAILY_REMINDER = 2004
        private const val ID_DAILY_SUMMARY = 2005
        private const val ID_STREAK_REMINDER = 2006
    }
}
