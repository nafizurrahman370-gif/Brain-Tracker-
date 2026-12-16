package com.example.domain.model

/**
 * Pure Kotlin business engine for computing Brain Evolution Stage and XP progression.
 * Designed to be platform-independent for direct reuse or porting to Swift on iOS.
 */
object BrainEvolutionEngine {

    data class BrainEvaluationResult(
        val stage: BrainStage,
        val wellbeingScore: Int,
        val usagePercentOfLimit: Int,
        val recoveryProgressPercent: Int,
        val estimatedReelsFromUsage: Int
    )

    fun evaluate(
        totalTrackedMinutes: Int,
        manualReelCount: Int,
        focusMinutesCompleted: Int,
        thresholds: WellbeingThresholds,
        wasRecentlyOverloaded: Boolean = false
    ): BrainEvaluationResult {
        val safeLimit = thresholds.dailyLimitMinutes.coerceAtLeast(10)
        val usagePercent = ((totalTrackedMinutes.toFloat() / safeLimit) * 100f).toInt().coerceAtLeast(0)

        // Estimated scrolling activity is explicitly labeled as an estimate, distinct from manual reels
        val estimatedReels = estimateScrollingActivityCount(totalTrackedMinutes, manualReelCount)

        // Focus minutes offset fatigue and unlock Recovery Brain stage if user bounced back
        val effectiveLoadPercent = (usagePercent - (focusMinutesCompleted / 2)).coerceAtLeast(0)

        val stage = when {
            wasRecentlyOverloaded && focusMinutesCompleted >= thresholds.recoveryFocusMinutesTarget ->
                BrainStage.RECOVERY
            usagePercent > thresholds.tiredMaxPercent && focusMinutesCompleted >= thresholds.recoveryFocusMinutesTarget ->
                BrainStage.RECOVERY
            effectiveLoadPercent <= thresholds.healthyMaxPercent && manualReelCount <= 25 ->
                BrainStage.HEALTHY
            effectiveLoadPercent <= thresholds.normalMaxPercent && manualReelCount <= 60 ->
                BrainStage.NORMAL
            effectiveLoadPercent <= thresholds.tiredMaxPercent ->
                BrainStage.TIRED
            else ->
                BrainStage.OVERLOADED
        }

        val rawScore = (100 - (effectiveLoadPercent * 0.65f) + (focusMinutesCompleted * 0.6f))
            .toInt()
            .coerceIn(5, 100)

        val recoveryProgress = ((focusMinutesCompleted.toFloat() / thresholds.recoveryFocusMinutesTarget.coerceAtLeast(1)) * 100f)
            .toInt()
            .coerceIn(0, 100)

        return BrainEvaluationResult(
            stage = stage,
            wellbeingScore = rawScore,
            usagePercentOfLimit = usagePercent,
            recoveryProgressPercent = recoveryProgress,
            estimatedReelsFromUsage = estimatedReels
        )
    }

    /**
     * Computes estimated scrolling activity strictly from tracked foreground minutes using
     * a transparent average pacing heuristic (~0.75 min per short-form item).
     * Never claims foreground duration equals exact reels watched.
     */
    fun estimateScrollingActivityCount(totalTrackedMinutes: Int, manualReelCount: Int): Int {
        if (totalTrackedMinutes <= 0) return 0
        val estimatedFromMinutes = (totalTrackedMinutes / 0.75).toInt()
        return estimatedFromMinutes.coerceAtLeast(manualReelCount)
    }

    fun calculateXpDelta(
        goalMet: Boolean,
        focusMinutesCompleted: Int,
        stage: BrainStage
    ): Int {
        val baseXp = when (stage) {
            BrainStage.HEALTHY -> 40
            BrainStage.NORMAL -> 25
            BrainStage.RECOVERY -> 35
            BrainStage.TIRED -> 10
            BrainStage.OVERLOADED -> 5
        }
        val focusBonus = focusMinutesCompleted * 2
        val goalBonus = if (goalMet) 30 else 0
        return baseXp + focusBonus + goalBonus
    }
}
