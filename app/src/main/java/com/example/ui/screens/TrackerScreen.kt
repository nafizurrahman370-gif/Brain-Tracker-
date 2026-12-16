package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.SupportedPlatform
import com.example.domain.model.TrackingPermissionState
import com.example.tracking.DateUtils
import com.example.ui.components.BrainTrackGradientCard
import com.example.ui.components.EmptyStateView
import com.example.ui.theme.BrainTrackMono
import com.example.ui.viewmodel.DashboardBundle
import com.example.ui.viewmodel.FocusTimerState

@Composable
fun TrackerScreen(
    dashboard: DashboardBundle,
    permissionState: TrackingPermissionState,
    focusTimer: FocusTimerState,
    onGrantUsageAccess: () -> Unit,
    onSyncNow: () -> Unit,
    onIncrementReel: (platformId: String, delta: Int) -> Unit,
    onUpdateTrackedApp: (packageName: String, isSelected: Boolean, limitMinutes: Int, restrictionEnabled: Boolean) -> Unit,
    onUpdateDailyGoal: (overallLimit: Int, maxReels: Int, focusMin: Int, warningPct: Int, breakMin: Int) -> Unit,
    onStartFocus: (minutes: Int, label: String) -> Unit,
    onStopFocus: (saveElapsed: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val todayGoal = dashboard.todayGoal
    var overallLimitSlider by remember(todayGoal?.overallLimitMinutes) {
        mutableFloatStateOf((todayGoal?.overallLimitMinutes ?: 90).toFloat())
    }
    var warningPctSlider by remember(todayGoal?.warningThresholdPercent) {
        mutableFloatStateOf((todayGoal?.warningThresholdPercent ?: 80).toFloat())
    }
    var breakIntervalSlider by remember(todayGoal?.breakIntervalMinutes) {
        mutableFloatStateOf((todayGoal?.breakIntervalMinutes ?: 25).toFloat())
    }
    var selectedFocusPreset by remember { mutableStateOf(25) }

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
                Text("Reel & Focus Tracker", style = MaterialTheme.typography.headlineLarge)
                Text(
                    text = "UsageStatsManager foreground tracking, manual reel counter & Focus Sanctuary",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Usage Access Card
            item {
                BrainTrackGradientCard(
                    accentColor = if (permissionState == TrackingPermissionState.GRANTED) {
                        MaterialTheme.colorScheme.tertiary
                    } else {
                        MaterialTheme.colorScheme.error
                    }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (permissionState == TrackingPermissionState.GRANTED) {
                                Icons.Rounded.CheckCircle
                            } else {
                                Icons.Rounded.Security
                            },
                            contentDescription = "Usage permission status",
                            tint = if (permissionState == TrackingPermissionState.GRANTED) {
                                MaterialTheme.colorScheme.tertiary
                            } else {
                                MaterialTheme.colorScheme.error
                            }
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (permissionState == TrackingPermissionState.GRANTED) {
                                    "Usage Access Active"
                                } else {
                                    "Usage Access Required for Auto-Sync"
                                },
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Reads foreground app duration only. Never inspects private messages or screen content.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = onGrantUsageAccess,
                            modifier = Modifier.testTag("tracker_usage_settings_button")
                        ) {
                            Text(
                                if (permissionState == TrackingPermissionState.GRANTED) "Manage Access"
                                else "Grant Access"
                            )
                        }
                        Button(
                            onClick = onSyncNow,
                            modifier = Modifier.testTag("tracker_sync_now_button")
                        ) {
                            Text("Sync Sessions")
                        }
                    }
                }
            }

            // Focus Sanctuary Card
            item {
                BrainTrackGradientCard(accentColor = MaterialTheme.colorScheme.secondary) {
                    Image(
                        painter = painterResource(id = R.drawable.img_focus_sanctuary_1797430743726),
                        contentDescription = "Focus Sanctuary artwork",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(124.dp)
                            .clip(MaterialTheme.shapes.medium)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.SelfImprovement,
                                contentDescription = "Focus Timer",
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Focus Timer", style = MaterialTheme.typography.titleLarge)
                        }
                        val mins = focusTimer.remainingSeconds / 60
                        val secs = focusTimer.remainingSeconds % 60
                        Text(
                            text = "%02d:%02d".format(mins, secs),
                            style = BrainTrackMono.MetricHero,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(15, 25, 45).forEach { preset ->
                            val selected = selectedFocusPreset == preset
                            FilledTonalButton(
                                onClick = { selectedFocusPreset = preset },
                                enabled = !focusTimer.isRunning,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("focus_preset_$preset")
                            ) {
                                Text(
                                    text = "${preset}m",
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    if (focusTimer.isRunning) {
                        Button(
                            onClick = { onStopFocus(true) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("focus_stop_button")
                        ) {
                            Icon(Icons.Rounded.Stop, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("End Focus Session")
                        }
                    } else {
                        Button(
                            onClick = { onStartFocus(selectedFocusPreset, "Deep Focus") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("focus_start_button")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Start ${selectedFocusPreset}m Focus")
                        }
                    }
                }
            }

            // Supported Apps: Manual Counter + Limits + Soft Restriction Toggle
            item {
                Text("Supported Apps & Limits", style = MaterialTheme.typography.titleLarge)
            }

            items(dashboard.trackedApps, key = { it.packageName }) { app ->
                val platform = SupportedPlatform.fromId(app.platformId)
                val accent = platform?.accentColor ?: MaterialTheme.colorScheme.primary
                val todayMinutes = when (app.platformId) {
                    SupportedPlatform.INSTAGRAM.id -> dashboard.todayStats?.instagramMinutes ?: 0
                    SupportedPlatform.YOUTUBE.id -> dashboard.todayStats?.youtubeMinutes ?: 0
                    SupportedPlatform.FACEBOOK.id -> dashboard.todayStats?.facebookMinutes ?: 0
                    SupportedPlatform.SNAPCHAT.id -> dashboard.todayStats?.snapchatMinutes ?: 0
                    else -> 0
                }
                val appReels = dashboard.todayReelEntries
                    .filter { it.platformId == app.platformId }
                    .sumOf { it.countDelta }

                BrainTrackGradientCard(accentColor = accent) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(accent)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(app.displayName, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "${todayMinutes}m / ${app.dailyLimitMinutes}m limit • $appReels reels",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = app.isSelected,
                            onCheckedChange = { checked ->
                                onUpdateTrackedApp(
                                    app.packageName,
                                    checked,
                                    app.dailyLimitMinutes,
                                    app.restrictionEnabled
                                )
                            },
                            modifier = Modifier.testTag("app_toggle_${app.platformId}")
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Manual Reels:", style = MaterialTheme.typography.labelLarge)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onIncrementReel(app.platformId, -1) },
                                modifier = Modifier.testTag("reel_minus_${app.platformId}")
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Decrease ${app.displayName} reels")
                            }
                            Text(
                                text = "$appReels",
                                style = BrainTrackMono.MetricMedium,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                            IconButton(
                                onClick = { onIncrementReel(app.platformId, 1) },
                                modifier = Modifier.testTag("reel_plus_${app.platformId}")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Add 1 ${app.displayName} reel")
                            }
                            FilledTonalButton(
                                onClick = { onIncrementReel(app.platformId, 5) },
                                modifier = Modifier.testTag("reel_plus5_${app.platformId}")
                            ) {
                                Text("+5")
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Reversible Pause Reminder", style = MaterialTheme.typography.labelLarge)
                            Text(
                                text = "Alerts when ${app.displayName} hits ${app.dailyLimitMinutes}m (no forced blocking)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = app.restrictionEnabled,
                            onCheckedChange = { enabled ->
                                onUpdateTrackedApp(
                                    app.packageName,
                                    app.isSelected,
                                    app.dailyLimitMinutes,
                                    enabled
                                )
                            },
                            modifier = Modifier.testTag("restriction_toggle_${app.platformId}")
                        )
                    }
                }
            }

            // Daily Limits & Break Thresholds Editor
            item {
                BrainTrackGradientCard(accentColor = MaterialTheme.colorScheme.primary) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Tune, contentDescription = "Limits", tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Daily Limits & Break Rules", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Overall Daily Limit: ${overallLimitSlider.toInt()}m", style = MaterialTheme.typography.labelLarge)
                    Slider(
                        value = overallLimitSlider,
                        onValueChange = { overallLimitSlider = it },
                        valueRange = 20f..240f,
                        steps = 21
                    )
                    Text("Warning Threshold: ${warningPctSlider.toInt()}%", style = MaterialTheme.typography.labelLarge)
                    Slider(
                        value = warningPctSlider,
                        onValueChange = { warningPctSlider = it },
                        valueRange = 50f..95f,
                        steps = 8
                    )
                    Text("Break Reminder Every: ${breakIntervalSlider.toInt()}m", style = MaterialTheme.typography.labelLarge)
                    Slider(
                        value = breakIntervalSlider,
                        onValueChange = { breakIntervalSlider = it },
                        valueRange = 10f..60f,
                        steps = 9
                    )
                    Button(
                        onClick = {
                            onUpdateDailyGoal(
                                overallLimitSlider.toInt(),
                                todayGoal?.targetMaxReels ?: 40,
                                todayGoal?.targetFocusMinutes ?: 25,
                                warningPctSlider.toInt(),
                                breakIntervalSlider.toInt()
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_limits_button")
                    ) {
                        Text("Save Daily Limits")
                    }
                }
            }

            // Focus & Session History
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.History, contentDescription = "History", tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Recent Focus & App Sessions", style = MaterialTheme.typography.titleLarge)
                }
            }

            if (dashboard.focusSessions.isEmpty() && dashboard.todaySessions.isEmpty()) {
                item {
                    EmptyStateView(
                        title = "No tracked sessions yet today",
                        subtitle = "Start a Focus session above or enable Usage Access to record foreground app intervals."
                    )
                }
            } else {
                items(dashboard.focusSessions.take(5)) { session ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(session.label, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = DateUtils.friendlyDateLabel(session.dateKey),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "+${session.completedDurationMinutes}m focus",
                                style = BrainTrackMono.MetricSmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}
