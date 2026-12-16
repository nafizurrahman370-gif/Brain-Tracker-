package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.BrainStage
import com.example.domain.model.SupportedPlatform
import com.example.domain.model.TrackingPermissionState
import com.example.tracking.DateUtils
import com.example.ui.components.BrainMascotCanvas
import com.example.ui.components.BrainTrackGradientCard
import com.example.ui.components.UsageProgressRing
import com.example.ui.components.WeeklyBarChart
import com.example.ui.theme.BrainTrackMono
import com.example.ui.viewmodel.DashboardBundle
import com.example.ui.viewmodel.FocusTimerState

@Composable
fun HomeScreen(
    dashboard: DashboardBundle,
    trackingActive: Boolean,
    permissionState: TrackingPermissionState,
    focusTimer: FocusTimerState,
    onToggleTracking: (Boolean) -> Unit,
    onRefreshUsage: () -> Unit,
    onGrantUsageAccess: () -> Unit,
    onQuickFocusClick: () -> Unit,
    onQuickAddReel: (platformId: String, delta: Int) -> Unit,
    onOpenBrainDetails: () -> Unit,
    modifier: Modifier = Modifier
) {
    val todayStats = dashboard.todayStats
    val todayGoal = dashboard.todayGoal
    val profile = dashboard.profile
    val brainProgress = dashboard.brainProgress

    val stage = BrainStage.fromLevel(brainProgress?.stageLevel ?: todayStats?.brainStageLevel ?: 1)
    val usedMinutes = todayStats?.totalTrackedMinutes ?: 0
    val targetMinutes = todayGoal?.overallLimitMinutes ?: profile?.dailyTargetMinutes ?: 90
    val manualReels = todayStats?.manualReelCount ?: 0
    val estimatedActivity = todayStats?.estimatedScrollingActivity ?: 0
    val streak = profile?.currentStreakDays ?: 0
    val focusMinToday = todayStats?.focusMinutesCompleted ?: 0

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
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "BrainTrack",
                            style = MaterialTheme.typography.headlineLarge
                        )
                        Text(
                            text = "Today • ${DateUtils.friendlyDateLabel(DateUtils.todayKey())}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalFireDepartment,
                                    contentDescription = "Streak",
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "$streak d",
                                    style = BrainTrackMono.MetricSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                        IconButton(
                            onClick = onRefreshUsage,
                            modifier = Modifier.testTag("home_refresh_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Sync device usage"
                            )
                        }
                    }
                }
            }

            // Permission Warning Banner if denied
            if (permissionState != TrackingPermissionState.GRANTED) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.75f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = "Usage access required",
                                tint = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Usage Access Not Granted",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Text(
                                    text = "Grant Usage Access for automatic app duration tracking, or use manual logging.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            FilledTonalButton(
                                onClick = onGrantUsageAccess,
                                modifier = Modifier.testTag("home_grant_usage_button")
                            ) {
                                Text("Enable")
                            }
                        }
                    }
                }
            }

            // Brain Evolution Hero Card
            item {
                BrainTrackGradientCard(accentColor = stage.accentColor) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BrainMascotCanvas(stage = stage, size = 104.dp)
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            AssistChip(
                                onClick = onOpenBrainDetails,
                                label = { Text("LEVEL ${stage.level} • ${stage.title}") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Psychology,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                modifier = Modifier.testTag("brain_stage_chip")
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = brainProgress?.motivationalMessage ?: stage.motivationalMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Game state • Not a medical diagnosis",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Recovery Goal: ${stage.recoveryGoal}",
                            style = MaterialTheme.typography.labelMedium,
                            color = stage.accentColor,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Score ${brainProgress?.wellbeingScore ?: 100}/100",
                            style = BrainTrackMono.MetricSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { ((brainProgress?.recoveryProgressPercent ?: 0) / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = stage.accentColor
                    )
                }
            }

            // Progress Ring + Controls Card
            item {
                BrainTrackGradientCard(accentColor = MaterialTheme.colorScheme.primary) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        UsageProgressRing(
                            usedMinutes = usedMinutes,
                            targetMinutes = targetMinutes,
                            accentColor = stage.accentColor,
                            ringSize = 144.dp
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MetricBlock(
                                label = "Recorded Reels (Manual)",
                                value = manualReels.toString()
                            )
                            MetricBlock(
                                label = "Est. Scrolling Activity*",
                                value = "~$estimatedActivity"
                            )
                            MetricBlock(
                                label = "Focus Completed",
                                value = "${focusMinToday}m"
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "*Estimated scrolling activity is inferred from tracked foreground minutes (~0.75m/item), not exact reel count.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { onToggleTracking(!trackingActive) },
                            colors = if (trackingActive) {
                                ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.errorContainer,
                                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                                )
                            } else {
                                ButtonDefaults.buttonColors()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_toggle_tracking_button")
                        ) {
                            Icon(
                                imageVector = if (trackingActive) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (trackingActive) "Stop Tracking" else "Start Tracking")
                        }
                        OutlinedButton(
                            onClick = onQuickFocusClick,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_quick_focus_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SelfImprovement,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                if (focusTimer.isRunning) {
                                    val mins = focusTimer.remainingSeconds / 60
                                    val secs = focusTimer.remainingSeconds % 60
                                    "%02d:%02d".format(mins, secs)
                                } else {
                                    "Quick Focus"
                                }
                            )
                        }
                    }
                }
            }

            // Quick Manual Reel Counter
            item {
                BrainTrackGradientCard(accentColor = MaterialTheme.colorScheme.secondary) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = "Manual reel logger",
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Quick Reel Logger", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            text = "$manualReels logged",
                            style = BrainTrackMono.MetricSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SupportedPlatform.entries.forEach { platform ->
                            FilledTonalButton(
                                onClick = { onQuickAddReel(platform.id, 1) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_add_reel_${platform.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Add 1 ${platform.displayName} reel",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Text(
                                    text = platform.displayName.take(2).uppercase(),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }
            }

            // Weekly Summary Card
            item {
                BrainTrackGradientCard(accentColor = MaterialTheme.colorScheme.primary) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = "Weekly Summary",
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Weekly Summary", style = MaterialTheme.typography.titleMedium)
                        }
                        val weeklyMinutes = dashboard.recentStats.take(7).sumOf { it.totalTrackedMinutes }
                        Text(
                            text = "${DateUtils.formatDurationMinutes(weeklyMinutes)} total",
                            style = BrainTrackMono.MetricSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    WeeklyBarChart(
                        stats = dashboard.recentStats,
                        targetMinutes = targetMinutes
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun MetricBlock(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = BrainTrackMono.MetricMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
