package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.model.BrainStage
import kotlin.math.cos
import kotlin.math.sin

/**
 * Original animated Canvas mascot for all 5 BrainTrack Evolution stages.
 */
@Composable
fun BrainMascotCanvas(
    stage: BrainStage,
    modifier: Modifier = Modifier,
    size: Dp = 128.dp
) {
    val transition = rememberInfiniteTransition(label = "brain_mascot")
    val pulse by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (stage == BrainStage.OVERLOADED) 900 else 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    val floatOffset by transition.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "float"
    )
    val orbitAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8000),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit"
    )

    val stageColor by animateColorAsState(
        targetValue = stage.accentColor,
        animationSpec = tween(500),
        label = "stage_color"
    )

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f + floatOffset
            val r = (this.size.minDimension * 0.34f) * pulse

            // Ambient neural aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(stageColor.copy(alpha = 0.34f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = r * 1.75f
                ),
                radius = r * 1.75f,
                center = Offset(cx, cy)
            )

            // Recovery / Healthy orbital ring
            if (stage == BrainStage.HEALTHY || stage == BrainStage.RECOVERY) {
                drawArc(
                    color = stageColor.copy(alpha = 0.55f),
                    startAngle = orbitAngle,
                    sweepAngle = 220f,
                    useCenter = false,
                    topLeft = Offset(cx - r * 1.32f, cy - r * 1.32f),
                    size = Size(r * 2.64f, r * 2.64f),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Left & right cerebral lobes
            val brainGradient = Brush.linearGradient(
                colors = listOf(stageColor.copy(alpha = 0.95f), stageColor.copy(alpha = 0.60f)),
                start = Offset(cx - r, cy - r),
                end = Offset(cx + r, cy + r)
            )

            // Left lobe
            drawOval(
                brush = brainGradient,
                topLeft = Offset(cx - r * 1.02f, cy - r * 0.88f),
                size = Size(r * 1.12f, r * 1.56f)
            )
            // Right lobe
            drawOval(
                brush = brainGradient,
                topLeft = Offset(cx - r * 0.10f, cy - r * 0.88f),
                size = Size(r * 1.12f, r * 1.56f)
            )
            // Top crown bridge
            drawOval(
                brush = brainGradient,
                topLeft = Offset(cx - r * 0.72f, cy - r * 1.02f),
                size = Size(r * 1.44f, r * 0.82f)
            )

            // Subtle neural fold lines
            val foldColor = Color.White.copy(alpha = 0.32f)
            val leftFold = Path().apply {
                moveTo(cx - r * 0.65f, cy - r * 0.35f)
                quadraticTo(cx - r * 0.35f, cy - r * 0.60f, cx - r * 0.15f, cy - r * 0.25f)
            }
            val rightFold = Path().apply {
                moveTo(cx + r * 0.65f, cy - r * 0.35f)
                quadraticTo(cx + r * 0.35f, cy - r * 0.60f, cx + r * 0.15f, cy - r * 0.25f)
            }
            drawPath(leftFold, color = foldColor, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
            drawPath(rightFold, color = foldColor, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))

            // Expressive eyes & mouth per BrainStage
            val eyeY = cy + r * 0.04f
            val eyeOffsetX = r * 0.36f
            val eyeColor = Color(0xFF060913)

            when (stage) {
                BrainStage.HEALTHY -> {
                    drawCircle(eyeColor, radius = r * 0.12f, center = Offset(cx - eyeOffsetX, eyeY))
                    drawCircle(eyeColor, radius = r * 0.12f, center = Offset(cx + eyeOffsetX, eyeY))
                    drawCircle(Color.White, radius = r * 0.045f, center = Offset(cx - eyeOffsetX - r * 0.03f, eyeY - r * 0.04f))
                    drawCircle(Color.White, radius = r * 0.045f, center = Offset(cx + eyeOffsetX - r * 0.03f, eyeY - r * 0.04f))
                    // Bright smile
                    drawArc(
                        color = eyeColor,
                        startAngle = 15f,
                        sweepAngle = 150f,
                        useCenter = false,
                        topLeft = Offset(cx - r * 0.26f, cy + r * 0.16f),
                        size = Size(r * 0.52f, r * 0.32f),
                        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                BrainStage.NORMAL -> {
                    drawCircle(eyeColor, radius = r * 0.105f, center = Offset(cx - eyeOffsetX, eyeY))
                    drawCircle(eyeColor, radius = r * 0.105f, center = Offset(cx + eyeOffsetX, eyeY))
                    drawArc(
                        color = eyeColor,
                        startAngle = 25f,
                        sweepAngle = 130f,
                        useCenter = false,
                        topLeft = Offset(cx - r * 0.22f, cy + r * 0.18f),
                        size = Size(r * 0.44f, r * 0.24f),
                        style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                BrainStage.TIRED -> {
                    // Half-closed sleepy eyes
                    drawLine(
                        color = eyeColor,
                        start = Offset(cx - eyeOffsetX - r * 0.12f, eyeY),
                        end = Offset(cx - eyeOffsetX + r * 0.12f, eyeY),
                        strokeWidth = 2.8.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = eyeColor,
                        start = Offset(cx + eyeOffsetX - r * 0.12f, eyeY),
                        end = Offset(cx + eyeOffsetX + r * 0.12f, eyeY),
                        strokeWidth = 2.8.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    // Flat tired line
                    drawLine(
                        color = eyeColor,
                        start = Offset(cx - r * 0.18f, cy + r * 0.32f),
                        end = Offset(cx + r * 0.18f, cy + r * 0.32f),
                        strokeWidth = 2.2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
                BrainStage.OVERLOADED -> {
                    // X_X overloaded eyes + jagged stress sparks
                    val s = r * 0.09f
                    listOf(-eyeOffsetX, eyeOffsetX).forEach { ox ->
                        drawLine(eyeColor, Offset(cx + ox - s, eyeY - s), Offset(cx + ox + s, eyeY + s), 2.5.dp.toPx(), StrokeCap.Round)
                        drawLine(eyeColor, Offset(cx + ox + s, eyeY - s), Offset(cx + ox - s, eyeY + s), 2.5.dp.toPx(), StrokeCap.Round)
                    }
                    drawArc(
                        color = eyeColor,
                        startAngle = 200f,
                        sweepAngle = 140f,
                        useCenter = false,
                        topLeft = Offset(cx - r * 0.22f, cy + r * 0.28f),
                        size = Size(r * 0.44f, r * 0.26f),
                        style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                    )
                    // Stress sparks orbiting
                    for (i in 0..2) {
                        val rad = Math.toRadians((orbitAngle + i * 120).toDouble())
                        val sx = cx + (r * 1.25f * cos(rad)).toFloat()
                        val sy = cy + (r * 1.25f * sin(rad)).toFloat()
                        drawCircle(Color(0xFFFCA5A5), radius = 3.5.dp.toPx(), center = Offset(sx, sy))
                    }
                }
                BrainStage.RECOVERY -> {
                    // Calm closed-eye peaceful arcs
                    drawArc(
                        color = eyeColor,
                        startAngle = 190f,
                        sweepAngle = 160f,
                        useCenter = false,
                        topLeft = Offset(cx - eyeOffsetX - r * 0.12f, eyeY - r * 0.06f),
                        size = Size(r * 0.24f, r * 0.16f),
                        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = eyeColor,
                        startAngle = 190f,
                        sweepAngle = 160f,
                        useCenter = false,
                        topLeft = Offset(cx + eyeOffsetX - r * 0.12f, eyeY - r * 0.06f),
                        size = Size(r * 0.24f, r * 0.16f),
                        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = eyeColor,
                        startAngle = 20f,
                        sweepAngle = 140f,
                        useCenter = false,
                        topLeft = Offset(cx - r * 0.20f, cy + r * 0.18f),
                        size = Size(r * 0.40f, r * 0.24f),
                        style = Stroke(width = 2.3.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }
        }
    }
}
