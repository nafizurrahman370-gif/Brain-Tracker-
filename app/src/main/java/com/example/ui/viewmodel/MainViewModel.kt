package com.example.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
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
import com.example.data.preferences.UserSettings
import com.example.domain.model.TrackingPermissionState
import com.example.monetization.PremiumPlanDescriptor
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FocusTimerState(
    val isRunning: Boolean = false,
    val label: String = "Deep Focus",
    val targetMinutes: Int = 25,
    val remainingSeconds: Int = 25 * 60
)

data class DashboardBundle(
    val profile: UserProfileEntity? = null,
    val todayStats: DailyStatisticsEntity? = null,
    val todayGoal: DailyGoalEntity? = null,
    val brainProgress: BrainProgressEntity? = null,
    val trackedApps: List<TrackedApplicationEntity> = emptyList(),
    val recentStats: List<DailyStatisticsEntity> = emptyList(),
    val focusSessions: List<FocusSessionEntity> = emptyList(),
    val todaySessions: List<AppUsageSessionEntity> = emptyList(),
    val todayReelEntries: List<ReelCountEntity> = emptyList(),
    val achievements: List<AchievementEntity> = emptyList(),
    val notificationPrefs: NotificationPreferenceEntity? = null
)

class MainViewModel(
    private val container: AppContainer
) : ViewModel() {

    private val repo = container.trackingRepository
    private val prefs = container.preferencesStore

    val settings: StateFlow<UserSettings> = repo.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UserSettings()
    )

    val permissionState: StateFlow<TrackingPermissionState> = repo.permissionState

    private val primaryDataFlow = combine(
        repo.observeProfile(),
        repo.observeTodayStats(),
        repo.observeTodayGoal(),
        repo.observeBrainProgress(),
        repo.observeTrackedApps()
    ) { profile, stats, goal, brain, apps ->
        DashboardBundle(
            profile = profile,
            todayStats = stats,
            todayGoal = goal,
            brainProgress = brain,
            trackedApps = apps
        )
    }

    private val secondaryDataFlow = combine(
        repo.observeRecentDailyStats(30),
        repo.observeRecentFocusSessions(20),
        repo.observeTodaySessions(),
        repo.observeTodayReelEntries(),
        repo.observeAchievements()
    ) { recent, focus, sessions, reels, achievements ->
        DashboardBundle(
            recentStats = recent,
            focusSessions = focus,
            todaySessions = sessions,
            todayReelEntries = reels,
            achievements = achievements
        )
    }

    val dashboard: StateFlow<DashboardBundle> = combine(
        primaryDataFlow,
        secondaryDataFlow,
        repo.observeNotificationPreferences()
    ) { primary, secondary, notifPrefs ->
        primary.copy(
            recentStats = secondary.recentStats,
            focusSessions = secondary.focusSessions,
            todaySessions = secondary.todaySessions,
            todayReelEntries = secondary.todayReelEntries,
            achievements = secondary.achievements,
            notificationPrefs = notifPrefs
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = DashboardBundle()
    )

    private val _focusTimer = MutableStateFlow(FocusTimerState())
    val focusTimer: StateFlow<FocusTimerState> = _focusTimer.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _availablePlans = MutableStateFlow<List<PremiumPlanDescriptor>>(emptyList())
    val availablePlans: StateFlow<List<PremiumPlanDescriptor>> = _availablePlans.asStateFlow()

    private var timerJob: Job? = null

    init {
        viewModelScope.launch {
            repo.initializeAndSyncToday()
            _availablePlans.value = container.billingGateway.queryAvailablePlans()
        }
    }

    fun refreshUsageStats() {
        viewModelScope.launch {
            repo.syncUsageFromDevice()
        }
    }

    fun refreshPermissionState() {
        viewModelScope.launch {
            repo.refreshPermissionState()
        }
    }

    fun toggleTracking(active: Boolean) {
        viewModelScope.launch {
            repo.setTrackingActive(active)
            _statusBanner.value = if (active) {
                "Tracking started"
            } else {
                "Tracking paused"
            }
        }
    }

    fun incrementManualReel(platformId: String, delta: Int) {
        viewModelScope.launch {
            repo.incrementManualReel(platformId, delta)
        }
    }

    fun updateTrackedApp(
        packageName: String,
        isSelected: Boolean,
        dailyLimitMinutes: Int,
        restrictionEnabled: Boolean
    ) {
        viewModelScope.launch {
            repo.updateTrackedApp(packageName, isSelected, dailyLimitMinutes, restrictionEnabled)
        }
    }

    fun updateDailyGoal(
        overallLimitMinutes: Int,
        targetMaxReels: Int,
        targetFocusMinutes: Int,
        warningThresholdPercent: Int,
        breakIntervalMinutes: Int
    ) {
        viewModelScope.launch {
            repo.updateDailyGoal(
                overallLimitMinutes,
                targetMaxReels,
                targetFocusMinutes,
                warningThresholdPercent,
                breakIntervalMinutes
            )
            _statusBanner.value = "Daily wellbeing targets saved"
        }
    }

    fun startFocusTimer(minutes: Int, label: String = "Deep Focus") {
        timerJob?.cancel()
        val totalSecs = minutes.coerceAtLeast(1) * 60
        _focusTimer.value = FocusTimerState(
            isRunning = true,
            label = label,
            targetMinutes = minutes,
            remainingSeconds = totalSecs
        )
        timerJob = viewModelScope.launch {
            var remaining = totalSecs
            while (remaining > 0) {
                delay(1000L)
                remaining--
                _focusTimer.value = _focusTimer.value.copy(remainingSeconds = remaining)
            }
            _focusTimer.value = FocusTimerState(isRunning = false, targetMinutes = minutes, remainingSeconds = 0)
            repo.recordFocusSession(label = label, targetMinutes = minutes, completedMinutes = minutes)
            _statusBanner.value = "Completed ${minutes}m focus session!"
        }
    }

    fun stopFocusTimer(saveElapsedIfAny: Boolean) {
        timerJob?.cancel()
        val current = _focusTimer.value
        val elapsedMinutes = ((current.targetMinutes * 60 - current.remainingSeconds) / 60).coerceAtLeast(0)
        _focusTimer.value = FocusTimerState(isRunning = false, targetMinutes = current.targetMinutes)
        if (saveElapsedIfAny && elapsedMinutes >= 1) {
            viewModelScope.launch {
                repo.recordFocusSession(
                    label = current.label,
                    targetMinutes = current.targetMinutes,
                    completedMinutes = elapsedMinutes
                )
                _statusBanner.value = "Saved ${elapsedMinutes}m focus session"
            }
        }
    }

    fun completeOnboarding(dailyTargetMinutes: Int) {
        viewModelScope.launch {
            val existingGoal = dashboard.value.todayGoal
            repo.updateDailyGoal(
                overallLimitMinutes = dailyTargetMinutes,
                targetMaxReels = existingGoal?.targetMaxReels ?: 40,
                targetFocusMinutes = existingGoal?.targetFocusMinutes ?: 25,
                warningThresholdPercent = existingGoal?.warningThresholdPercent ?: 80,
                breakIntervalMinutes = existingGoal?.breakIntervalMinutes ?: 25
            )
            prefs.setOnboardingCompleted(true)
        }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch { prefs.setDarkMode(enabled) }
    }

    fun setFollowSystemTheme(follow: Boolean) {
        viewModelScope.launch { prefs.setFollowSystemTheme(follow) }
    }

    fun setLanguage(code: String) {
        viewModelScope.launch {
            prefs.setLanguageCode(code)
            _statusBanner.value = "Language preference updated"
        }
    }

    fun setSocialSharing(enabled: Boolean) {
        viewModelScope.launch {
            prefs.setSocialSharingEnabled(enabled)
        }
    }

    fun updateNotificationPrefs(pref: NotificationPreferenceEntity) {
        viewModelScope.launch {
            repo.updateNotificationPreferences(pref)
            _statusBanner.value = "Notification preferences saved"
        }
    }

    fun updateDisplayName(name: String) {
        viewModelScope.launch {
            repo.updateDisplayName(name)
        }
    }

    fun exportCsvReport(onReady: (Uri) -> Unit) {
        viewModelScope.launch {
            repo.exportReportsCsvUri(30)
                .onSuccess { uri -> onReady(uri) }
                .onFailure { _statusBanner.value = "Export failed: ${it.localizedMessage}" }
        }
    }

    fun deleteAllLocalData(onComplete: () -> Unit) {
        viewModelScope.launch {
            timerJob?.cancel()
            _focusTimer.value = FocusTimerState()
            repo.deleteAllLocalData()
            _statusBanner.value = "All local tracking data erased"
            onComplete()
        }
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return MainViewModel(container) as T
                }
            }
    }
}
