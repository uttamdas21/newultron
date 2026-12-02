package com.ultron.assistant.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ultron.assistant.model.ActiveSheet
import com.ultron.assistant.model.UiStrings
import com.ultron.assistant.ui.theme.HudCardBg
import com.ultron.assistant.ui.theme.HudCardBorder
import com.ultron.assistant.ui.theme.HudCyan
import com.ultron.assistant.ui.theme.HudTextPrimary

/**
 * 4-card Quick Action Grid matching the reference screenshot:
 * Quick Actions, Routines, System Status, Situation / Web Analysis.
 */
@Composable
fun QuickActionGrid(
    strings: UiStrings,
    onSelectSheet: (ActiveSheet) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        HudQuickCard(
            icon = Icons.Default.Bolt,
            label = strings.quickActions,
            modifier = Modifier.weight(1f),
            onClick = { onSelectSheet(ActiveSheet.QUICK_ACTIONS) }
        )
        HudQuickCard(
            icon = Icons.Default.History,
            label = strings.routines,
            modifier = Modifier.weight(1f),
            onClick = { onSelectSheet(ActiveSheet.ROUTINES) }
        )
        HudQuickCard(
            icon = Icons.Default.ShowChart,
            label = strings.systemStatus,
            modifier = Modifier.weight(1f),
            onClick = { onSelectSheet(ActiveSheet.SYSTEM_STATUS) }
        )
        HudQuickCard(
            icon = Icons.Default.Public,
            label = strings.situationAnalysis,
            modifier = Modifier.weight(1f),
            onClick = { onSelectSheet(ActiveSheet.SITUATION_ANALYSIS) }
        )
    }
}

@Composable
private fun HudQuickCard(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .height(92.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(HudCardBg)
            .border(1.dp, HudCardBorder, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = HudCyan,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            color = HudTextPrimary,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
