package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.local.dao.ProfileDao
import com.example.data.local.dao.TrackingDao
import com.example.data.local.dao.WellbeingDao
import com.example.data.local.entity.AchievementEntity
import com.example.data.local.entity.AppUsageSessionEntity
import com.example.data.local.entity.BrainProgressEntity
import com.example.data.local.entity.DailyGoalEntity
import com.example.data.local.entity.DailyStatisticsEntity
import com.example.data.local.entity.FocusSessionEntity
import com.example.data.local.entity.NotificationPreferenceEntity
import com.example.data.local.entity.ReelCountEntity
import com.example.data.local.entity.TrackedApplicationEntity
import com.example.data.local.entity.UserProfileEntity
import com.example.domain.model.BrainStage
import com.example.domain.model.SupportedPlatform
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Database(
    entities = [
        UserProfileEntity::class,
        TrackedApplicationEntity::class,
        AppUsageSessionEntity::class,
        ReelCountEntity::class,
        DailyStatisticsEntity::class,
        DailyGoalEntity::class,
        FocusSessionEntity::class,
        BrainProgressEntity::class,
        AchievementEntity::class,
        NotificationPreferenceEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class BrainTrackDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao
    abstract fun trackingDao(): TrackingDao
    abstract fun wellbeingDao(): WellbeingDao

    suspend fun ensureSeedData(todayDateKey: String) {
        seedMutex.withLock {
            if (profileDao().getProfileOnce() == null) {
                profileDao().upsertProfile(UserProfileEntity())
            }
            if (profileDao().getNotificationPreferenceOnce() == null) {
                profileDao().upsertNotificationPreference(NotificationPreferenceEntity())
            }
            if (trackingDao().getTrackedAppsOnce().isEmpty()) {
                val defaultApps = SupportedPlatform.entries.map { platform ->
                    TrackedApplicationEntity(
                        packageName = platform.androidPackageName,
                        platformId = platform.id,
                        displayName = platform.displayName,
                        isSelected = true,
                        dailyLimitMinutes = platform.defaultLimitMinutes,
                        restrictionEnabled = false,
                        warningPercent = 80
                    )
                }
                trackingDao().upsertTrackedApps(defaultApps)
            }
            if (wellbeingDao().getDailyGoalOnce(todayDateKey) == null) {
                val profile = profileDao().getProfileOnce() ?: UserProfileEntity()
                wellbeingDao().upsertDailyGoal(
                    DailyGoalEntity(
                        dateKey = todayDateKey,
                        overallLimitMinutes = profile.dailyTargetMinutes,
                        targetMaxReels = profile.dailyReelTarget,
                        targetFocusMinutes = 25,
                        warningThresholdPercent = profile.warningThresholdPercent
                    )
                )
            }
            if (wellbeingDao().getDailyStatsOnce(todayDateKey) == null) {
                wellbeingDao().upsertDailyStats(DailyStatisticsEntity(dateKey = todayDateKey))
            }
            wellbeingDao().upsertBrainProgress(
                BrainProgressEntity(
                    dateKey = todayDateKey,
                    stageLevel = BrainStage.HEALTHY.level,
                    wellbeingScore = 100,
                    xpEarned = 0,
                    recoveryGoalTitle = BrainStage.HEALTHY.recoveryGoal,
                    recoveryProgressPercent = 0,
                    motivationalMessage = BrainStage.HEALTHY.motivationalMessage
                )
            )
            wellbeingDao().insertAchievementsIgnore(defaultAchievements())
        }
    }

    suspend fun deleteAllUserData(todayDateKey: String) {
        trackingDao().clearUsageSessions()
        trackingDao().clearReelCounts()
        wellbeingDao().clearDailyStats()
        wellbeingDao().clearDailyGoals()
        wellbeingDao().clearFocusSessions()
        wellbeingDao().clearBrainProgress()
        wellbeingDao().clearAchievements()
        profileDao().clearProfile()
        ensureSeedData(todayDateKey)
    }

    companion object {
        @Volatile
        private var INSTANCE: BrainTrackDatabase? = null
        private val seedMutex = Mutex()

        fun getInstance(context: Context): BrainTrackDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BrainTrackDatabase::class.java,
                    "braintrack_database.db"
                ).build().also { INSTANCE = it }
            }
        }

        fun defaultAchievements(): List<AchievementEntity> = listOf(
            AchievementEntity(
                id = "first_focus",
                title = "First Deep Focus",
                description = "Complete your first distraction-free focus session.",
                category = "Focus"
            ),
            AchievementEntity(
                id = "clarity_keeper",
                title = "Clarity Keeper",
                description = "End a day in the Healthy Brain stage under your target limit.",
                category = "Wellbeing"
            ),
            AchievementEntity(
                id = "streak_3",
                title = "3-Day Momentum",
                description = "Meet your daily wellbeing target for 3 consecutive days.",
                category = "Streak"
            ),
            AchievementEntity(
                id = "streak_7",
                title = "Week of Intention",
                description = "Maintain a 7-day mindful scrolling streak.",
                category = "Streak"
            ),
            AchievementEntity(
                id = "phoenix_recovery",
                title = "Phoenix Recovery",
                description = "Reach Recovery Brain stage by completing 20+ focus minutes after heavy usage.",
                category = "Recovery"
            ),
            AchievementEntity(
                id = "mindful_logger",
                title = "Mindful Observer",
                description = "Track reel sessions transparently using Usage Access or manual logging.",
                category = "Awareness"
            )
        )
    }
}
