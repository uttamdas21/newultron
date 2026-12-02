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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ultron.assistant.model.CorePhase
import com.ultron.assistant.model.NavTab
import com.ultron.assistant.model.UiStrings
import com.ultron.assistant.ui.theme.HudBlueAccent
import com.ultron.assistant.ui.theme.HudCardBorder
import com.ultron.assistant.ui.theme.HudCyan
import com.ultron.assistant.ui.theme.HudErrorRed
import com.ultron.assistant.ui.theme.HudNavBg
import com.ultron.assistant.ui.theme.HudTextMuted
import com.ultron.assistant.ui.theme.HudTextPrimary

/**
 * 6-tab HUD bottom navigation bar with central floating glowing Microphone button
 * matching the reference screenshot.
 */
@Composable
fun UltronBottomBar(
    activeTab: NavTab,
    phase: CorePhase,
    strings: UiStrings,
    onSelectTab: (NavTab) -> Unit,
    onMicClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding(),
        contentAlignment = Alignment.BottomCenter
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
                .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                .background(HudNavBg)
                .border(
                    width = 1.dp,
                    color = HudCardBorder,
                    shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
                )
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            NavItem(
                icon = Icons.Default.Home,
                label = strings.navHome,
                selected = activeTab == NavTab.HOME,
                modifier = Modifier.weight(1f),
                onClick = { onSelectTab(NavTab.HOME) }
            )
            NavItem(
                icon = Icons.Default.ChatBubbleOutline,
                label = strings.navChat,
                selected = activeTab == NavTab.CHAT,
                modifier = Modifier.weight(1f),
                onClick = { onSelectTab(NavTab.CHAT) }
            )
            NavItem(
                icon = Icons.Default.Psychology,
                label = strings.navMemory,
                selected = activeTab == NavTab.MEMORY,
                modifier = Modifier.weight(1f),
                onClick = { onSelectTab(NavTab.MEMORY) }
            )

            Spacer(modifier = Modifier.width(72.dp))

            NavItem(
                icon = Icons.Default.GraphicEq,
                label = strings.navLive,
                selected = activeTab == NavTab.LIVE,
                modifier = Modifier.weight(1f),
                onClick = { onSelectTab(NavTab.LIVE) }
            )
            NavItem(
                icon = Icons.Default.GridView,
                label = strings.navSkills,
                selected = activeTab == NavTab.SKILLS,
                modifier = Modifier.weight(1f),
                onClick = { onSelectTab(NavTab.SKILLS) }
            )
            NavItem(
                icon = Icons.Default.MoreHoriz,
                label = strings.navMore,
                selected = activeTab == NavTab.MORE,
                modifier = Modifier.weight(1f),
                onClick = { onSelectTab(NavTab.MORE) }
            )
        }

        val isListeningOrSpeaking = phase == CorePhase.LISTENING || phase == CorePhase.SPEAKING
        val micBorderColor = when (phase) {
            CorePhase.LISTENING -> HudCyan
            CorePhase.SPEAKING -> HudBlueAccent
            CorePhase.ERROR -> HudErrorRed
            else -> HudCyan.copy(alpha = 0.85f)
        }

        Box(
            modifier = Modifier
                .offset(y = (-20).dp)
                .size(66.dp)
                .shadow(elevation = 16.dp, shape = CircleShape, ambientColor = HudCyan, spotColor = HudCyan)
                .clip(CircleShape)
                .background(
                    brush = Brush.radialGradient(
                        colors = if (isListeningOrSpeaking) {
                            listOf(HudCyan.copy(alpha = 0.65f), Color(0xFF0A2A46))
                        } else {
                            listOf(Color(0xFF134870), Color(0xFF061626))
                        }
                    )
                )
                .border(2.dp, micBorderColor, CircleShape)
                .clickable(onClick = onMicClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Mic,
                contentDescription = "Microphone",
                tint = HudTextPrimary,
                modifier = Modifier.size(30.dp)
            )
        }
    }
}

@Composable
private fun NavItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val tint = if (selected) HudCyan else HudTextMuted
    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            color = tint,
            fontSize = 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
