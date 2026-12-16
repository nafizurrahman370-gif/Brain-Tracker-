package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.BrainTrackDatabase
import com.example.data.preferences.UserPreferencesStore
import com.example.domain.model.BrainStage
import com.example.tracking.DateUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BrainTrackBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefsStore = UserPreferencesStore(context)
                prefsStore.setLastBootTimestamp(System.currentTimeMillis())
                val db = BrainTrackDatabase.getInstance(context)
                val notifPrefs = db.profileDao().getNotificationPreferenceOnce()
                if (notifPrefs != null) {
                    BrainTrackNotificationManager(context).scheduleFromPreferences(notifPrefs)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class BrainTrackAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val type = intent.getStringExtra(BrainTrackNotificationManager.EXTRA_ALARM_TYPE) ?: return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val manager = BrainTrackNotificationManager(context)
                val db = BrainTrackDatabase.getInstance(context)
                val today = DateUtils.todayKey()
                val notifPrefs = db.profileDao().getNotificationPreferenceOnce()
                when (type) {
                    BrainTrackNotificationManager.ACTION_DAILY_REMINDER -> {
                        if (notifPrefs?.dailyReminderEnabled == true) {
                            manager.showDailyReminder()
                        }
                    }
                    BrainTrackNotificationManager.ACTION_DAILY_SUMMARY -> {
                        if (notifPrefs?.dailySummaryEnabled == true) {
                            val stats = db.wellbeingDao().getDailyStatsOnce(today)
                            val stage = BrainStage.fromLevel(stats?.brainStageLevel ?: 1)
                            manager.showDailySummary(
                                trackedMinutes = stats?.totalTrackedMinutes ?: 0,
                                focusMinutes = stats?.focusMinutesCompleted ?: 0,
                                stageTitle = stage.title
                            )
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
