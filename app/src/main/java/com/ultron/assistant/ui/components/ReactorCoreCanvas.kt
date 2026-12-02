package com.ultron.assistant.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ultron.assistant.model.CorePhase
import com.ultron.assistant.ui.theme.HudAmberArc
import com.ultron.assistant.ui.theme.HudCyan
import com.ultron.assistant.ui.theme.HudCyanBright
import com.ultron.assistant.ui.theme.HudCyanDim
import com.ultron.assistant.ui.theme.HudErrorRed
import com.ultron.assistant.ui.theme.HudSlateArc
import kotlin.math.cos
import kotlin.math.sin

/**
 * Interactive concentric segmented HUD reactor core inspired by JARVIS ReactorView.
 * Reacts smoothly to IDLE, LISTENING, THINKING, SPEAKING, ERROR states and live RMS volume.
 */
@Composable
fun ReactorCoreCanvas(
    phase: CorePhase,
    rmsLevel: Float,
    size: Dp = 285.dp,
    onClick: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "reactor_core")

    val slowRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 28000, easing = LinearEasing)
        ),
        label = "slow_rot"
    )

    val counterRotation by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 19000, easing = LinearEasing)
        ),
        label = "counter_rot"
    )

    val breathe by infiniteTransition.animateFloat(
        initialValue = 0.90f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathe"
    )

    val smoothRms by animateFloatAsState(
        targetValue = rmsLevel.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 90),
        label = "rms_smooth"
    )

    val primaryGlow = when (phase) {
        CorePhase.ERROR -> HudErrorRed
        CorePhase.THINKING -> HudAmberArc
        CorePhase.SPEAKING -> HudCyanBright
        CorePhase.LISTENING -> HudCyan
        CorePhase.IDLE -> HudCyan
    }

    val speedBoost = when (phase) {
        CorePhase.IDLE -> 1f
        CorePhase.LISTENING -> 1.5f
        CorePhase.THINKING -> 2.4f
        CorePhase.SPEAKING -> 1.9f
        CorePhase.ERROR -> 0.5f
    }

    val flareScale = when (phase) {
        CorePhase.IDLE -> breathe
        CorePhase.LISTENING -> 0.96f + smoothRms * 0.28f
        CorePhase.THINKING -> 0.95f + (breathe - 0.90f) * 1.4f
        CorePhase.SPEAKING -> 1.02f + (breathe - 0.90f) * 1.7f + smoothRms * 0.16f
        CorePhase.ERROR -> 0.92f
    }

    Box(
        modifier = Modifier
            .size(size)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val maxR = this.size.minDimension / 2f

            // Ambient radial halo behind core
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryGlow.copy(alpha = 0.20f),
                        HudCyanDim.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = maxR
                ),
                radius = maxR,
                center = center
            )

            // Layer 1: Outer fine tick marks (72 radial ticks)
            val tickOuter = maxR * 0.97f
            val tickInner = maxR * 0.925f
            for (i in 0 until 72) {
                val deg = i * 5f + (slowRotation * 0.25f)
                val rad = Math.toRadians(deg.toDouble())
                val start = Offset(
                    center.x + (tickInner * cos(rad)).toFloat(),
                    center.y + (tickInner * sin(rad)).toFloat()
                )
                val end = Offset(
                    center.x + (tickOuter * cos(rad)).toFloat(),
                    center.y + (tickOuter * sin(rad)).toFloat()
                )
                drawLine(
                    color = primaryGlow.copy(alpha = if (i % 3 == 0) 0.45f else 0.20f),
                    start = start,
                    end = end,
                    strokeWidth = if (i % 3 == 0) 2.2f else 1.2f
                )
            }

            // Layer 2: Outer segmented slate arcs + warm amber accents
            val outerArcR = maxR * 0.855f
            val outerStroke = maxR * 0.065f
            val outerTopLeft = Offset(center.x - outerArcR, center.y - outerArcR)
            val outerArcSize = Size(outerArcR * 2, outerArcR * 2)
            for (seg in 0 until 8) {
                val startAngle = seg * 45f + (slowRotation * speedBoost)
                val isAmber = seg == 1 || seg == 5
                drawArc(
                    color = if (isAmber) HudAmberArc.copy(alpha = 0.82f) else HudSlateArc.copy(alpha = 0.72f),
                    startAngle = startAngle,
                    sweepAngle = if (isAmber) 28f else 33f,
                    useCenter = false,
                    topLeft = outerTopLeft,
                    size = outerArcSize,
                    style = Stroke(width = outerStroke, cap = StrokeCap.Butt)
                )
            }

            // Thin hairline accent ring
            drawCircle(
                color = primaryGlow.copy(alpha = 0.35f),
                radius = maxR * 0.765f,
                center = center,
                style = Stroke(width = 1.5f)
            )

            // Layer 3: Outer-middle dark teal segmented blocks (20 blocks)
            val midOuterR = maxR * 0.675f
            val midOuterStroke = maxR * 0.11f
            val midOuterTopLeft = Offset(center.x - midOuterR, center.y - midOuterR)
            val midOuterSize = Size(midOuterR * 2, midOuterR * 2)
            for (seg in 0 until 20) {
                val startAngle = seg * 18f + (counterRotation * speedBoost * 0.7f)
                val active = (phase == CorePhase.THINKING && seg % 2 == 0) || seg % 4 == 0
                drawArc(
                    color = if (active) primaryGlow.copy(alpha = 0.48f) else HudSlateArc.copy(alpha = 0.68f),
                    startAngle = startAngle,
                    sweepAngle = 12.5f,
                    useCenter = false,
                    topLeft = midOuterTopLeft,
                    size = midOuterSize,
                    style = Stroke(width = midOuterStroke, cap = StrokeCap.Butt)
                )
            }

            // Layer 4: Inner bright cyan segmented blocks (20 blocks)
            val innerSegR = maxR * 0.51f
            val innerSegStroke = maxR * 0.10f
            val innerTopLeft = Offset(center.x - innerSegR, center.y - innerSegR)
            val innerSize = Size(innerSegR * 2, innerSegR * 2)
            for (seg in 0 until 20) {
                val startAngle = seg * 18f + (slowRotation * speedBoost * 0.85f)
                val alpha = when (phase) {
                    CorePhase.LISTENING -> 0.55f + smoothRms * 0.40f
                    CorePhase.SPEAKING -> 0.60f + ((seg % 3) * 0.12f)
                    CorePhase.THINKING -> if (seg % 2 == 0) 0.90f else 0.30f
                    else -> if (seg % 3 == 0) 0.75f else 0.42f
                }
                drawArc(
                    color = primaryGlow.copy(alpha = alpha.coerceIn(0.2f, 1f)),
                    startAngle = startAngle,
                    sweepAngle = 13f,
                    useCenter = false,
                    topLeft = innerTopLeft,
                    size = innerSize,
                    style = Stroke(width = innerSegStroke, cap = StrokeCap.Butt)
                )
            }

            // Layer 5: Crisp glowing ring framing the central core
            val coreRingR = maxR * 0.38f
            drawCircle(
                color = primaryGlow.copy(alpha = 0.75f),
                radius = coreRingR,
                center = center,
                style = Stroke(width = 2.4f)
            )

            // Layer 6: Central energy plasma core
            val coreGlowR = maxR * 0.36f * flareScale
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White,
                        HudCyanBright.copy(alpha = 0.92f),
                        primaryGlow.copy(alpha = 0.55f),
                        HudCyanDim.copy(alpha = 0.18f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = coreGlowR
                ),
                radius = coreGlowR,
                center = center
            )

            // Layer 7: 6 crisp radial light flare rays matching reference core
            val rayRadius = maxR * 0.43f * (0.94f + smoothRms * 0.22f)
            for (r in 0 until 3) {
                val angleDeg = r * 60f + (slowRotation * 0.4f) + 22f
                val rad = Math.toRadians(angleDeg.toDouble())
                val dx = (rayRadius * cos(rad)).toFloat()
                val dy = (rayRadius * sin(rad)).toFloat()
                val p1 = Offset(center.x - dx, center.y - dy)
                val p2 = Offset(center.x + dx, center.y + dy)
                drawLine(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.85f),
                            Color.Transparent
                        ),
                        start = p1,
                        end = p2
                    ),
                    start = p1,
                    end = p2,
                    strokeWidth = 2.6f,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}
