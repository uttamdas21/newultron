package com.ultron.assistant.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ultron.assistant.model.ActiveSheet
import com.ultron.assistant.model.NavTab
import com.ultron.assistant.model.UiStrings
import com.ultron.assistant.model.UltronUiState
import com.ultron.assistant.ui.components.HudHeader
import com.ultron.assistant.ui.components.LiveListeningBar
import com.ultron.assistant.ui.components.QuickActionGrid
import com.ultron.assistant.ui.components.ReactorCoreCanvas
import com.ultron.assistant.ui.components.TelemetryCardsRow

/**
 * Primary HUD home screen faithfully modeled on the reference JARVIS HUD layout.
 */
@Composable
fun HomeHudScreen(
    state: UltronUiState,
    strings: UiStrings,
    greetingText: String,
    networkDisplay: String,
    onCycleLanguage: () -> Unit,
    onCoreClick: () -> Unit,
    onToggleLiveMode: () -> Unit,
    onToggleHandsFree: () -> Unit,
    onSelectSheet: (ActiveSheet) -> Unit,
    onOpenTab: (NavTab) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HudHeader(
                strings = strings,
                phase = state.phase,
                isOnline = state.telemetry.isOnline,
                currentTime = state.currentTimeText,
                selectedLanguage = state.selectedLanguage,
                onCycleLanguage = onCycleLanguage
            )

            TelemetryCardsRow(
                greetingText = greetingText,
                strings = strings,
                telemetry = state.telemetry,
                networkDisplay = networkDisplay,
                onTelemetryClick = { onSelectSheet(ActiveSheet.SYSTEM_STATUS) }
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center
        ) {
            ReactorCoreCanvas(
                phase = state.phase,
                rmsLevel = state.rmsLevel,
                size = 276.dp,
                onClick = onCoreClick
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            LiveListeningBar(
                strings = strings,
                phase = state.phase,
                liveModeEnabled = state.liveModeEnabled,
                handsFreeNoWakeWord = state.handsFreeNoWakeWord,
                rmsLevel = state.rmsLevel,
                partialTranscript = state.partialTranscript,
                lastResponse = state.lastResponse,
                onToggleLiveMode = onToggleLiveMode,
                onToggleHandsFreeMode = onToggleHandsFree,
                onOpenLiveTab = { onOpenTab(NavTab.LIVE) }
            )

            QuickActionGrid(
                strings = strings,
                onSelectSheet = onSelectSheet
            )

            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}
