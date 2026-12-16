package com.example.data.remote

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class SocialProfileDto(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val avatarUrl: String? = null,
    val currentStreakDays: Long = 0L,
    val todayTrackedMinutes: Long = 0L,
    val wellbeingScore: Long = 100L,
    val brainStageLevel: Long = 1L,
    val sharingEnabled: Boolean = false,
    val unlockedAchievementCount: Long = 0L,
    val latestSharedBadge: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FriendRequestDto(
    @DocumentId val id: String = "",
    val fromUid: String = "",
    val fromName: String = "",
    val toUid: String = "",
    val toName: String = "",
    val participantUids: List<String> = emptyList(),
    val status: String = "pending",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WeeklyChallengeDto(
    @DocumentId val id: String = "",
    val creatorUid: String = "",
    val title: String = "",
    val description: String = "",
    val targetMaxMinutesPerDay: Long = 45L,
    val targetFocusMinutes: Long = 25L,
    val memberUids: List<String> = emptyList(),
    val status: String = "active",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DailyStatsDto(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val totalTrackedMinutes: Long = 0L,
    val manualReelCount: Long = 0L,
    val estimatedScrollingActivity: Long = 0L,
    val focusMinutesCompleted: Long = 0L,
    val brainStageLevel: Long = 1L,
    val wellbeingScore: Long = 100L,
    val goalCompleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
