package com.example.monetization

import com.example.domain.model.PremiumEntitlementContract
import com.example.domain.model.SubscriptionTier

/**
 * Platform-independent billing interface.
 * Android: Implement using Google Play Billing Library (BillingClient) when product SKUs are live.
 * iOS: Implement using StoreKit 2 (Product.purchase / Transaction.currentEntitlements).
 */
interface BillingGateway {
    val isBillingConfigured: Boolean
    suspend fun queryAvailablePlans(): List<PremiumPlanDescriptor>
    suspend fun restoreEntitlement(): PremiumEntitlementContract
}

data class PremiumPlanDescriptor(
    val productId: String,
    val title: String,
    val description: String,
    val formattedPricePlaceholder: String,
    val billingPeriod: String
)

/**
 * Platform-independent ad placement interface.
 * Remains strictly inactive until AdMob App ID, ad unit IDs, and user consent (UMP) are configured.
 */
interface AdPlacementGateway {
    val isAdMobConfigured: Boolean
    val consentObtained: Boolean
    fun shouldShowBanner(tier: SubscriptionTier): Boolean =
        isAdMobConfigured && consentObtained && tier == SubscriptionTier.FREE
}

class UnconfiguredPlayBillingGateway : BillingGateway {
    override val isBillingConfigured: Boolean = false

    override suspend fun queryAvailablePlans(): List<PremiumPlanDescriptor> = listOf(
        PremiumPlanDescriptor(
            productId = "braintrack_pro_monthly",
            title = "BrainTrack Pro Monthly",
            description = "Extended 90-day analytics, custom themes, advanced challenges, and custom brain skins.",
            formattedPricePlaceholder = "Configured via Play Console",
            billingPeriod = "Monthly"
        ),
        PremiumPlanDescriptor(
            productId = "braintrack_pro_annual",
            title = "BrainTrack Pro Annual",
            description = "Full year of deep insights and social wellbeing challenges.",
            formattedPricePlaceholder = "Configured via Play Console",
            billingPeriod = "Yearly"
        )
    )

    override suspend fun restoreEntitlement(): PremiumEntitlementContract =
        PremiumEntitlementContract(
            tier = SubscriptionTier.FREE,
            provider = "google_play_billing",
            isActive = true,
            expiresAtEpochMs = null
        )
}

class UnconfiguredAdMobGateway : AdPlacementGateway {
    override val isAdMobConfigured: Boolean = false
    override val consentObtained: Boolean = false
}

object EntitlementManager {
    val freeFeatures: List<String> = listOf(
        "Real-time UsageStats reel & app tracker",
        "Daily wellbeing stats & 7-day summary",
        "Daily goals, limits & break reminders",
        "5-stage Brain Evolution companion",
        "Focus timer & distraction-free sessions"
    )

    val premiumFeatures: List<String> = listOf(
        "Extended 90-day & monthly trend reports",
        "Additional ambient focus & dashboard themes",
        "Advanced friend challenges & custom groups",
        "Custom brain character skins & badges",
        "Deep scroll-pattern breakdown analytics"
    )
}
