package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.AchievementEntity
import com.example.domain.model.BrainStage
import com.example.ui.components.BrainMascotCanvas

@Composable
fun BrainEvolutionDialog(
    currentStage: BrainStage,
    achievements: List<AchievementEntity>,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Brain Evolution System") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "These 5 stages are motivational game states based on your daily usage limits and focus recovery—not medical diagnoses.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                BrainStage.entries.forEach { stage ->
                    val isCurrent = stage == currentStage
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = if (isCurrent) {
                            stage.accentColor.copy(alpha = 0.18f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BrainMascotCanvas(stage = stage, size = 56.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "LVL ${stage.level}: ${stage.title}" + if (isCurrent) " (Current)" else "",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = stage.accentColor
                                )
                                Text(stage.subtitle, style = MaterialTheme.typography.bodySmall)
                                Text(
                                    text = "Reward: ${stage.rewardBadge}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text("Unlocked Rewards", style = MaterialTheme.typography.titleSmall)
                achievements.forEach { badge ->
                    Text(
                        text = "${if (badge.unlocked) "[Unlocked]" else "[Locked]"} ${badge.title} — ${badge.description}",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (badge.unlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
