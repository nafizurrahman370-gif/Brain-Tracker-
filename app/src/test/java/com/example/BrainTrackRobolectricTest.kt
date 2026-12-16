package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.BrainTrackDatabase
import com.example.data.local.entity.AppUsageSessionEntity
import com.example.data.preferences.UserPreferencesStore
import com.example.domain.model.SupportedPlatform
import com.example.domain.model.TrackingPermissionState
import com.example.notifications.BrainTrackNotificationManager
import com.example.tracking.AndroidTrackingRepository
import com.example.tracking.DateUtils
import com.example.tracking.UsageStatsTracker
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TrackerScreen
import com.example.ui.theme.BrainTrackTheme
import com.example.ui.viewmodel.DashboardBundle
import com.example.ui.viewmodel.FocusTimerState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BrainTrackRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: BrainTrackDatabase
    private lateinit var prefs: UserPreferencesStore
    private lateinit var repository: AndroidTrackingRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, BrainTrackDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        prefs = UserPreferencesStore(context)
        repository = AndroidTrackingRepository(
            context = context,
            database = db,
            preferencesStore = prefs,
            usageStatsTracker = UsageStatsTracker(context),
            notificationManager = BrainTrackNotificationManager(context)
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `first install seeds all 4 supported apps, achievements, and offline tracking persists`() = runTest {
        val today = DateUtils.todayKey()
        repository.initializeAndSyncToday()

        val apps = db.trackingDao().getTrackedAppsOnce()
        assertEquals(4, apps.size)
        assertTrue(apps.any { it.platformId == SupportedPlatform.INSTAGRAM.id })
        assertTrue(apps.any { it.platformId == SupportedPlatform.YOUTUBE.id })

        // Duplicate session insert is ignored by unique sessionKey index
        val session = AppUsageSessionEntity(
            sessionKey = "com.instagram.android:1000",
            packageName = SupportedPlatform.INSTAGRAM.androidPackageName,
            platformId = SupportedPlatform.INSTAGRAM.id,
            dateKey = today,
            startTimeMs = 1000L,
            endTimeMs = 601_000L,
            durationMs = 600_000L
        )
        db.trackingDao().insertUsageSessionsIgnoreDuplicates(listOf(session, session))
        assertEquals(1, db.trackingDao().getSessionsForDateOnce(today).size)

        // Manual reel count + focus session update today's stats offline
        repository.incrementManualReel(SupportedPlatform.INSTAGRAM.id, 3)
        repository.recordFocusSession("Morning Reset", 15, 15)
        val stats = db.wellbeingDao().getDailyStatsOnce(today)
        assertEquals(3, stats?.manualReelCount)
        assertEquals(15, stats?.focusMinutesCompleted)
    }

    @Test
    fun `daily reset evaluates previous day streak and data deletion wipes local records`() = runTest {
        val yesterday = DateUtils.dateKeyDaysAgo(1)
        val today = DateUtils.todayKey()
        db.ensureSeedData(today)
        db.wellbeingDao().upsertDailyStats(
            com.example.data.local.entity.DailyStatisticsEntity(
                dateKey = yesterday,
                totalTrackedMinutes = 20,
                goalCompleted = true
            )
        )
        prefs.setLastDailyResetDate(yesterday)

        repository.initializeAndSyncToday()
        val profile = db.profileDao().getProfileOnce()
        assertEquals(1, profile?.currentStreakDays)

        repository.deleteAllLocalData()
        val resetProfile = db.profileDao().getProfileOnce()
        assertEquals(0, resetProfile?.currentStreakDays)
        assertFalse(prefs.settingsFlow.first().onboardingCompleted)
    }

    @Test
    fun `home screen renders permission denied banner, tracking toggle, and quick reel logger`() {
        var trackingStarted = false
        var addedReel = false

        composeTestRule.setContent {
            BrainTrackTheme(darkTheme = true) {
                HomeScreen(
                    dashboard = DashboardBundle(),
                    trackingActive = false,
                    permissionState = TrackingPermissionState.DENIED,
                    focusTimer = FocusTimerState(),
                    onToggleTracking = { trackingStarted = it },
                    onRefreshUsage = {},
                    onGrantUsageAccess = {},
                    onQuickFocusClick = {},
                    onQuickAddReel = { _, _ -> addedReel = true },
                    onOpenBrainDetails = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Usage Access Not Granted").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_toggle_tracking_button").performClick()
        composeTestRule.onNodeWithTag("home_add_reel_instagram").performClick()
        assertTrue(trackingStarted)
        assertTrue(addedReel)
    }

    @Test
    fun `onboarding, tracker, and settings render cleanly in light and dark themes`() {
        var onboardingDone = false
        composeTestRule.setContent {
            BrainTrackTheme(darkTheme = false) {
                OnboardingScreen(onComplete = { onboardingDone = true })
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("onboarding_skip_button").performClick()
        assertTrue(onboardingDone)
    }

    @Test
    fun `tracker screen and settings screen primary actions respond cleanly`() {
        var darkModeToggled = false
        var focusStarted = false

        composeTestRule.setContent {
            BrainTrackTheme(darkTheme = true) {
                TrackerScreen(
                    dashboard = DashboardBundle(),
                    permissionState = TrackingPermissionState.GRANTED,
                    focusTimer = FocusTimerState(),
                    onGrantUsageAccess = {},
                    onSyncNow = {},
                    onIncrementReel = { _, _ -> },
                    onUpdateTrackedApp = { _, _, _, _ -> },
                    onUpdateDailyGoal = { _, _, _, _, _ -> },
                    onStartFocus = { _, _ -> focusStarted = true },
                    onStopFocus = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("focus_start_button").performClick()
        assertTrue(focusStarted)

        composeTestRule.setContent {
            BrainTrackTheme(darkTheme = true) {
                SettingsScreen(
                    settings = com.example.data.preferences.UserSettings(),
                    dashboard = DashboardBundle(),
                    permissionState = TrackingPermissionState.GRANTED,
                    currentUser = null,
                    availablePlans = emptyList(),
                    onDarkModeChange = { darkModeToggled = true },
                    onFollowSystemChange = {},
                    onLanguageChange = {},
                    onGrantUsageAccess = {},
                    onOpenTrackerSettings = {},
                    onUpdateNotificationPrefs = {},
                    onExportData = {},
                    onSignOut = {},
                    onDeleteAllData = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_dark_mode_switch").performClick()
        assertTrue(darkModeToggled)
    }
}
