package com.ultron.assistant.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ultron.assistant.model.CorePhase
import com.ultron.assistant.model.UiStrings
import com.ultron.assistant.ui.theme.HudCardBg
import com.ultron.assistant.ui.theme.HudCardBorder
import com.ultron.assistant.ui.theme.HudCyan
import com.ultron.assistant.ui.theme.HudOnlineGreen
import com.ultron.assistant.ui.theme.HudTextPrimary
import com.ultron.assistant.ui.theme.HudTextSecondary
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * Live Mode toggle row + Listening status banner with animated cyan dot waveform
 * matching the reference screenshot.
 */
@Composable
fun LiveListeningBar(
    strings: UiStrings,
    phase: CorePhase,
    liveModeEnabled: Boolean,
    handsFreeNoWakeWord: Boolean,
    rmsLevel: Float,
    partialTranscript: String,
    lastResponse: String,
    onToggleLiveMode: () -> Unit,
    onToggleHandsFreeMode: () -> Unit,
    onOpenLiveTab: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(HudCardBg)
                    .border(
                        1.dp,
                        if (liveModeEnabled) HudCyan else HudCardBorder,
                        RoundedCornerShape(14.dp)
                    )
                    .clickable(onClick = onToggleLiveMode)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.GraphicEq,
                    contentDescription = strings.liveModeTitle,
                    tint = if (liveModeEnabled) HudCyan else HudTextSecondary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = strings.liveModeTitle,
                        color = HudTextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = if (handsFreeNoWakeWord) strings.handsFreeLabel else strings.wakeOnlyLabel,
                        color = if (liveModeEnabled) HudOnlineGreen else HudCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(HudCardBg)
                    .border(1.dp, HudCardBorder, RoundedCornerShape(14.dp))
                    .clickable(onClick = onToggleHandsFreeMode)
                    .padding(horizontal = 18.dp, vertical = 11.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (liveModeEnabled) "ON" else "—",
                    color = if (liveModeEnabled) HudOnlineGreen else HudTextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        val bannerTitle = when (phase) {
            CorePhase.LISTENING -> strings.listeningTitle
            CorePhase.THINKING -> strings.thinkingTitle
            CorePhase.SPEAKING -> strings.speakingTitle
            else -> strings.waitingTitle
        }

        val bannerSubtitle = when {
            phase == CorePhase.LISTENING && partialTranscript.isNotBlank() -> partialTranscript
            phase == CorePhase.SPEAKING && lastResponse.isNotBlank() -> lastResponse
            else -> strings.tapMicHint
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(HudCardBg)
                .border(1.dp, HudCardBorder, RoundedCornerShape(16.dp))
                .clickable(onClick = onOpenLiveTab)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1.25f)) {
                Text(
                    text = bannerTitle,
                    color = HudTextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = bannerSubtitle,
                    color = HudTextSecondary,
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            DotWaveformIndicator(
                phase = phase,
                rmsLevel = rmsLevel,
                modifier = Modifier
                    .weight(0.95f)
                    .height(24.dp)
            )
        }
    }
}

@Composable
fun DotWaveformIndicator(
    phase: CorePhase,
    rmsLevel: Float,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "dots_wave")
    val wavePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    Canvas(modifier = modifier) {
        val count = 20
        val stepX = size.width / (count - 1).coerceAtLeast(1)
        val centerY = size.height / 2f
        val activeAmp = when (phase) {
            CorePhase.LISTENING -> 0.25f + rmsLevel * 0.75f
            CorePhase.SPEAKING -> 0.72f
            CorePhase.THINKING -> 0.45f
            else -> 0.10f
        }

        for (i in 0 until count) {
            val x = i * stepX
            val s = abs(sin(wavePhase + i * 0.55f))
            val barH = (2.5f + s * size.height * 0.75f * activeAmp).coerceAtMost(size.height)
            drawLine(
                color = HudCyan.copy(alpha = if (phase == CorePhase.IDLE) 0.55f else 0.92f),
                start = Offset(x, centerY - barH / 2f),
                end = Offset(x, centerY + barH / 2f),
                strokeWidth = 3f
            )
        }
    }
}
