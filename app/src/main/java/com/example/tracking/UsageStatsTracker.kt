package com.example.tracking

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import com.example.data.local.entity.AppUsageSessionEntity
import com.example.domain.model.SupportedPlatform
import com.example.domain.model.TrackingPermissionState

data class RawUsageEvent(
    val packageName: String,
    val eventType: Int,
    val timestampMs: Long
)

class UsageStatsTracker(private val context: Context) {

    fun getPermissionState(): TrackingPermissionState {
        return if (hasUsageAccessPermission()) {
            TrackingPermissionState.GRANTED
        } else {
            TrackingPermissionState.DENIED
        }
    }

    fun hasUsageAccessPermission(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun createUsageAccessSettingsIntent(): Intent {
        val packageSpecific = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return if (packageSpecific.resolveActivity(context.packageManager) != null) {
            packageSpecific
        } else {
            Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
    }

    fun queryTodaySessions(
        selectedPackages: Set<String>,
        nowMs: Long = System.currentTimeMillis()
    ): List<AppUsageSessionEntity> {
        if (!hasUsageAccessPermission() || selectedPackages.isEmpty()) return emptyList()
        val usageStatsManager =
            context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return emptyList()

        val startMs = DateUtils.startOfDayMs(nowMs)
        val dateKey = DateUtils.todayKey(nowMs)

        val rawEvents = mutableListOf<RawUsageEvent>()
        val usageEvents = usageStatsManager.queryEvents(startMs, nowMs)
        val event = UsageEvents.Event()
        while (usageEvents.hasNextEvent()) {
            usageEvents.getNextEvent(event)
            rawEvents.add(
                RawUsageEvent(
                    packageName = event.packageName ?: "",
                    eventType = event.eventType,
                    timestampMs = event.timeStamp
                )
            )
        }

        return buildSessionsFromRawEvents(
            rawEvents = rawEvents,
            selectedPackages = selectedPackages,
            dateKey = dateKey,
            windowEndMs = nowMs
        )
    }

    fun queryTodayAggregateMillisByPackage(
        selectedPackages: Set<String>,
        nowMs: Long = System.currentTimeMillis()
    ): Map<String, Long> {
        if (!hasUsageAccessPermission() || selectedPackages.isEmpty()) return emptyMap()
        val usageStatsManager =
            context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return emptyMap()
        val startMs = DateUtils.startOfDayMs(nowMs)
        val stats = usageStatsManager.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, startMs, nowMs)
            ?: return emptyMap()

        val result = mutableMapOf<String, Long>()
        for (item in stats) {
            if (item.packageName in selectedPackages && item.totalTimeInForeground > 0L) {
                val existing = result[item.packageName] ?: 0L
                if (item.totalTimeInForeground > existing) {
                    result[item.packageName] = item.totalTimeInForeground
                }
            }
        }
        return result
    }

    companion object {
        private const val EVENT_RESUMED = 1 // UsageEvents.Event.ACTIVITY_RESUMED / MOVE_TO_FOREGROUND
        private const val EVENT_PAUSED = 2  // UsageEvents.Event.ACTIVITY_PAUSED / MOVE_TO_BACKGROUND
        private const val EVENT_DEVICE_SHUTDOWN = 26 // UsageEvents.Event.DEVICE_SHUTDOWN
        private const val EVENT_DEVICE_STARTUP = 27  // UsageEvents.Event.DEVICE_STARTUP
        private const val MIN_SESSION_MS = 1_000L

        /**
         * Pure function that converts Android UsageEvents into deduplicated foreground sessions.
         * Handles device shutdown/restart boundaries and prevents duplicate overlapping sessions.
         */
        fun buildSessionsFromRawEvents(
            rawEvents: List<RawUsageEvent>,
            selectedPackages: Set<String>,
            dateKey: String,
            windowEndMs: Long
        ): List<AppUsageSessionEntity> {
            val sorted = rawEvents.sortedBy { it.timestampMs }
            val activeStarts = mutableMapOf<String, Long>()
            val sessions = mutableListOf<AppUsageSessionEntity>()
            val seenKeys = mutableSetOf<String>()

            fun closeSession(pkg: String, endMs: Long) {
                val startMs = activeStarts.remove(pkg) ?: return
                val clampedEnd = endMs.coerceAtMost(windowEndMs)
                val duration = clampedEnd - startMs
                if (duration < MIN_SESSION_MS) return
                val sessionKey = "$pkg:$startMs"
                if (!seenKeys.add(sessionKey)) return
                val platform = SupportedPlatform.fromPackageName(pkg) ?: return
                sessions.add(
                    AppUsageSessionEntity(
                        sessionKey = sessionKey,
                        packageName = pkg,
                        platformId = platform.id,
                        dateKey = dateKey,
                        startTimeMs = startMs,
                        endTimeMs = clampedEnd,
                        durationMs = duration,
                        source = "usage_stats"
                    )
                )
            }

            for (ev in sorted) {
                when (ev.eventType) {
                    EVENT_DEVICE_SHUTDOWN, EVENT_DEVICE_STARTUP -> {
                        activeStarts.keys.toList().forEach { pkg ->
                            closeSession(pkg, ev.timestampMs)
                        }
                    }
                    EVENT_RESUMED -> {
                        if (ev.packageName in selectedPackages && ev.packageName !in activeStarts) {
                            activeStarts[ev.packageName] = ev.timestampMs
                        }
                    }
                    EVENT_PAUSED -> {
                        if (ev.packageName in selectedPackages) {
                            closeSession(ev.packageName, ev.timestampMs)
                        }
                    }
                }
            }

            // Close any still-active foreground session at windowEndMs
            activeStarts.keys.toList().forEach { pkg ->
                closeSession(pkg, windowEndMs)
            }

            return sessions
        }
    }
}
