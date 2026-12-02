package com.ultron.assistant.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import com.ultron.assistant.model.ActiveSheet
import com.ultron.assistant.model.AssistantLanguage
import com.ultron.assistant.model.UiStrings
import com.ultron.assistant.model.UltronRoutine
import com.ultron.assistant.model.UltronUiState
import com.ultron.assistant.ui.theme.HudBgMid
import com.ultron.assistant.ui.theme.HudBlueAccent
import com.ultron.assistant.ui.theme.HudCardBg
import com.ultron.assistant.ui.theme.HudCardBorder
import com.ultron.assistant.ui.theme.HudCyan
import com.ultron.assistant.ui.theme.HudErrorRed
import com.ultron.assistant.ui.theme.HudOnlineGreen
import com.ultron.assistant.ui.theme.HudTextMuted
import com.ultron.assistant.ui.theme.HudTextPrimary
import com.ultron.assistant.ui.theme.HudTextSecondary
import java.util.Locale

/**
 * Modal bottom sheets for the 4 HUD Quick Action cards:
 * Quick Actions, Routines, System Status, and Situation / Web Analysis.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UltronModalSheets(
    state: UltronUiState,
    strings: UiStrings,
    networkDisplay: String,
    onDismiss: () -> Unit,
    onExecuteQuickCommand: (String) -> Unit,
    onRunRoutine: (UltronRoutine) -> Unit,
    onAddRoutine: (String, String, String) -> Unit,
    onDeleteRoutine: (String) -> Unit,
    onRefreshSituation: () -> Unit
) {
    if (state.activeSheet == ActiveSheet.NONE) return

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = HudBgMid
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (state.activeSheet) {
                ActiveSheet.QUICK_ACTIONS -> QuickActionsContent(
                    language = state.uiLanguage,
                    onRun = { cmd ->
                        onDismiss()
                        onExecuteQuickCommand(cmd)
                    }
                )

                ActiveSheet.ROUTINES -> RoutinesContent(
                    routines = state.routines,
                    onRun = onRunRoutine,
                    onAdd = onAddRoutine,
                    onDelete = onDeleteRoutine
                )

                ActiveSheet.SYSTEM_STATUS -> SystemStatusContent(
                    state = state,
                    networkDisplay = networkDisplay
                )

                ActiveSheet.SITUATION_ANALYSIS -> SituationAnalysisContent(
                    state = state,
                    strings = strings,
                    onRefresh = onRefreshSituation,
                    onSpeakBriefing = {
                        onDismiss()
                        onExecuteQuickCommand("daily briefing")
                    }
                )

                ActiveSheet.NONE -> Unit
            }
            Spacer(modifier = Modifier.height(22.dp))
        }
    }
}

@Composable
private fun QuickActionsContent(
    language: AssistantLanguage,
    onRun: (String) -> Unit
) {
    val actions = when (language) {
        AssistantLanguage.BENGALI -> listOf(
            "টর্চ জ্বালাও" to "turn on flashlight",
            "টর্চ বন্ধ করো" to "turn off flashlight",
            "ক্যামেরা ফটো" to "take photo",
            "ভিডিও রেকর্ড" to "record video",
            "নতুন SMS পড়ো" to "read sms",
            "ইউটিউব খোলো" to "open youtube",
            "হোয়াটসঅ্যাপ খোলো" to "open whatsapp",
            "ফেসবুক খোলো" to "open facebook",
            "ভলিউম বাড়াও" to "volume up",
            "ভলিউম কমাও" to "volume down"
        )
        AssistantLanguage.HINDI -> listOf(
            "टॉर्च चालू" to "turn on flashlight",
            "टॉर्च बंद" to "turn off flashlight",
            "फोटो लें" to "take photo",
            "वीडियो रिकॉर्ड" to "record video",
            "नए SMS पढ़ें" to "read sms",
            "यूट्यूब खोलें" to "open youtube",
            "व्हाट्सएप खोलें" to "open whatsapp",
            "फेसबुक खोलें" to "open facebook",
            "वॉल्यूम बढ़ाएं" to "volume up",
            "वॉल्यूम कम करें" to "volume down"
        )
        else -> listOf(
            "Torch ON" to "turn on flashlight",
            "Torch OFF" to "turn off flashlight",
            "Take Photo" to "take photo",
            "Record Video" to "record video",
            "Read SMS & Alerts" to "read sms",
            "Open YouTube" to "open youtube",
            "Open WhatsApp" to "open whatsapp",
            "Open Facebook" to "open facebook",
            "Volume Up" to "volume up",
            "Volume Down" to "volume down"
        )
    }

    Text(text = "Quick Actions", color = HudCyan, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
    actions.chunked(2).forEach { pair ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            pair.forEach { (label, cmd) ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(HudCardBg)
                        .border(1.dp, HudCardBorder, RoundedCornerShape(14.dp))
                        .clickable { onRun(cmd) }
                        .padding(horizontal = 12.dp, vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = label, color = HudTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
            }
            if (pair.size == 1) {
                Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun RoutinesContent(
    routines: List<UltronRoutine>,
    onRun: (UltronRoutine) -> Unit,
    onAdd: (String, String, String) -> Unit,
    onDelete: (String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var trigger by remember { mutableStateOf("") }
    var steps by remember { mutableStateOf("") }

    Text(text = "Routines / রুটিন", color = HudCyan, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
    routines.forEach { routine ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(HudCardBg)
                .border(1.dp, HudCardBorder, RoundedCornerShape(14.dp))
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = routine.name, color = HudTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    text = "Trigger: \"${routine.triggerPhrase}\" • ${routine.steps.joinToString(" → ")}",
                    color = HudTextSecondary,
                    fontSize = 11.sp
                )
            }
            IconButton(onClick = { onRun(routine) }) {
                Icon(Icons.Default.PlayArrow, contentDescription = "Run", tint = HudOnlineGreen)
            }
            IconButton(onClick = { onDelete(routine.id) }) {
                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = HudErrorRed)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(HudCardBg)
            .border(1.dp, HudCardBorder, RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(text = "New Routine", color = HudCyan, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Routine Name", color = HudTextMuted, fontSize = 11.sp) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = HudCyan,
                unfocusedBorderColor = HudCardBorder,
                focusedTextColor = HudTextPrimary,
                unfocusedTextColor = HudTextPrimary
            ),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = trigger,
            onValueChange = { trigger = it },
            label = { Text("Voice Trigger Phrase", color = HudTextMuted, fontSize = 11.sp) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = HudCyan,
                unfocusedBorderColor = HudCardBorder,
                focusedTextColor = HudTextPrimary,
                unfocusedTextColor = HudTextPrimary
            ),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = steps,
            onValueChange = { steps = it },
            label = { Text("Steps (one per line, e.g. daily briefing)", color = HudTextMuted, fontSize = 11.sp) },
            minLines = 2,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = HudCyan,
                unfocusedBorderColor = HudCardBorder,
                focusedTextColor = HudTextPrimary,
                unfocusedTextColor = HudTextPrimary
            ),
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            onClick = {
                onAdd(name, trigger, steps)
                name = ""
                trigger = ""
                steps = ""
            },
            colors = ButtonDefaults.buttonColors(containerColor = HudBlueAccent),
            modifier = Modifier.align(Alignment.End)
        ) {
            Icon(Icons.Default.Add, contentDescription = null, tint = HudTextPrimary)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Add Routine", color = HudTextPrimary)
        }
    }
}

@Composable
private fun SystemStatusContent(state: UltronUiState, networkDisplay: String) {
    val t = state.telemetry
    val freeGb = String.format(Locale.US, "%.1f", t.storageFreeGb)
    val totalGb = String.format(Locale.US, "%.1f", t.storageTotalGb)
    val tempStr = String.format(Locale.US, "%.1f", t.batteryTempC)

    Text(text = "System Diagnostics", color = HudCyan, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(HudCardBg)
            .border(1.dp, HudCardBorder, RoundedCornerShape(14.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        StatusRow("Battery", "${t.batteryPercent}% (${if (t.isCharging) "Charging" else "Discharging"}, ${tempStr}°C)")
        StatusRow("RAM Usage", "${t.ramUsedPercent}% (${t.ramUsedMb} / ${t.ramTotalMb} MB)")
        StatusRow("Storage Free", "$freeGb GB / $totalGb GB")
        StatusRow("Network", networkDisplay)
        StatusRow("Uptime", "${t.uptimeMinutes} min")
        StatusRow("Notification Reader", if (state.permissions.notificationListener) "Connected" else "Disabled")
        StatusRow("Active AI Engine", state.activeProvider.displayName)
    }
}

@Composable
private fun StatusRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(text = label, color = HudTextSecondary, fontSize = 13.sp)
        Text(text = value, color = HudCyan, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun SituationAnalysisContent(
    state: UltronUiState,
    strings: UiStrings,
    onRefresh: () -> Unit,
    onSpeakBriefing: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = "Situation & Web Analysis", color = HudCyan, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        IconButton(onClick = onRefresh) {
            Icon(Icons.Default.Refresh, contentDescription = strings.refreshAnalysis, tint = HudCyan)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(HudCardBg)
            .border(1.dp, HudCardBorder, RoundedCornerShape(14.dp))
            .padding(14.dp)
    ) {
        if (state.isSituationLoading) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CircularProgressIndicator(color = HudCyan, strokeWidth = 2.dp)
                Text("Analyzing weather, headlines, and telemetry...", color = HudTextSecondary, fontSize = 13.sp)
            }
        } else {
            Text(
                text = state.situationReport.ifBlank { "Tap refresh to run live situation analysis." },
                color = HudTextPrimary,
                fontSize = 13.sp,
                lineHeight = 20.sp
            )
        }
    }

    Button(
        onClick = onSpeakBriefing,
        colors = ButtonDefaults.buttonColors(containerColor = HudBlueAccent),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text("Speak Daily Briefing", color = HudTextPrimary)
    }
}
