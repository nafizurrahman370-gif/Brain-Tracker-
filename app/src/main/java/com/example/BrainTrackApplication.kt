package com.example

import android.app.Application
import com.example.data.local.BrainTrackDatabase
import com.example.data.preferences.UserPreferencesStore
import com.example.data.remote.FirestoreSyncRepository
import com.example.monetization.AdPlacementGateway
import com.example.monetization.BillingGateway
import com.example.monetization.UnconfiguredAdMobGateway
import com.example.monetization.UnconfiguredPlayBillingGateway
import com.example.notifications.BrainTrackNotificationManager
import com.example.tracking.AndroidTrackingRepository
import com.example.tracking.TrackingRepository
import com.example.tracking.UsageStatsTracker

class AppContainer(application: Application) {
    val database: BrainTrackDatabase = BrainTrackDatabase.getInstance(application)
    val preferencesStore: UserPreferencesStore = UserPreferencesStore(application)
    val usageStatsTracker: UsageStatsTracker = UsageStatsTracker(application)
    val notificationManager: BrainTrackNotificationManager = BrainTrackNotificationManager(application).apply {
        ensureChannels()
    }
    val trackingRepository: TrackingRepository = AndroidTrackingRepository(
        context = application,
        database = database,
        preferencesStore = preferencesStore,
        usageStatsTracker = usageStatsTracker,
        notificationManager = notificationManager
    )
    val firestoreSyncRepository: FirestoreSyncRepository by lazy {
        FirestoreSyncRepository(application)
    }
    val billingGateway: BillingGateway = UnconfiguredPlayBillingGateway()
    val adPlacementGateway: AdPlacementGateway = UnconfiguredAdMobGateway()
}

class BrainTrackApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
