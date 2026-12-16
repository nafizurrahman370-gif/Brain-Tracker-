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
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.SupportedPlatform
import com.example.tracking.DateUtils
import com.example.ui.components.BrainTrackGradientCard
import com.example.ui.components.EmptyStateView
import com.example.ui.components.WeeklyBarChart
import com.example.ui.theme.BrainTrackMono
import com.example.ui.viewmodel.DashboardBundle

enum class StatsPeriod(val label: String, val days: Int) {
    DAILY("Daily", 1),
    WEEKLY("Weekly", 7),
    MONTHLY("Monthly", 30)
}

@Composable
fun StatisticsScreen(
    dashboard: DashboardBundle,
    onExportCsv: () -> Unit,
    onOpenProInfo: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedPeriod by remember { mutableStateOf(StatsPeriod.WEEKLY) }
    val slice = dashboard.recentStats.take(selectedPeriod.days)
    val totalMinutes = slice.sumOf { it.totalTrackedMinutes }
    val totalManualReels = slice.sumOf { it.manualReelCount }
    val totalEstimated = slice.sumOf { it.estimatedScrollingActivity }
    val totalFocus = slice.sumOf { it.focusMinutesCompleted }
    val goalsMet = slice.count { it.goalCompleted }

    val igMin = slice.sumOf { it.instagramMinutes }
    val ytMin = slice.sumOf { it.youtubeMinutes }
    val fbMin = slice.sumOf { it.facebookMinutes }
    val scMin = slice.sumOf { it.snapchatMinutes }
    val maxAppMin = maxOf(igMin, ytMin, fbMin, scMin, 1)

    val todayStats = dashboard.todayStats
    val yesterdayStats = dashboard.recentStats.getOrNull(1)
    val deltaMinutes = (todayStats?.totalTrackedMinutes ?: 0) - (yesterdayStats?.totalTrackedMinutes ?: 0)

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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Statistics & Reports", style = MaterialTheme.typography.headlineLarge)
                        Text(
                            text = "Honest breakdowns of tracked usage & habits",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = onExportCsv,
                        modifier = Modifier.testTag("stats_export_csv_button")
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Export")
                    }
                }
            }

            // Period Selector
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatsPeriod.entries.forEach { period ->
                        FilterChip(
                            selected = selectedPeriod == period,
                            onClick = { selectedPeriod = period },
                            label = { Text(period.label) },
                            modifier = Modifier.testTag("stats_period_${period.name.lowercase()}")
                        )
                    }
                }
            }

            // Summary KPI Grid
            item {
                BrainTrackGradientCard(accentColor = MaterialTheme.colorScheme.primary) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        StatSummaryColumn("Tracked Time", DateUtils.formatDurationMinutes(totalMinutes))
                        StatSummaryColumn("Focus Time", DateUtils.formatDurationMinutes(totalFocus))
                        StatSummaryColumn("Manual Reels", "$totalManualReels")
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        StatSummaryColumn("Est. Activity*", "~$totalEstimated")
                        StatSummaryColumn("Goals Met", "$goalsMet / ${slice.size.coerceAtLeast(1)}")
                        StatSummaryColumn("Best Streak", "${dashboard.profile?.longestStreakDays ?: 0}d")
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "*Estimated scrolling activity is derived from foreground duration, separate from manual reel counts.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Day-to-Day Comparison
            item {
                BrainTrackGradientCard(accentColor = MaterialTheme.colorScheme.secondary) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.CompareArrows,
                            contentDescription = "Day comparison",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Today vs Yesterday", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    val comparisonText = when {
                        yesterdayStats == null -> "Keep tracking today to unlock day-over-day comparison tomorrow."
                        deltaMinutes <= 0 -> "${-deltaMinutes}m less tracked usage than yesterday (${yesterdayStats.totalTrackedMinutes}m)."
                        else -> "+${deltaMinutes}m more tracked usage than yesterday (${yesterdayStats.totalTrackedMinutes}m)."
                    }
                    Text(
                        text = comparisonText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Usage Chart
            item {
                BrainTrackGradientCard(accentColor = MaterialTheme.colorScheme.primary) {
                    Text("${selectedPeriod.label} Usage Trend", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(12.dp))
                    if (slice.isEmpty()) {
                        EmptyStateView(
                            title = "No statistics recorded yet",
                            subtitle = "Start tracking or log reels to populate your daily and weekly charts.",
                            icon = Icons.Rounded.Assessment
                        )
                    } else {
                        WeeklyBarChart(
                            stats = slice,
                            targetMinutes = dashboard.todayGoal?.overallLimitMinutes ?: 90
                        )
                    }
                }
            }

            // App-wise Usage Breakdown
            item {
                BrainTrackGradientCard(accentColor = MaterialTheme.colorScheme.primary) {
                    Text("App-Wise Breakdown", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(12.dp))
                    val rows = listOf(
                        SupportedPlatform.INSTAGRAM to igMin,
                        SupportedPlatform.YOUTUBE to ytMin,
                        SupportedPlatform.FACEBOOK to fbMin,
                        SupportedPlatform.SNAPCHAT to scMin
                    )
                    rows.forEach { (platform, mins) ->
                        Column(modifier = Modifier.padding(vertical = 6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(platform.displayName, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = DateUtils.formatDurationMinutes(mins),
                                    style = BrainTrackMono.MetricSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { (mins.toFloat() / maxAppMin).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = platform.accentColor
                            )
                        }
                    }
                }
            }

            // Streak History & Goal Completion Strip
            item {
                BrainTrackGradientCard(accentColor = MaterialTheme.colorScheme.tertiary) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = "Streak history",
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Recent Goal Completion", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        dashboard.recentStats.sortedBy { it.dateKey }.takeLast(7).forEach { day ->
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = if (day.goalCompleted) {
                                    MaterialTheme.colorScheme.tertiaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHighest
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = DateUtils.shortDayLabel(day.dateKey),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                    Text(
                                        text = if (day.goalCompleted) "OK" else "--",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Pro Analytics Card (Non-blocking, transparent preview)
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.secondary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WorkspacePremium,
                                contentDescription = "BrainTrack Pro",
                                tint = MaterialTheme.colorScheme.onSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Extended 90-Day Analytics", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "Modular Pro tier ready for Play Billing & StoreKit. Core reports remain free.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(onClick = onOpenProInfo) {
                            Text("Plans")
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun StatSummaryColumn(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = BrainTrackMono.MetricMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
