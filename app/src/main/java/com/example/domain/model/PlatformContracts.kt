package com.example.domain.model

/**
 * Platform-independent data contracts shared across Android (Kotlin) and future iOS (SwiftUI).
 * All timestamps are UTC epoch milliseconds; date keys follow ISO-8601 "YYYY-MM-DD".
 */
data class UserProfileContract(
    val userId: String,
    val displayName: String,
    val email: String?,
    val avatarUrl: String?,
    val dailyTargetMinutes: Int,
    val dailyReelTarget: Int,
    val currentStreakDays: Int,
    val longestStreakDays: Int,
    val totalXp: Long,
    val socialSharingEnabled: Boolean,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long
)

data class TrackingSessionContract(
    val sessionId: String,
    val platformId: String,
    val packageOrBundleId: String,
    val startEpochMs: Long,
    val endEpochMs: Long,
    val durationMinutes: Int,
    val dateKey: String,
    val source: String // "android_usage_stats" | "ios_device_activity" | "manual"
)

data class DailyGoalContract(
    val dateKey: String,
    val targetUsageMinutes: Int,
    val targetMaxReels: Int,
    val targetFocusMinutes: Int,
    val warningThresholdPercent: Int,
    val achieved: Boolean
)

data class BrainProgressionContract(
    val dateKey: String,
    val stageLevel: Int,
    val wellbeingScore: Int,
    val xpEarned: Int,
    val recoveryFocusMinutes: Int,
    val motivationalNote: String
)

data class DailyStatisticsContract(
    val dateKey: String,
    val totalTrackedMinutes: Int,
    val manualReelsCount: Int,
    val estimatedActivityCount: Int,
    val focusMinutes: Int,
    val brainStageLevel: Int,
    val goalCompleted: Boolean,
    val updatedAtEpochMs: Long
)

data class FriendContract(
    val friendUid: String,
    val displayName: String,
    val avatarUrl: String?,
    val currentStreakDays: Int,
    val todayTrackedMinutes: Int,
    val todayScore: Int,
    val brainStageLevel: Int,
    val status: String // "pending_incoming" | "pending_outgoing" | "accepted"
)

data class AchievementContract(
    val id: String,
    val title: String,
    val description: String,
    val category: String,
    val unlocked: Boolean,
    val unlockedAtEpochMs: Long?,
    val sharedToFriends: Boolean
)

data class PremiumEntitlementContract(
    val tier: SubscriptionTier,
    val provider: String, // "google_play_billing" | "apple_storekit" | "free"
    val isActive: Boolean,
    val expiresAtEpochMs: Long?
)
