package com.example.domain.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.FacebookTint
import com.example.ui.theme.InstagramTint
import com.example.ui.theme.SnapchatTint
import com.example.ui.theme.StageHealthyEmerald
import com.example.ui.theme.StageNormalBlue
import com.example.ui.theme.StageOverloadedCoral
import com.example.ui.theme.StageRecoveryViolet
import com.example.ui.theme.StageTiredAmber
import com.example.ui.theme.YouTubeTint

/**
 * Motivational brain progression stages.
 * NOTE: These represent gamified digital wellbeing states, NOT medical or clinical diagnoses.
 */
enum class BrainStage(
    val level: Int,
    val title: String,
    val subtitle: String,
    val motivationalMessage: String,
    val recoveryGoal: String,
    val rewardBadge: String,
    val accentColor: Color
) {
    HEALTHY(
        level = 1,
        title = "Healthy Brain",
        subtitle = "Sharp focus & balanced neural energy",
        motivationalMessage = "Your attention is crystal clear today. Keep protecting your deep work blocks!",
        recoveryGoal = "Maintain under 60% of daily limit & log 1 focus block",
        rewardBadge = "Clarity Crown",
        accentColor = StageHealthyEmerald
    ),
    NORMAL(
        level = 2,
        title = "Normal Brain",
        subtitle = "Steady rhythm within healthy bounds",
        motivationalMessage = "Good awareness so far. Consider a 5-minute screen-free stretch soon.",
        recoveryGoal = "Stay under 85% of daily limit with mindful breaks",
        rewardBadge = "Steady Mind",
        accentColor = StageNormalBlue
    ),
    TIRED(
        level = 3,
        title = "Tired Brain",
        subtitle = "Approaching scroll fatigue threshold",
        motivationalMessage = "Short-form loops are starting to drain focus. A quick pause will recharge you.",
        recoveryGoal = "Complete a 15-minute Focus Session to restore energy",
        rewardBadge = "Pause Seeker",
        accentColor = StageTiredAmber
    ),
    OVERLOADED(
        level = 4,
        title = "Overloaded Brain",
        subtitle = "Daily threshold exceeded — time to unplug",
        motivationalMessage = "Heavy scroll load detected. Step away for water, fresh air, or a focus reset.",
        recoveryGoal = "Complete a 25-minute Recovery Focus Session & pause reels",
        rewardBadge = "Reset Initiate",
        accentColor = StageOverloadedCoral
    ),
    RECOVERY(
        level = 5,
        title = "Recovery Brain",
        subtitle = "Actively rebuilding calm & deep attention",
        motivationalMessage = "You chose intentional focus over endless scrolling. Neural calm is returning!",
        recoveryGoal = "Finish your current recovery streak & protect tonight's wind-down",
        rewardBadge = "Phoenix Focus",
        accentColor = StageRecoveryViolet
    );

    companion object {
        fun fromLevel(level: Int): BrainStage =
            entries.firstOrNull { it.level == level } ?: HEALTHY
    }
}

enum class SupportedPlatform(
    val id: String,
    val displayName: String,
    val androidPackageName: String,
    val iosBundleIdentifier: String,
    val defaultLimitMinutes: Int,
    val estimatedMinutesPerReel: Double,
    val accentColor: Color
) {
    INSTAGRAM(
        id = "instagram",
        displayName = "Instagram",
        androidPackageName = "com.instagram.android",
        iosBundleIdentifier = "com.burbn.instagram",
        defaultLimitMinutes = 30,
        estimatedMinutesPerReel = 0.75,
        accentColor = InstagramTint
    ),
    YOUTUBE(
        id = "youtube",
        displayName = "YouTube",
        androidPackageName = "com.google.android.youtube",
        iosBundleIdentifier = "com.google.ios.youtube",
        defaultLimitMinutes = 45,
        estimatedMinutesPerReel = 0.85,
        accentColor = YouTubeTint
    ),
    FACEBOOK(
        id = "facebook",
        displayName = "Facebook",
        androidPackageName = "com.facebook.katana",
        iosBundleIdentifier = "com.facebook.Facebook",
        defaultLimitMinutes = 25,
        estimatedMinutesPerReel = 0.80,
        accentColor = FacebookTint
    ),
    SNAPCHAT(
        id = "snapchat",
        displayName = "Snapchat",
        androidPackageName = "com.snapchat.android",
        iosBundleIdentifier = "com.toyopagroup.picaboo",
        defaultLimitMinutes = 20,
        estimatedMinutesPerReel = 0.65,
        accentColor = SnapchatTint
    );

    companion object {
        fun fromPackageName(pkg: String): SupportedPlatform? =
            entries.firstOrNull { it.androidPackageName == pkg }

        fun fromId(id: String): SupportedPlatform? =
            entries.firstOrNull { it.id == id }
    }
}

enum class TrackingPermissionState {
    GRANTED,
    DENIED,
    NOT_REQUESTED
}

enum class SubscriptionTier {
    FREE,
    PREMIUM
}

data class WellbeingThresholds(
    val dailyLimitMinutes: Int = 90,
    val warningPercent: Int = 80,
    val healthyMaxPercent: Int = 45,
    val normalMaxPercent: Int = 80,
    val tiredMaxPercent: Int = 105,
    val breakIntervalMinutes: Int = 25,
    val recoveryFocusMinutesTarget: Int = 20
)
