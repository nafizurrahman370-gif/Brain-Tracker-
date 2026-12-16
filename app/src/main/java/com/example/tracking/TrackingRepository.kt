package com.example.tracking

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.local.BrainTrackDatabase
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
import com.example.data.preferences.UserPreferencesStore
import com.example.data.preferences.UserSettings
import com.example.domain.model.BrainEvolutionEngine
import com.example.domain.model.BrainStage
import com.example.domain.model.SupportedPlatform
import com.example.domain.model.TrackingPermissionState
import com.example.domain.model.WellbeingThresholds
import com.example.notifications.BrainTrackNotificationManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

interface TrackingRepository {
    val permissionState: StateFlow<TrackingPermissionState>
    val settingsFlow: Flow<UserSettings>

    fun observeProfile(): Flow<UserProfileEntity?>
    fun observeTrackedApps(): Flow<List<TrackedApplicationEntity>>
    fun observeTodayStats(dateKey: String = DateUtils.todayKey()): Flow<DailyStatisticsEntity?>
    fun observeRecentDailyStats(limit: Int = 30): Flow<List<DailyStatisticsEntity>>
    fun observeTodayGoal(dateKey: String = DateUtils.todayKey()): Flow<DailyGoalEntity?>
    fun observeBrainProgress(dateKey: String = DateUtils.todayKey()): Flow<BrainProgressEntity?>
    fun observeRecentFocusSessions(limit: Int = 20): Flow<List<FocusSessionEntity>>
    fun observeTodaySessions(dateKey: String = DateUtils.todayKey()): Flow<List<AppUsageSessionEntity>>
    fun observeTodayReelEntries(dateKey: String = DateUtils.todayKey()): Flow<List<ReelCountEntity>>
    fun observeAchievements(): Flow<List<AchievementEntity>>
    fun observeNotificationPreferences(): Flow<NotificationPreferenceEntity?>

    suspend fun initializeAndSyncToday()
    suspend fun refreshPermissionState(): TrackingPermissionState
    suspend fun syncUsageFromDevice(): Result<Unit>
    suspend fun setTrackingActive(active: Boolean)
    suspend fun incrementManualReel(platformId: String, delta: Int, note: String? = null)
    suspend fun updateTrackedApp(
        packageName: String,
        isSelected: Boolean,
        dailyLimitMinutes: Int,
        restrictionEnabled: Boolean
    )
    suspend fun updateDailyGoal(
        overallLimitMinutes: Int,
        targetMaxReels: Int,
        targetFocusMinutes: Int,
        warningThresholdPercent: Int,
        breakIntervalMinutes: Int
    )
    suspend fun recordFocusSession(label: String, targetMinutes: Int, completedMinutes: Int)
    suspend fun updateNotificationPreferences(pref: NotificationPreferenceEntity)
    suspend fun updateDisplayName(name: String)
    suspend fun unlockAchievement(achievementId: String)
    suspend fun exportReportsCsvUri(days: Int = 30): Result<Uri>
    suspend fun deleteAllLocalData()
}

class AndroidTrackingRepository(
    private val context: Context,
    private val database: BrainTrackDatabase,
    private val preferencesStore: UserPreferencesStore,
    private val usageStatsTracker: UsageStatsTracker,
    private val notificationManager: BrainTrackNotificationManager
) : TrackingRepository {

    private val _permissionState = MutableStateFlow(usageStatsTracker.getPermissionState())
    override val permissionState: StateFlow<TrackingPermissionState> = _permissionState.asStateFlow()

    override val settingsFlow: Flow<UserSettings> = preferencesStore.settingsFlow

    private var lastLimitAlertDate: String = ""

    override fun observeProfile(): Flow<UserProfileEntity?> = database.profileDao().observeProfile()

    override fun observeTrackedApps(): Flow<List<TrackedApplicationEntity>> =
        database.trackingDao().observeTrackedApps()

    override fun observeTodayStats(dateKey: String): Flow<DailyStatisticsEntity?> =
        database.wellbeingDao().observeDailyStats(dateKey)

    override fun observeRecentDailyStats(limit: Int): Flow<List<DailyStatisticsEntity>> =
        database.wellbeingDao().observeRecentDailyStats(limit)

    override fun observeTodayGoal(dateKey: String): Flow<DailyGoalEntity?> =
        database.wellbeingDao().observeDailyGoal(dateKey)

    override fun observeBrainProgress(dateKey: String): Flow<BrainProgressEntity?> =
        database.wellbeingDao().observeBrainProgress(dateKey)

    override fun observeRecentFocusSessions(limit: Int): Flow<List<FocusSessionEntity>> =
        database.wellbeingDao().observeRecentFocusSessions(limit)

    override fun observeTodaySessions(dateKey: String): Flow<List<AppUsageSessionEntity>> =
        database.trackingDao().observeSessionsForDate(dateKey)

    override fun observeTodayReelEntries(dateKey: String): Flow<List<ReelCountEntity>> =
        database.trackingDao().observeReelCountsForDate(dateKey)

    override fun observeAchievements(): Flow<List<AchievementEntity>> =
        database.wellbeingDao().observeAchievements()

    override fun observeNotificationPreferences(): Flow<NotificationPreferenceEntity?> =
        database.profileDao().observeNotificationPreference()

    override suspend fun initializeAndSyncToday() {
        val today = DateUtils.todayKey()
        val settings = preferencesStore.getSettingsOnce()
        database.ensureSeedData(today)

        // Daily reset check when calendar day advances
        if (settings.lastDailyResetDate != today) {
            if (settings.lastDailyResetDate.isNotEmpty()) {
                evaluatePreviousDayStreak(settings.lastDailyResetDate)
            }
            preferencesStore.setLastDailyResetDate(today)
        }

        val notifPrefs = database.profileDao().getNotificationPreferenceOnce()
        if (notifPrefs != null) {
            notificationManager.scheduleFromPreferences(notifPrefs)
        }

        refreshPermissionState()
        syncUsageFromDevice()
    }

    override suspend fun refreshPermissionState(): TrackingPermissionState {
        val state = usageStatsTracker.getPermissionState()
        _permissionState.value = state
        return state
    }

    override suspend fun setTrackingActive(active: Boolean) {
        preferencesStore.setTrackingActive(active)
        if (active) {
            syncUsageFromDevice()
        }
    }

    override suspend fun syncUsageFromDevice(): Result<Unit> = runCatching {
        val today = DateUtils.todayKey()
        database.ensureSeedData(today)

        val currentPerm = refreshPermissionState()
        val settings = preferencesStore.getSettingsOnce()
        val apps = database.trackingDao().getTrackedAppsOnce()
        val selectedPackages = apps.filter { it.isSelected }.map { it.packageName }.toSet()

        if (settings.trackingActive && currentPerm == TrackingPermissionState.GRANTED && selectedPackages.isNotEmpty()) {
            val sessions = usageStatsTracker.queryTodaySessions(selectedPackages)
            if (sessions.isNotEmpty()) {
                database.trackingDao().insertUsageSessionsIgnoreDuplicates(sessions)
                unlockAchievement("mindful_logger")
            }
        }

        recomputeDailyAggregation(today)
    }

    override suspend fun incrementManualReel(platformId: String, delta: Int, note: String?) {
        val today = DateUtils.todayKey()
        database.ensureSeedData(today)
        val currentTotal = database.trackingDao().getTotalManualReelsForDate(today)
        val clampedDelta = if (currentTotal + delta < 0) -currentTotal else delta
        if (clampedDelta == 0) return

        database.trackingDao().insertReelCount(
            ReelCountEntity(
                dateKey = today,
                platformId = platformId,
                countDelta = clampedDelta,
                note = note
            )
        )
        unlockAchievement("mindful_logger")
        recomputeDailyAggregation(today)
    }

    override suspend fun updateTrackedApp(
        packageName: String,
        isSelected: Boolean,
        dailyLimitMinutes: Int,
        restrictionEnabled: Boolean
    ) {
        val existing = database.trackingDao().getTrackedAppsOnce().firstOrNull { it.packageName == packageName }
            ?: return
        database.trackingDao().upsertTrackedApp(
            existing.copy(
                isSelected = isSelected,
                dailyLimitMinutes = dailyLimitMinutes.coerceIn(5, 360),
                restrictionEnabled = restrictionEnabled,
                updatedAtMs = System.currentTimeMillis()
            )
        )
        syncUsageFromDevice()
    }

    override suspend fun updateDailyGoal(
        overallLimitMinutes: Int,
        targetMaxReels: Int,
        targetFocusMinutes: Int,
        warningThresholdPercent: Int,
        breakIntervalMinutes: Int
    ) {
        val today = DateUtils.todayKey()
        database.ensureSeedData(today)
        val existing = database.wellbeingDao().getDailyGoalOnce(today) ?: DailyGoalEntity(dateKey = today)
        database.wellbeingDao().upsertDailyGoal(
            existing.copy(
                overallLimitMinutes = overallLimitMinutes.coerceIn(15, 480),
                targetMaxReels = targetMaxReels.coerceIn(5, 300),
                targetFocusMinutes = targetFocusMinutes.coerceIn(5, 240),
                warningThresholdPercent = warningThresholdPercent.coerceIn(50, 95),
                breakIntervalMinutes = breakIntervalMinutes.coerceIn(10, 90),
                updatedAtMs = System.currentTimeMillis()
            )
        )
        database.profileDao().getProfileOnce()?.let { profile ->
            database.profileDao().upsertProfile(
                profile.copy(
                    dailyTargetMinutes = overallLimitMinutes.coerceIn(15, 480),
                    dailyReelTarget = targetMaxReels.coerceIn(5, 300),
                    warningThresholdPercent = warningThresholdPercent.coerceIn(50, 95),
                    updatedAtMs = System.currentTimeMillis()
                )
            )
        }
        recomputeDailyAggregation(today)
    }

    override suspend fun recordFocusSession(label: String, targetMinutes: Int, completedMinutes: Int) {
        val today = DateUtils.todayKey()
        database.ensureSeedData(today)
        val now = System.currentTimeMillis()
        database.wellbeingDao().insertFocusSession(
            FocusSessionEntity(
                dateKey = today,
                label = label,
                targetDurationMinutes = targetMinutes,
                completedDurationMinutes = completedMinutes,
                startedAtMs = now - completedMinutes * 60_000L,
                endedAtMs = now,
                status = "COMPLETED"
            )
        )
        unlockAchievement("first_focus")
        val notifPrefs = database.profileDao().getNotificationPreferenceOnce()
        if (notifPrefs?.focusSessionNotificationsEnabled == true) {
            notificationManager.showFocusCompleted(completedMinutes)
        }
        recomputeDailyAggregation(today)
    }

    override suspend fun updateNotificationPreferences(pref: NotificationPreferenceEntity) {
        database.profileDao().upsertNotificationPreference(pref.copy(updatedAtMs = System.currentTimeMillis()))
        notificationManager.scheduleFromPreferences(pref)
    }

    override suspend fun updateDisplayName(name: String) {
        val clean = name.trim().take(40)
        if (clean.isEmpty()) return
        val existing = database.profileDao().getProfileOnce() ?: UserProfileEntity()
        database.profileDao().upsertProfile(
            existing.copy(displayName = clean, updatedAtMs = System.currentTimeMillis())
        )
    }

    override suspend fun unlockAchievement(achievementId: String) {
        val list = database.wellbeingDao().getAchievementsOnce()
        val target = list.firstOrNull { it.id == achievementId } ?: return
        if (!target.unlocked) {
            database.wellbeingDao().upsertAchievement(
                target.copy(unlocked = true, unlockedAtMs = System.currentTimeMillis())
            )
        }
    }

    override suspend fun exportReportsCsvUri(days: Int): Result<Uri> = runCatching {
        val rows = database.wellbeingDao().getRecentDailyStatsOnce(days)
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, "braintrack_report_${DateUtils.todayKey()}.csv")
        val header = "date,tracked_minutes,instagram_min,youtube_min,facebook_min,snapchat_min,manual_reels,estimated_scroll_activity,focus_minutes,brain_stage_level,wellbeing_score,goal_completed\n"
        val body = rows.joinToString("\n") { r ->
            "${r.dateKey},${r.totalTrackedMinutes},${r.instagramMinutes},${r.youtubeMinutes},${r.facebookMinutes},${r.snapchatMinutes},${r.manualReelCount},${r.estimatedScrollingActivity},${r.focusMinutesCompleted},${r.brainStageLevel},${r.wellbeingScore},${r.goalCompleted}"
        }
        file.writeText(header + body)
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    override suspend fun deleteAllLocalData() {
        database.deleteAllUserData(DateUtils.todayKey())
        preferencesStore.clearAllSettings()
    }

    private suspend fun recomputeDailyAggregation(dateKey: String) {
        val sessions = database.trackingDao().getSessionsForDateOnce(dateKey)
        val trackedApps = database.trackingDao().getTrackedAppsOnce()
        val selectedIds = trackedApps.filter { it.isSelected }.map { it.platformId }.toSet()

        val minutesByPlatform = mutableMapOf<String, Int>()
        for (session in sessions) {
            if (session.platformId in selectedIds) {
                val prev = minutesByPlatform[session.platformId] ?: 0
                minutesByPlatform[session.platformId] = prev + (session.durationMs / 60_000L).toInt()
            }
        }

        // Cross-check with UsageStats daily aggregate if available and higher than partial events
        if (usageStatsTracker.hasUsageAccessPermission() && preferencesStore.getSettingsOnce().trackingActive) {
            val selectedPkgs = trackedApps.filter { it.isSelected }.map { it.packageName }.toSet()
            val aggregateMillis = usageStatsTracker.queryTodayAggregateMillisByPackage(selectedPkgs)
            for ((pkg, ms) in aggregateMillis) {
                val platformId = SupportedPlatform.fromPackageName(pkg)?.id ?: continue
                val aggMinutes = (ms / 60_000L).toInt()
                val existingMin = minutesByPlatform[platformId] ?: 0
                if (aggMinutes > existingMin) {
                    minutesByPlatform[platformId] = aggMinutes
                }
            }
        }

        val igMin = minutesByPlatform[SupportedPlatform.INSTAGRAM.id] ?: 0
        val ytMin = minutesByPlatform[SupportedPlatform.YOUTUBE.id] ?: 0
        val fbMin = minutesByPlatform[SupportedPlatform.FACEBOOK.id] ?: 0
        val scMin = minutesByPlatform[SupportedPlatform.SNAPCHAT.id] ?: 0
        val totalMinutes = igMin + ytMin + fbMin + scMin

        val manualReels = database.trackingDao().getTotalManualReelsForDate(dateKey)
        val focusMinutes = database.wellbeingDao().getCompletedFocusMinutesForDate(dateKey)
        val goal = database.wellbeingDao().getDailyGoalOnce(dateKey) ?: DailyGoalEntity(dateKey = dateKey)
        val existingStats = database.wellbeingDao().getDailyStatsOnce(dateKey)
        val wasOverloaded = (existingStats?.brainStageLevel ?: 1) >= BrainStage.OVERLOADED.level

        val eval = BrainEvolutionEngine.evaluate(
            totalTrackedMinutes = totalMinutes,
            manualReelCount = manualReels,
            focusMinutesCompleted = focusMinutes,
            thresholds = WellbeingThresholds(
                dailyLimitMinutes = goal.overallLimitMinutes,
                warningPercent = goal.warningThresholdPercent,
                breakIntervalMinutes = goal.breakIntervalMinutes
            ),
            wasRecentlyOverloaded = wasOverloaded
        )

        val goalCompleted = totalMinutes <= goal.overallLimitMinutes && manualReels <= goal.targetMaxReels
        val xpEarned = BrainEvolutionEngine.calculateXpDelta(
            goalMet = goalCompleted,
            focusMinutesCompleted = focusMinutes,
            stage = eval.stage
        )

        database.wellbeingDao().upsertDailyStats(
            DailyStatisticsEntity(
                dateKey = dateKey,
                totalTrackedMinutes = totalMinutes,
                instagramMinutes = igMin,
                youtubeMinutes = ytMin,
                facebookMinutes = fbMin,
                snapchatMinutes = scMin,
                manualReelCount = manualReels,
                estimatedScrollingActivity = eval.estimatedReelsFromUsage,
                focusMinutesCompleted = focusMinutes,
                brainStageLevel = eval.stage.level,
                wellbeingScore = eval.wellbeingScore,
                goalCompleted = goalCompleted,
                syncedToCloud = false,
                updatedAtMs = System.currentTimeMillis()
            )
        )

        database.wellbeingDao().upsertDailyGoal(goal.copy(achieved = goalCompleted))

        database.wellbeingDao().upsertBrainProgress(
            BrainProgressEntity(
                dateKey = dateKey,
                stageLevel = eval.stage.level,
                wellbeingScore = eval.wellbeingScore,
                xpEarned = xpEarned,
                recoveryGoalTitle = eval.stage.recoveryGoal,
                recoveryProgressPercent = eval.recoveryProgressPercent,
                motivationalMessage = eval.stage.motivationalMessage,
                updatedAtMs = System.currentTimeMillis()
            )
        )

        if (eval.stage == BrainStage.RECOVERY) {
            unlockAchievement("phoenix_recovery")
        }
        if (eval.stage == BrainStage.HEALTHY && focusMinutes >= 15) {
            unlockAchievement("clarity_keeper")
        }

        // Trigger limit warning if threshold crossed once per day
        val notifPrefs = database.profileDao().getNotificationPreferenceOnce()
        if (notifPrefs?.limitWarningsEnabled == true &&
            eval.usagePercentOfLimit >= goal.warningThresholdPercent &&
            lastLimitAlertDate != dateKey &&
            totalMinutes > 0
        ) {
            lastLimitAlertDate = dateKey
            notificationManager.showLimitWarning(totalMinutes, goal.overallLimitMinutes)
        }
    }

    private suspend fun evaluatePreviousDayStreak(previousDateKey: String) {
        val prevStats = database.wellbeingDao().getDailyStatsOnce(previousDateKey) ?: return
        val profile = database.profileDao().getProfileOnce() ?: return
        val newStreak = if (prevStats.goalCompleted) profile.currentStreakDays + 1 else 0
        val newLongest = maxOf(profile.longestStreakDays, newStreak)
        val xpBonus = BrainEvolutionEngine.calculateXpDelta(
            goalMet = prevStats.goalCompleted,
            focusMinutesCompleted = prevStats.focusMinutesCompleted,
            stage = BrainStage.fromLevel(prevStats.brainStageLevel)
        )
        database.profileDao().upsertProfile(
            profile.copy(
                currentStreakDays = newStreak,
                longestStreakDays = newLongest,
                totalXp = profile.totalXp + xpBonus,
                updatedAtMs = System.currentTimeMillis()
            )
        )
        if (newStreak >= 3) unlockAchievement("streak_3")
        if (newStreak >= 7) unlockAchievement("streak_7")
    }
}
