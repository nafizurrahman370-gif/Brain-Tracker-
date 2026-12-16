package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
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
import kotlinx.coroutines.flow.Flow

@Dao
interface ProfileDao {
    @Query("SELECT * FROM user_profile WHERE id = 'local_user' LIMIT 1")
    fun observeProfile(): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profile WHERE id = 'local_user' LIMIT 1")
    suspend fun getProfileOnce(): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: UserProfileEntity)

    @Query("SELECT * FROM notification_preferences WHERE id = 1 LIMIT 1")
    fun observeNotificationPreference(): Flow<NotificationPreferenceEntity?>

    @Query("SELECT * FROM notification_preferences WHERE id = 1 LIMIT 1")
    suspend fun getNotificationPreferenceOnce(): NotificationPreferenceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNotificationPreference(pref: NotificationPreferenceEntity)

    @Query("DELETE FROM user_profile")
    suspend fun clearProfile()
}

@Dao
interface TrackingDao {
    @Query("SELECT * FROM tracked_applications ORDER BY displayName ASC")
    fun observeTrackedApps(): Flow<List<TrackedApplicationEntity>>

    @Query("SELECT * FROM tracked_applications ORDER BY displayName ASC")
    suspend fun getTrackedAppsOnce(): List<TrackedApplicationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTrackedApps(apps: List<TrackedApplicationEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTrackedApp(app: TrackedApplicationEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertUsageSessionsIgnoreDuplicates(sessions: List<AppUsageSessionEntity>)

    @Query("SELECT * FROM app_usage_sessions WHERE dateKey = :dateKey ORDER BY startTimeMs DESC")
    fun observeSessionsForDate(dateKey: String): Flow<List<AppUsageSessionEntity>>

    @Query("SELECT * FROM app_usage_sessions WHERE dateKey = :dateKey ORDER BY startTimeMs DESC")
    suspend fun getSessionsForDateOnce(dateKey: String): List<AppUsageSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReelCount(entry: ReelCountEntity)

    @Query("SELECT * FROM reel_counts WHERE dateKey = :dateKey ORDER BY recordedAtMs DESC")
    fun observeReelCountsForDate(dateKey: String): Flow<List<ReelCountEntity>>

    @Query("SELECT COALESCE(SUM(countDelta), 0) FROM reel_counts WHERE dateKey = :dateKey")
    suspend fun getTotalManualReelsForDate(dateKey: String): Int

    @Query("SELECT COALESCE(SUM(countDelta), 0) FROM reel_counts WHERE dateKey = :dateKey")
    fun observeTotalManualReelsForDate(dateKey: String): Flow<Int>

    @Query("DELETE FROM app_usage_sessions")
    suspend fun clearUsageSessions()

    @Query("DELETE FROM reel_counts")
    suspend fun clearReelCounts()
}

@Dao
interface WellbeingDao {
    @Query("SELECT * FROM daily_statistics WHERE dateKey = :dateKey LIMIT 1")
    fun observeDailyStats(dateKey: String): Flow<DailyStatisticsEntity?>

    @Query("SELECT * FROM daily_statistics WHERE dateKey = :dateKey LIMIT 1")
    suspend fun getDailyStatsOnce(dateKey: String): DailyStatisticsEntity?

    @Query("SELECT * FROM daily_statistics ORDER BY dateKey DESC LIMIT :limit")
    fun observeRecentDailyStats(limit: Int): Flow<List<DailyStatisticsEntity>>

    @Query("SELECT * FROM daily_statistics ORDER BY dateKey DESC LIMIT :limit")
    suspend fun getRecentDailyStatsOnce(limit: Int): List<DailyStatisticsEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyStats(stats: DailyStatisticsEntity)

    @Query("SELECT * FROM daily_goals WHERE dateKey = :dateKey LIMIT 1")
    fun observeDailyGoal(dateKey: String): Flow<DailyGoalEntity?>

    @Query("SELECT * FROM daily_goals WHERE dateKey = :dateKey LIMIT 1")
    suspend fun getDailyGoalOnce(dateKey: String): DailyGoalEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyGoal(goal: DailyGoalEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFocusSession(session: FocusSessionEntity): Long

    @Query("SELECT * FROM focus_sessions ORDER BY startedAtMs DESC LIMIT :limit")
    fun observeRecentFocusSessions(limit: Int): Flow<List<FocusSessionEntity>>

    @Query("SELECT COALESCE(SUM(completedDurationMinutes), 0) FROM focus_sessions WHERE dateKey = :dateKey AND status = 'COMPLETED'")
    suspend fun getCompletedFocusMinutesForDate(dateKey: String): Int

    @Query("SELECT * FROM brain_progress WHERE dateKey = :dateKey LIMIT 1")
    fun observeBrainProgress(dateKey: String): Flow<BrainProgressEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBrainProgress(progress: BrainProgressEntity)

    @Query("SELECT * FROM achievements ORDER BY unlocked DESC, title ASC")
    fun observeAchievements(): Flow<List<AchievementEntity>>

    @Query("SELECT * FROM achievements")
    suspend fun getAchievementsOnce(): List<AchievementEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAchievementsIgnore(achievements: List<AchievementEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAchievement(achievement: AchievementEntity)

    @Query("DELETE FROM daily_statistics")
    suspend fun clearDailyStats()

    @Query("DELETE FROM daily_goals")
    suspend fun clearDailyGoals()

    @Query("DELETE FROM focus_sessions")
    suspend fun clearFocusSessions()

    @Query("DELETE FROM brain_progress")
    suspend fun clearBrainProgress()

    @Query("DELETE FROM achievements")
    suspend fun clearAchievements()
}
