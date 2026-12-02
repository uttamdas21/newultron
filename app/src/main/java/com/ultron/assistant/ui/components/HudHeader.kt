package com.ultron.assistant.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ultron.assistant.model.AssistantLanguage
import com.ultron.assistant.model.CorePhase
import com.ultron.assistant.model.UiStrings
import com.ultron.assistant.ui.theme.HudAmberArc
import com.ultron.assistant.ui.theme.HudCardBg
import com.ultron.assistant.ui.theme.HudCardBorder
import com.ultron.assistant.ui.theme.HudCyan
import com.ultron.assistant.ui.theme.HudErrorRed
import com.ultron.assistant.ui.theme.HudOnlineGreen
import com.ultron.assistant.ui.theme.HudTextPrimary

/**
 * Top HUD header: wide "ULTRON" title + online/listening indicator on left,
 * live system clock + quick language switcher on right.
 */
@Composable
fun HudHeader(
    strings: UiStrings,
    phase: CorePhase,
    isOnline: Boolean,
    currentTime: String,
    selectedLanguage: AssistantLanguage,
    onCycleLanguage: () -> Unit
) {
    val dotColor = when (phase) {
        CorePhase.ERROR -> HudErrorRed
        CorePhase.THINKING -> HudAmberArc
        CorePhase.SPEAKING -> HudCyan
        else -> if (isOnline) HudOnlineGreen else HudAmberArc
    }

    val statusText = when (phase) {
        CorePhase.THINKING -> strings.statusThinking
        CorePhase.SPEAKING -> strings.statusSpeaking
        CorePhase.ERROR -> "Error"
        else -> if (isOnline) strings.onlineListeningFor else strings.offlineListeningFor
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "U L T R O N",
                color = HudTextPrimary,
                fontSize = 24.sp,
                fontWeight = FontWeight.Light,
                letterSpacing = 4.sp
            )
            Row(
                modifier = Modifier.padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Spacer(modifier = Modifier.width(7.dp))
                Text(
                    text = statusText,
                    color = dotColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = currentTime,
                color = HudTextPrimary,
                fontSize = 24.sp,
                fontWeight = FontWeight.Light,
                letterSpacing = 1.sp
            )
            Box(
                modifier = Modifier
                    .padding(top = 4.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(HudCardBg)
                    .border(1.dp, HudCardBorder, RoundedCornerShape(10.dp))
                    .clickable(onClick = onCycleLanguage)
                    .padding(horizontal = 10.dp, vertical = 3.dp)
            ) {
                Text(
                    text = selectedLanguage.shortLabel,
                    color = HudCyan,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
