package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.brainTrackDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "braintrack_settings"
)

data class UserSettings(
    val darkModeEnabled: Boolean = true,
    val followSystemTheme: Boolean = false,
    val languageCode: String = "en",
    val onboardingCompleted: Boolean = false,
    val trackingActive: Boolean = false,
    val socialSharingEnabled: Boolean = false,
    val lastDailyResetDate: String = "",
    val lastBootTimestampMs: Long = 0L,
    val lastSyncEpochMs: Long = 0L,
    val isPremiumUnlocked: Boolean = false
)

class UserPreferencesStore(private val context: Context) {

    private object Keys {
        val DARK_MODE = booleanPreferencesKey("dark_mode_enabled")
        val FOLLOW_SYSTEM = booleanPreferencesKey("follow_system_theme")
        val LANGUAGE = stringPreferencesKey("language_code")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_completed")
        val TRACKING_ACTIVE = booleanPreferencesKey("tracking_active")
        val SOCIAL_SHARING = booleanPreferencesKey("social_sharing_enabled")
        val LAST_RESET_DATE = stringPreferencesKey("last_daily_reset_date")
        val LAST_BOOT_MS = longPreferencesKey("last_boot_timestamp_ms")
        val LAST_SYNC_MS = longPreferencesKey("last_sync_epoch_ms")
        val PREMIUM_UNLOCKED = booleanPreferencesKey("is_premium_unlocked")
    }

    val settingsFlow: Flow<UserSettings> = context.brainTrackDataStore.data.map { prefs ->
        UserSettings(
            darkModeEnabled = prefs[Keys.DARK_MODE] ?: true,
            followSystemTheme = prefs[Keys.FOLLOW_SYSTEM] ?: false,
            languageCode = prefs[Keys.LANGUAGE] ?: "en",
            onboardingCompleted = prefs[Keys.ONBOARDING_DONE] ?: false,
            trackingActive = prefs[Keys.TRACKING_ACTIVE] ?: false,
            socialSharingEnabled = prefs[Keys.SOCIAL_SHARING] ?: false,
            lastDailyResetDate = prefs[Keys.LAST_RESET_DATE] ?: "",
            lastBootTimestampMs = prefs[Keys.LAST_BOOT_MS] ?: 0L,
            lastSyncEpochMs = prefs[Keys.LAST_SYNC_MS] ?: 0L,
            isPremiumUnlocked = prefs[Keys.PREMIUM_UNLOCKED] ?: false
        )
    }

    suspend fun getSettingsOnce(): UserSettings = settingsFlow.first()

    suspend fun setDarkMode(enabled: Boolean) {
        context.brainTrackDataStore.edit {
            it[Keys.DARK_MODE] = enabled
            it[Keys.FOLLOW_SYSTEM] = false
        }
    }

    suspend fun setFollowSystemTheme(follow: Boolean) {
        context.brainTrackDataStore.edit { it[Keys.FOLLOW_SYSTEM] = follow }
    }

    suspend fun setLanguageCode(code: String) {
        context.brainTrackDataStore.edit { it[Keys.LANGUAGE] = code }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.brainTrackDataStore.edit { it[Keys.ONBOARDING_DONE] = completed }
    }

    suspend fun setTrackingActive(active: Boolean) {
        context.brainTrackDataStore.edit { it[Keys.TRACKING_ACTIVE] = active }
    }

    suspend fun setSocialSharingEnabled(enabled: Boolean) {
        context.brainTrackDataStore.edit { it[Keys.SOCIAL_SHARING] = enabled }
    }

    suspend fun setLastDailyResetDate(dateKey: String) {
        context.brainTrackDataStore.edit { it[Keys.LAST_RESET_DATE] = dateKey }
    }

    suspend fun setLastBootTimestamp(epochMs: Long) {
        context.brainTrackDataStore.edit { it[Keys.LAST_BOOT_MS] = epochMs }
    }

    suspend fun setLastSyncEpoch(epochMs: Long) {
        context.brainTrackDataStore.edit { it[Keys.LAST_SYNC_MS] = epochMs }
    }

    suspend fun clearAllSettings() {
        context.brainTrackDataStore.edit { it.clear() }
    }
}
