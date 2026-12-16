package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.NotificationPreferenceEntity
import com.example.data.preferences.UserSettings
import com.example.domain.model.TrackingPermissionState
import com.example.monetization.EntitlementManager
import com.example.monetization.PremiumPlanDescriptor
import com.example.ui.components.BrainTrackGradientCard
import com.example.ui.viewmodel.DashboardBundle
import com.google.firebase.auth.FirebaseUser

@Composable
fun SettingsScreen(
    settings: UserSettings,
    dashboard: DashboardBundle,
    permissionState: TrackingPermissionState,
    currentUser: FirebaseUser?,
    availablePlans: List<PremiumPlanDescriptor>,
    onDarkModeChange: (Boolean) -> Unit,
    onFollowSystemChange: (Boolean) -> Unit,
    onLanguageChange: (String) -> Unit,
    onGrantUsageAccess: () -> Unit,
    onOpenTrackerSettings: () -> Unit,
    onUpdateNotificationPrefs: (NotificationPreferenceEntity) -> Unit,
    onExportData: () -> Unit,
    onSignOut: () -> Unit,
    onDeleteAllData: () -> Unit,
    modifier: Modifier = Modifier
) {
    val notifPrefs = dashboard.notificationPrefs ?: NotificationPreferenceEntity()
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showSupportDialog by remember { mutableStateOf(false) }
    var showProDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    fun ensureNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text("Settings & Privacy", style = MaterialTheme.typography.headlineLarge)
                Text(
                    text = "Theme, tracking controls, notifications, data ownership & support",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Appearance
            item {
                BrainTrackGradientCard(accentColor = MaterialTheme.colorScheme.primary) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Appearance", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    SettingsToggleRow(
                        title = "Dark Mode",
                        subtitle = "Deep navy & electric blue default aesthetic",
                        checked = settings.darkModeEnabled,
                        onCheckedChange = onDarkModeChange,
                        tag = "settings_dark_mode_switch"
                    )
                    SettingsToggleRow(
                        title = "Follow System Theme",
                        subtitle = "Automatically match device dark/light setting",
                        checked = settings.followSystemTheme,
                        onCheckedChange = onFollowSystemChange,
                        tag = "settings_system_theme_switch"
                    )
                }
            }

            // Language
            item {
                BrainTrackGradientCard(accentColor = MaterialTheme.colorScheme.secondary) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Language, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Language", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("en" to "English", "es" to "Español", "fr" to "Français", "bn" to "বাংলা").forEach { (code, label) ->
                            FilterChip(
                                selected = settings.languageCode == code,
                                onClick = { onLanguageChange(code) },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }

            // Tracking & App Limits shortcuts
            item {
                BrainTrackGradientCard(accentColor = MaterialTheme.colorScheme.primary) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Tracking & App Limits", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Usage Access status: ${if (permissionState == TrackingPermissionState.GRANTED) "Granted" else "Not Granted"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = onGrantUsageAccess) {
                            Text("Tracking Permissions")
                        }
                        OutlinedButton(onClick = onOpenTrackerSettings) {
                            Text("Apps & Daily Limits")
                        }
                    }
                }
            }

            // Notification Preferences
            item {
                BrainTrackGradientCard(accentColor = MaterialTheme.colorScheme.secondary) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Notifications", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    SettingsToggleRow(
                        title = "Daily Reminders",
                        subtitle = "Morning check-in (${notifPrefs.dailyReminderHour}:00)",
                        checked = notifPrefs.dailyReminderEnabled,
                        onCheckedChange = {
                            if (it) ensureNotificationPermission()
                            onUpdateNotificationPrefs(notifPrefs.copy(dailyReminderEnabled = it))
                        },
                        tag = "notif_daily_switch"
                    )
                    SettingsToggleRow(
                        title = "Limit Warnings",
                        subtitle = "Alert when approaching daily usage limit",
                        checked = notifPrefs.limitWarningsEnabled,
                        onCheckedChange = {
                            if (it) ensureNotificationPermission()
                            onUpdateNotificationPrefs(notifPrefs.copy(limitWarningsEnabled = it))
                        },
                        tag = "notif_limit_switch"
                    )
                    SettingsToggleRow(
                        title = "Break Notifications",
                        subtitle = "Mindful stretch reminders every ${notifPrefs.breakIntervalMinutes}m",
                        checked = notifPrefs.breakNotificationsEnabled,
                        onCheckedChange = {
                            if (it) ensureNotificationPermission()
                            onUpdateNotificationPrefs(notifPrefs.copy(breakNotificationsEnabled = it))
                        },
                        tag = "notif_break_switch"
                    )
                    SettingsToggleRow(
                        title = "Focus Session Alerts",
                        subtitle = "Notify when focus timer completes",
                        checked = notifPrefs.focusSessionNotificationsEnabled,
                        onCheckedChange = {
                            if (it) ensureNotificationPermission()
                            onUpdateNotificationPrefs(notifPrefs.copy(focusSessionNotificationsEnabled = it))
                        },
                        tag = "notif_focus_switch"
                    )
                    SettingsToggleRow(
                        title = "Streak Reminders & Daily Summary",
                        subtitle = "Evening summary at ${notifPrefs.dailySummaryHour}:00",
                        checked = notifPrefs.dailySummaryEnabled && notifPrefs.streakRemindersEnabled,
                        onCheckedChange = {
                            if (it) ensureNotificationPermission()
                            onUpdateNotificationPrefs(
                                notifPrefs.copy(dailySummaryEnabled = it, streakRemindersEnabled = it)
                            )
                        },
                        tag = "notif_summary_switch"
                    )
                }
            }

            // Privacy Dashboard & Data Controls
            item {
                BrainTrackGradientCard(accentColor = MaterialTheme.colorScheme.tertiary) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Policy, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Privacy Dashboard & Data", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "• Tracking data stored locally in encrypted device sandbox.\n" +
                            "• Cloud sync: ${if (currentUser != null) "Connected (${currentUser.email ?: currentUser.uid})" else "Local-Only (Not signed in)"}\n" +
                            "• Social leaderboard sharing: ${if (settings.socialSharingEnabled) "Enabled" else "Disabled"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(onClick = { showPrivacyDialog = true }, modifier = Modifier.weight(1f)) {
                            Text("Privacy Policy")
                        }
                        OutlinedButton(
                            onClick = onExportData,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_export_button")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Export Data")
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    if (currentUser != null) {
                        OutlinedButton(
                            onClick = onSignOut,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_signout_button")
                        ) {
                            Icon(Icons.Rounded.Logout, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sign Out of Google Account")
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    Button(
                        onClick = { showDeleteConfirm = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_delete_all_button")
                    ) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Delete Account & All Data")
                    }
                }
            }

            // Monetization / Pro & About / Support
            item {
                BrainTrackGradientCard(accentColor = MaterialTheme.colorScheme.primary) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showProDialog = true },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.WorkspacePremium, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Plans")
                        }
                        OutlinedButton(
                            onClick = { showAboutDialog = true },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Info, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("About")
                        }
                        OutlinedButton(
                            onClick = { showSupportDialog = true },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.SupportAgent, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Support")
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("BrainTrack Privacy Policy (Pre-Release)") },
            text = {
                Text(
                    "BrainTrack stores all app usage durations, manual reel logs, and focus sessions locally by default. " +
                        "UsageStatsManager only reads foreground session intervals for apps you explicitly select—never private messages, " +
                        "credentials, or screen pixels. Cloud sync and friend leaderboards are strictly opt-in via Google Sign-In. " +
                        "Placeholder Notice: Publish hosted privacy policy URL before Google Play & App Store submission."
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text("Close") }
            }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text("About BrainTrack") },
            text = {
                Text(
                    "BrainTrack v1.0\nApplication ID: com.braintrack.app\n\n" +
                        "Built for mindful short-form video habits with transparent UsageStats tracking, " +
                        "motivational Brain Evolution stages (non-medical game states), and iOS-ready architecture."
                )
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) { Text("OK") }
            }
        )
    }

    if (showSupportDialog) {
        AlertDialog(
            onDismissRequest = { showSupportDialog = false },
            title = { Text("Contact Support") },
            text = {
                Text("Need help with Usage Access permissions, data exports, or feedback?\n\nEmail: support@braintrack.app\nInclude your app version when reaching out.")
            },
            confirmButton = {
                TextButton(onClick = { showSupportDialog = false }) { Text("Done") }
            }
        )
    }

    if (showProDialog) {
        AlertDialog(
            onDismissRequest = { showProDialog = false },
            title = { Text("BrainTrack Free & Pro Plans") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Free Forever:", style = MaterialTheme.typography.titleSmall)
                    Text(EntitlementManager.freeFeatures.joinToString("\n") { "• $it" }, style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Pro Plan (Billing SDK Integration Ready):", style = MaterialTheme.typography.titleSmall)
                    Text(EntitlementManager.premiumFeatures.joinToString("\n") { "• $it" }, style = MaterialTheme.typography.bodySmall)
                    availablePlans.forEach { plan ->
                        Text(
                            text = "${plan.title} (${plan.billingPeriod}): ${plan.formattedPricePlaceholder}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showProDialog = false }) { Text("Close") }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Account & All Data?") },
            text = {
                Text("This permanently erases all local usage sessions, reel counts, focus history, settings, and synced cloud records. This action cannot be undone.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAllData()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete Everything")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag)
        )
    }
}
