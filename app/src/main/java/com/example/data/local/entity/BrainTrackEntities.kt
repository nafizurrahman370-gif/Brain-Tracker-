package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: String = "local_user",
    val firebaseUid: String? = null,
    val displayName: String = "Mindful Explorer",
    val email: String? = null,
    val avatarUrl: String? = null,
    val dailyTargetMinutes: Int = 90,
    val dailyReelTarget: Int = 40,
    val warningThresholdPercent: Int = 80,
    val currentStreakDays: Int = 0,
    val longestStreakDays: Int = 0,
    val totalXp: Long = 0L,
    val subscriptionTier: String = "FREE",
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "tracked_applications")
data class TrackedApplicationEntity(
    @PrimaryKey val packageName: String,
    val platformId: String,
    val displayName: String,
    val isSelected: Boolean = true,
    val dailyLimitMinutes: Int = 30,
    val restrictionEnabled: Boolean = false,
    val warningPercent: Int = 80,
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "app_usage_sessions",
    indices = [
        Index(value = ["sessionKey"], unique = true),
        Index(value = ["dateKey"]),
        Index(value = ["packageName"])
    ]
)
data class AppUsageSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val sessionKey: String,
    val packageName: String,
    val platformId: String,
    val dateKey: String,
    val startTimeMs: Long,
    val endTimeMs: Long,
    val durationMs: Long,
    val source: String = "usage_stats",
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "reel_counts",
    indices = [Index(value = ["dateKey"]), Index(value = ["platformId"])]
)
data class ReelCountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dateKey: String,
    val platformId: String,
    val countDelta: Int,
    val note: String? = null,
    val recordedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "daily_statistics")
data class DailyStatisticsEntity(
    @PrimaryKey val dateKey: String,
    val totalTrackedMinutes: Int = 0,
    val instagramMinutes: Int = 0,
    val youtubeMinutes: Int = 0,
    val facebookMinutes: Int = 0,
    val snapchatMinutes: Int = 0,
    val manualReelCount: Int = 0,
    val estimatedScrollingActivity: Int = 0,
    val focusMinutesCompleted: Int = 0,
    val brainStageLevel: Int = 1,
    val wellbeingScore: Int = 100,
    val goalCompleted: Boolean = false,
    val syncedToCloud: Boolean = false,
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "daily_goals")
data class DailyGoalEntity(
    @PrimaryKey val dateKey: String,
    val overallLimitMinutes: Int = 90,
    val targetMaxReels: Int = 40,
    val targetFocusMinutes: Int = 25,
    val warningThresholdPercent: Int = 80,
    val breakIntervalMinutes: Int = 25,
    val achieved: Boolean = false,
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "focus_sessions",
    indices = [Index(value = ["dateKey"])]
)
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dateKey: String,
    val label: String = "Deep Focus",
    val targetDurationMinutes: Int,
    val completedDurationMinutes: Int,
    val startedAtMs: Long,
    val endedAtMs: Long? = null,
    val status: String = "COMPLETED" // "ACTIVE" | "COMPLETED" | "CANCELLED"
)

@Entity(tableName = "brain_progress")
data class BrainProgressEntity(
    @PrimaryKey val dateKey: String,
    val stageLevel: Int = 1,
    val wellbeingScore: Int = 100,
    val xpEarned: Int = 0,
    val recoveryGoalTitle: String,
    val recoveryProgressPercent: Int = 0,
    val motivationalMessage: String,
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "achievements")
data class AchievementEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val category: String,
    val unlocked: Boolean = false,
    val unlockedAtMs: Long? = null,
    val sharedToCloud: Boolean = false
)

@Entity(tableName = "notification_preferences")
data class NotificationPreferenceEntity(
    @PrimaryKey val id: Int = 1,
    val dailyReminderEnabled: Boolean = true,
    val dailyReminderHour: Int = 9,
    val dailyReminderMinute: Int = 0,
    val limitWarningsEnabled: Boolean = true,
    val breakNotificationsEnabled: Boolean = true,
    val breakIntervalMinutes: Int = 25,
    val focusSessionNotificationsEnabled: Boolean = true,
    val streakRemindersEnabled: Boolean = true,
    val dailySummaryEnabled: Boolean = true,
    val dailySummaryHour: Int = 21,
    val dailySummaryMinute: Int = 0,
    val updatedAtMs: Long = System.currentTimeMillis()
)
