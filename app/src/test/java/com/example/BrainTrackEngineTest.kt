package com.example

import com.example.domain.model.BrainEvolutionEngine
import com.example.domain.model.BrainStage
import com.example.domain.model.SubscriptionTier
import com.example.domain.model.SupportedPlatform
import com.example.domain.model.WellbeingThresholds
import com.example.monetization.EntitlementManager
import com.example.monetization.UnconfiguredAdMobGateway
import com.example.monetization.UnconfiguredPlayBillingGateway
import com.example.tracking.DateUtils
import com.example.tracking.RawUsageEvent
import com.example.tracking.UsageStatsTracker
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BrainTrackEngineTest {

    @Test
    fun `brain evolution transitions across all 5 motivational stages`() {
        val thresholds = WellbeingThresholds(
            dailyLimitMinutes = 100,
            healthyMaxPercent = 45,
            normalMaxPercent = 80,
            tiredMaxPercent = 105,
            recoveryFocusMinutesTarget = 20
        )

        val healthy = BrainEvolutionEngine.evaluate(20, 10, 0, thresholds)
        assertEquals(BrainStage.HEALTHY, healthy.stage)

        val normal = BrainEvolutionEngine.evaluate(65, 20, 0, thresholds)
        assertEquals(BrainStage.NORMAL, normal.stage)

        val tired = BrainEvolutionEngine.evaluate(95, 30, 0, thresholds)
        assertEquals(BrainStage.TIRED, tired.stage)

        val overloaded = BrainEvolutionEngine.evaluate(130, 50, 0, thresholds)
        assertEquals(BrainStage.OVERLOADED, overloaded.stage)

        val recovery = BrainEvolutionEngine.evaluate(130, 50, 25, thresholds, wasRecentlyOverloaded = true)
        assertEquals(BrainStage.RECOVERY, recovery.stage)
    }

    @Test
    fun `estimated scrolling activity never undercounts manual reels and handles zero duration`() {
        assertEquals(0, BrainEvolutionEngine.estimateScrollingActivityCount(0, 0))
        val est = BrainEvolutionEngine.estimateScrollingActivityCount(30, 12)
        assertTrue(est >= 12)
        assertEquals(40, est)
    }

    @Test
    fun `xp delta rewards goal completion and focus minutes`() {
        val xpGoalMet = BrainEvolutionEngine.calculateXpDelta(
            goalMet = true,
            focusMinutesCompleted = 25,
            stage = BrainStage.HEALTHY
        )
        val xpMissed = BrainEvolutionEngine.calculateXpDelta(
            goalMet = false,
            focusMinutesCompleted = 0,
            stage = BrainStage.OVERLOADED
        )
        assertTrue(xpGoalMet > xpMissed)
        assertEquals(120, xpGoalMet)
        assertEquals(5, xpMissed)
    }

    @Test
    fun `usage session builder prevents duplicate events and closes on device shutdown`() {
        val ig = SupportedPlatform.INSTAGRAM.androidPackageName
        val yt = SupportedPlatform.YOUTUBE.androidPackageName
        val fb = SupportedPlatform.FACEBOOK.androidPackageName
        val selected = setOf(ig, yt)

        val events = listOf(
            // Duplicate RESUMED at same timestamp should be ignored cleanly
            RawUsageEvent(ig, 1, 10_000L),
            RawUsageEvent(ig, 1, 10_000L),
            RawUsageEvent(ig, 2, 130_000L), // 120s
            // Unselected app (Facebook) must be ignored
            RawUsageEvent(fb, 1, 140_000L),
            RawUsageEvent(fb, 2, 180_000L),
            // Open session interrupted by DEVICE_SHUTDOWN (26)
            RawUsageEvent(yt, 1, 200_000L),
            RawUsageEvent("", 26, 260_000L)  // 60s
        )

        val sessions = UsageStatsTracker.buildSessionsFromRawEvents(
            rawEvents = events,
            selectedPackages = selected,
            dateKey = "2026-12-16",
            windowEndMs = 300_000L
        )

        assertEquals(2, sessions.size)
        assertEquals(120_000L, sessions[0].durationMs)
        assertEquals(60_000L, sessions[1].durationMs)
        assertEquals("com.instagram.android:10000", sessions[0].sessionKey)
        assertEquals("com.google.android.youtube:200000", sessions[1].sessionKey)
    }

    @Test
    fun `supported platforms map Android packages and iOS bundle IDs`() {
        assertEquals(4, SupportedPlatform.entries.size)
        assertEquals(SupportedPlatform.INSTAGRAM, SupportedPlatform.fromPackageName("com.instagram.android"))
        assertEquals(SupportedPlatform.YOUTUBE, SupportedPlatform.fromPackageName("com.google.android.youtube"))
        assertEquals(SupportedPlatform.FACEBOOK, SupportedPlatform.fromPackageName("com.facebook.katana"))
        assertEquals(SupportedPlatform.SNAPCHAT, SupportedPlatform.fromPackageName("com.snapchat.android"))
        assertNull(SupportedPlatform.fromPackageName("com.unknown.app"))
    }

    @Test
    fun `date utils formats durations and date keys consistently`() {
        assertEquals("45m", DateUtils.formatDurationMinutes(45))
        assertEquals("1h 30m", DateUtils.formatDurationMinutes(90))
        assertEquals("0m", DateUtils.formatDurationMinutes(-5))
        assertEquals("Wed", DateUtils.shortDayLabel("2026-12-16"))
    }

    @Test
    fun `monetization gateways stay inactive until configured and keep free features accessible`() = runTest {
        val billing = UnconfiguredPlayBillingGateway()
        val ads = UnconfiguredAdMobGateway()

        assertFalse(billing.isBillingConfigured)
        assertFalse(ads.isAdMobConfigured)
        assertFalse(ads.shouldShowBanner(SubscriptionTier.FREE))
        assertTrue(billing.queryAvailablePlans().isNotEmpty())
        assertEquals(SubscriptionTier.FREE, billing.restoreEntitlement().tier)
        assertNotNull(EntitlementManager.freeFeatures)
        assertTrue(EntitlementManager.freeFeatures.isNotEmpty())
    }
}
