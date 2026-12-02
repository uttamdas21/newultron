package com.ultron.assistant.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ultron.assistant.model.CorePhase
import com.ultron.assistant.model.UiStrings
import com.ultron.assistant.model.UltronUiState
import com.ultron.assistant.ui.components.DotWaveformIndicator
import com.ultron.assistant.ui.components.ReactorCoreCanvas
import com.ultron.assistant.ui.theme.HudCardBg
import com.ultron.assistant.ui.theme.HudCardBorder
import com.ultron.assistant.ui.theme.HudCyan
import com.ultron.assistant.ui.theme.HudOnlineGreen
import com.ultron.assistant.ui.theme.HudTextPrimary
import com.ultron.assistant.ui.theme.HudTextSecondary

/**
 * Hands-free Live Conversational cockpit screen.
 */
@Composable
fun LiveScreen(
    state: UltronUiState,
    strings: UiStrings,
    onToggleLiveMode: () -> Unit,
    onToggleHandsFree: () -> Unit,
    onCoreTap: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(22.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(HudCyan)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = strings.liveModeTitle,
                color = HudTextPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        ReactorCoreCanvas(
            phase = state.phase,
            rmsLevel = state.rmsLevel,
            size = 240.dp,
            onClick = onCoreTap
        )

        DotWaveformIndicator(
            phase = state.phase,
            rmsLevel = state.rmsLevel,
            modifier = Modifier
                .fillMaxWidth(0.7f)
                .height(32.dp)
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(HudCardBg)
                .border(1.dp, HudCardBorder, RoundedCornerShape(16.dp))
                .padding(14.dp)
        ) {
            val liveText = when {
                state.phase == CorePhase.LISTENING && state.partialTranscript.isNotBlank() -> state.partialTranscript
                state.lastResponse.isNotBlank() -> state.lastResponse
                else -> strings.tapMicHint
            }
            Text(
                text = liveText,
                color = HudTextPrimary,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(HudCardBg)
                .border(1.dp, HudCardBorder, RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(strings.liveModeTitle, color = HudTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    Text(
                        text = if (state.liveModeEnabled) "Active continuous loop" else "Tap to start continuous mic",
                        color = if (state.liveModeEnabled) HudOnlineGreen else HudTextSecondary,
                        fontSize = 11.sp
                    )
                }
                Switch(
                    checked = state.liveModeEnabled,
                    onCheckedChange = { onToggleLiveMode() },
                    colors = SwitchDefaults.colors(checkedThumbColor = HudCyan)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(strings.handsFreeLabel, color = HudTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    Text(
                        text = if (state.handsFreeNoWakeWord) strings.handsFreeLabel else strings.wakeOnlyLabel,
                        color = HudTextSecondary,
                        fontSize = 11.sp
                    )
                }
                Switch(
                    checked = state.handsFreeNoWakeWord,
                    onCheckedChange = { onToggleHandsFree() },
                    colors = SwitchDefaults.colors(checkedThumbColor = HudCyan)
                )
            }
        }
    }
}
