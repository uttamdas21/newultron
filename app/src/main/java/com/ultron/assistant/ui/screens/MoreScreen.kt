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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ultron.assistant.memory.ApiSettingsSnapshot
import com.ultron.assistant.model.AssistantLanguage
import com.ultron.assistant.model.LLMProvider
import com.ultron.assistant.model.TtsMode
import com.ultron.assistant.model.UiStrings
import com.ultron.assistant.model.UltronUiState
import com.ultron.assistant.ui.theme.HudAmberArc
import com.ultron.assistant.ui.theme.HudBlueAccent
import com.ultron.assistant.ui.theme.HudCardBg
import com.ultron.assistant.ui.theme.HudCardBorder
import com.ultron.assistant.ui.theme.HudCyan
import com.ultron.assistant.ui.theme.HudOnlineGreen
import com.ultron.assistant.ui.theme.HudTextMuted
import com.ultron.assistant.ui.theme.HudTextPrimary
import com.ultron.assistant.ui.theme.HudTextSecondary

/**
 * Settings, AI Provider/API Configuration, Safety Controls, and Android Permissions Hub
 * inspired by JARVIS MoreScreen & Onboarding PermissionsHelper.
 */
@Composable
fun MoreScreen(
    state: UltronUiState,
    apiSettings: ApiSettingsSnapshot,
    strings: UiStrings,
    onSelectLanguage: (AssistantLanguage) -> Unit,
    onSelectProvider: (LLMProvider) -> Unit,
    onSelectTtsMode: (TtsMode) -> Unit,
    onSaveApiSettings: (ApiSettingsSnapshot) -> Unit,
    onToggleConfirmCallSms: (Boolean) -> Unit,
    onToggleMacroDroidHook: (Boolean) -> Unit,
    onRequestRuntimePermissions: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onOpenOverlaySettings: () -> Unit,
    onOpenAppSettings: () -> Unit
) {
    var groqKey by remember(apiSettings.groqApiKey) { mutableStateOf(apiSettings.groqApiKey) }
    var groqModel by remember(apiSettings.groqModel) { mutableStateOf(apiSettings.groqModel) }
    var geminiKey by remember(apiSettings.geminiApiKey) { mutableStateOf(apiSettings.geminiApiKey) }
    var geminiModel by remember(apiSettings.geminiModel) { mutableStateOf(apiSettings.geminiModel) }
    var openAiKey by remember(apiSettings.openAiApiKey) { mutableStateOf(apiSettings.openAiApiKey) }
    var baseUrl by remember(apiSettings.aiBaseUrl) { mutableStateOf(apiSettings.aiBaseUrl) }
    var openAiModel by remember(apiSettings.openAiModel) { mutableStateOf(apiSettings.openAiModel) }
    var elevenKey by remember(apiSettings.elevenLabsApiKey) { mutableStateOf(apiSettings.elevenLabsApiKey) }
    var savedBanner by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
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
                text = strings.moreTitle,
                color = HudTextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        // Language Section
        SectionCard(title = "Language / ভাষা / भाषा") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AssistantLanguage.entries.forEach { lang ->
                    val active = lang == state.selectedLanguage
                    ChoiceChip(
                        label = lang.displayName,
                        selected = active,
                        onClick = { onSelectLanguage(lang) }
                    )
                }
            }
        }

        // AI & API Settings Section
        SectionCard(title = strings.settingsAiTitle) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LLMProvider.entries.forEach { provider ->
                    ChoiceChip(
                        label = provider.displayName,
                        selected = provider == state.activeProvider,
                        onClick = { onSelectProvider(provider) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            SecretField(label = "Groq API Key (gsk_...)", value = groqKey, onChange = { groqKey = it })
            PlainField(label = "Groq Model", value = groqModel, onChange = { groqModel = it })

            SecretField(label = "Gemini API Key (AIza...)", value = geminiKey, onChange = { geminiKey = it })
            PlainField(label = "Gemini Model", value = geminiModel, onChange = { geminiModel = it })

            SecretField(label = "Custom / OpenAI API Key", value = openAiKey, onChange = { openAiKey = it })
            PlainField(label = "Custom Endpoint Base URL", value = baseUrl, onChange = { baseUrl = it })
            PlainField(label = "Custom Model Name", value = openAiModel, onChange = { openAiModel = it })

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TtsMode.entries.forEach { mode ->
                    ChoiceChip(
                        label = mode.displayName,
                        selected = mode == state.activeTtsMode,
                        onClick = { onSelectTtsMode(mode) }
                    )
                }
            }
            SecretField(label = "ElevenLabs API Key (Optional)", value = elevenKey, onChange = { elevenKey = it })

            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (savedBanner) {
                    Text("Encrypted & Saved", color = HudOnlineGreen, fontSize = 12.sp)
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }
                Button(
                    onClick = {
                        onSaveApiSettings(
                            ApiSettingsSnapshot(
                                groqApiKey = groqKey,
                                geminiApiKey = geminiKey,
                                openAiApiKey = openAiKey,
                                elevenLabsApiKey = elevenKey,
                                aiBaseUrl = baseUrl,
                                groqModel = groqModel,
                                geminiModel = geminiModel,
                                openAiModel = openAiModel
                            )
                        )
                        savedBanner = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = HudBlueAccent)
                ) {
                    Text(strings.saveLabel, color = HudTextPrimary)
                }
            }
        }

        // Safety & Automation Section
        SectionCard(title = "Safety & Automation Hooks") {
            ToggleRow(
                title = "Confirm before Phone Call / SMS",
                subtitle = "Asks confirmation before placing direct calls or sending SMS",
                checked = state.confirmBeforeCallSms,
                onToggle = onToggleConfirmCallSms
            )
            ToggleRow(
                title = "MacroDroid / External Intent Receiver",
                subtitle = "Allow com.ultron.assistant.ACTION_COMMAND broadcasts",
                checked = state.macroDroidHookEnabled,
                onToggle = onToggleMacroDroidHook
            )
        }

        // Permissions Hub
        SectionCard(title = strings.permissionsTitle) {
            PermissionRow("Microphone (Voice & Wake)", state.permissions.recordAudio, onRequestRuntimePermissions)
            PermissionRow("Contacts Lookup", state.permissions.readContacts, onRequestRuntimePermissions)
            PermissionRow("Direct Phone Calls", state.permissions.callPhone, onRequestRuntimePermissions)
            PermissionRow("Send SMS", state.permissions.sendSms, onRequestRuntimePermissions)
            PermissionRow("Read SMS Inbox", state.permissions.readSms, onRequestRuntimePermissions)
            PermissionRow("Camera Photo & Video", state.permissions.camera, onRequestRuntimePermissions)
            PermissionRow("Post Notifications", state.permissions.postNotifications, onRequestRuntimePermissions)
            PermissionRow("Notification Reader (WhatsApp/SMS)", state.permissions.notificationListener, onOpenNotificationAccess)
            PermissionRow("Floating Overlay (Optional)", state.permissions.overlay, onOpenOverlaySettings)

            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onRequestRuntimePermissions,
                    colors = ButtonDefaults.buttonColors(containerColor = HudBlueAccent),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Grant Runtime", color = HudTextPrimary, fontSize = 12.sp)
                }
                Button(
                    onClick = onOpenAppSettings,
                    colors = ButtonDefaults.buttonColors(containerColor = HudCardBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("App Settings", color = HudTextPrimary, fontSize = 12.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(HudCardBg)
            .border(1.dp, HudCardBorder, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(text = title, color = HudCyan, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        content()
    }
}

@Composable
private fun ChoiceChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) HudBlueAccent else HudCardBg)
            .border(1.dp, if (selected) HudCyan else HudCardBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(text = label, color = HudTextPrimary, fontSize = 12.sp)
    }
}

@Composable
private fun PlainField(label: String, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label, color = HudTextMuted, fontSize = 11.sp) },
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = HudCyan,
            unfocusedBorderColor = HudCardBorder,
            focusedTextColor = HudTextPrimary,
            unfocusedTextColor = HudTextPrimary
        ),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun SecretField(label: String, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label, color = HudTextMuted, fontSize = 11.sp) },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = HudCyan,
            unfocusedBorderColor = HudCardBorder,
            focusedTextColor = HudTextPrimary,
            unfocusedTextColor = HudTextPrimary
        ),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onToggle: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = HudTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text(text = subtitle, color = HudTextSecondary, fontSize = 11.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(checkedThumbColor = HudCyan)
        )
    }
}

@Composable
private fun PermissionRow(name: String, granted: Boolean, onAction: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onAction)
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = name, color = HudTextPrimary, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Text(
            text = if (granted) "GRANTED" else "TAP TO ENABLE",
            color = if (granted) HudOnlineGreen else HudAmberArc,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
