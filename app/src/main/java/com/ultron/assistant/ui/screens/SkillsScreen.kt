package com.ultron.assistant.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ultron.assistant.model.SkillInfo
import com.ultron.assistant.model.UiStrings
import com.ultron.assistant.model.UltronUiState
import com.ultron.assistant.ui.theme.HudAmberArc
import com.ultron.assistant.ui.theme.HudBlueAccent
import com.ultron.assistant.ui.theme.HudCardBg
import com.ultron.assistant.ui.theme.HudCardBorder
import com.ultron.assistant.ui.theme.HudCyan
import com.ultron.assistant.ui.theme.HudOnlineGreen
import com.ultron.assistant.ui.theme.HudTextPrimary
import com.ultron.assistant.ui.theme.HudTextSecondary

/**
 * Capabilities & Skills browser adapted from JARVIS SkillsScreen & skills/*.json.
 */
@Composable
fun SkillsScreen(
    state: UltronUiState,
    strings: UiStrings,
    onTryExample: (String) -> Unit
) {
    var selectedCategory by remember { mutableStateOf("all") }
    val categories = remember(state.skills) {
        listOf("all") + state.skills.map { it.category }.distinct()
    }
    val visibleSkills = remember(state.skills, selectedCategory) {
        if (selectedCategory == "all") state.skills else state.skills.filter { it.category == selectedCategory }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(22.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(HudCyan)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = strings.skillsTitle,
                color = HudTextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            categories.forEach { cat ->
                val active = cat == selectedCategory
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (active) HudBlueAccent else HudCardBg)
                        .border(1.dp, if (active) HudCyan else HudCardBorder, RoundedCornerShape(16.dp))
                        .clickable { selectedCategory = cat }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = cat.replaceFirstChar { it.uppercase() },
                        color = HudTextPrimary,
                        fontSize = 12.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(visibleSkills, key = { it.id }) { skill ->
                SkillCard(
                    skill = skill,
                    state = state,
                    onTryExample = onTryExample
                )
            }
        }
    }
}

@Composable
private fun SkillCard(
    skill: SkillInfo,
    state: UltronUiState,
    onTryExample: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(HudCardBg)
            .border(1.dp, HudCardBorder, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = skill.localizedName(state.selectedLanguage),
                color = HudCyan,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = if (skill.onlineRequired) "ONLINE" else "LOCAL",
                color = if (skill.onlineRequired) HudAmberArc else HudOnlineGreen,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Text(
            text = skill.localizedDescription(state.selectedLanguage),
            color = HudTextSecondary,
            fontSize = 12.sp
        )
        if (skill.examples.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                skill.examples.forEach { example ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(HudBlueAccent.copy(alpha = 0.25f))
                            .border(1.dp, HudCardBorder, RoundedCornerShape(12.dp))
                            .clickable { onTryExample(example) }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(text = "\"$example\"", color = HudTextPrimary, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}
*/
