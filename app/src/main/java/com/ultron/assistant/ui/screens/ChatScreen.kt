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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ultron.assistant.model.AssistantLanguage
import com.ultron.assistant.model.ChatMessage
import com.ultron.assistant.model.MessageSender
import com.ultron.assistant.model.UiStrings
import com.ultron.assistant.model.UltronUiState
import com.ultron.assistant.ui.theme.HudBlueAccent
import com.ultron.assistant.ui.theme.HudCardBg
import com.ultron.assistant.ui.theme.HudCardBorder
import com.ultron.assistant.ui.theme.HudCyan
import com.ultron.assistant.ui.theme.HudTextMuted
import com.ultron.assistant.ui.theme.HudTextPrimary
import com.ultron.assistant.ui.theme.HudTextSecondary
import java.util.Locale

/**
 * Dialogue / Chat screen inspired by JARVIS ChatScreen (blue user pills + cyan-bordered assistant bubbles).
 */
@Composable
fun ChatScreen(
    state: UltronUiState,
    strings: UiStrings,
    onSendText: (String) -> Unit,
    onVoiceTap: () -> Unit,
    onClearChat: () -> Unit
) {
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(state.messages.size) {
        if (state.messages.isNotEmpty()) {
            listState.animateScrollToItem(state.messages.size - 1)
        }
    }

    val quickChips = when (state.uiLanguage) {
        AssistantLanguage.BENGALI -> listOf("আজকের ব্রিফিং দাও", "নতুন SMS পড়ো", "সিস্টেম স্ট্যাটাস", "আজকের খবর")
        AssistantLanguage.HINDI -> listOf("आज का सारांश बताओ", "नए मैसेज पढ़ो", "सिस्टम स्थिति", "ताज़ा खबरें")
        else -> listOf("Daily briefing", "Read recent SMS", "System status", "Latest news")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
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
                    text = strings.navChat,
                    color = HudTextPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            IconButton(onClick = onClearChat) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = "Clear Chat",
                    tint = HudTextSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (state.messages.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(HudCardBg)
                            .border(1.dp, HudCardBorder, RoundedCornerShape(16.dp))
                            .padding(16.dp)
                    ) {
                        Text(
                            text = when (state.uiLanguage) {
                                AssistantLanguage.BENGALI ->
                                    "আমি আলট্রন। বাংলা, হিন্দি বা ইংরেজিতে যেকোনো প্রশ্ন করুন বা ফোন কল, SMS, হোয়াটসঅ্যাপ, ইউটিউব ও ক্যামেরা নিয়ন্ত্রণ করুন।"
                                AssistantLanguage.HINDI ->
                                    "मैं अल्ट्रॉन हूँ। हिंदी, बंगाली या अंग्रेज़ी में कुछ भी पूछें या कॉल, SMS, व्हाट्सएप, यूट्यूब और कैमरा नियंत्रित करें।"
                                else ->
                                    "I am ULTRON. Ask me anything in English, Bengali, or Hindi, or control calls, SMS, WhatsApp, YouTube, and Camera."
                            },
                            color = HudTextPrimary,
                            fontSize = 14.sp,
                            lineHeight = 20.sp
                        )
                    }
                }
            } else {
                items(state.messages, key = { it.id }) { msg ->
                    ChatBubbleItem(msg)
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            quickChips.forEach { chip ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(HudCardBg)
                        .border(1.dp, HudCardBorder, RoundedCornerShape(18.dp))
                        .clickable { onSendText(chip) }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text(text = chip, color = HudTextPrimary, fontSize = 12.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = { Text(strings.chatPlaceholder, color = HudTextMuted, fontSize = 13.sp) },
                singleLine = true,
                shape = RoundedCornerShape(26.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = HudCardBg,
                    unfocusedContainerColor = HudCardBg,
                    focusedBorderColor = HudCyan,
                    unfocusedBorderColor = HudCardBorder,
                    focusedTextColor = HudTextPrimary,
                    unfocusedTextColor = HudTextPrimary
                ),
                trailingIcon = {
                    IconButton(onClick = onVoiceTap) {
                        Icon(Icons.Default.Mic, contentDescription = "Voice", tint = HudCyan)
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(
                    onSend = {
                        if (inputText.isNotBlank()) {
                            onSendText(inputText)
                            inputText = ""
                        }
                    }
                ),
                modifier = Modifier.weight(1f)
            )

            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(HudBlueAccent)
                    .clickable {
                        if (inputText.isNotBlank()) {
                            onSendText(inputText)
                            inputText = ""
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Send",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun ChatBubbleItem(msg: ChatMessage) {
    val isUser = msg.sender == MessageSender.USER
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 310.dp)
                .clip(
                    RoundedCornerShape(
                        topStart = 18.dp,
                        topEnd = 18.dp,
                        bottomStart = if (isUser) 18.dp else 4.dp,
                        bottomEnd = if (isUser) 4.dp else 18.dp
                    )
                )
                .background(if (isUser) HudBlueAccent else HudCardBg)
                .border(
                    width = 1.dp,
                    color = if (isUser) HudBlueAccent else HudCardBorder,
                    shape = RoundedCornerShape(
                        topStart = 18.dp,
                        topEnd = 18.dp,
                        bottomStart = if (isUser) 18.dp else 4.dp,
                        bottomEnd = if (isUser) 4.dp else 18.dp
                    )
                )
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Text(
                text = msg.text,
                color = HudTextPrimary,
                fontSize = 14.sp,
                lineHeight = 20.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = msg.formattedTime,
                    color = if (isUser) Color.White.copy(alpha = 0.75f) else HudTextMuted,
                    fontSize = 10.sp
                )
                if (!isUser && msg.latencyMs != null && msg.latencyMs > 0) {
                    val sec = String.format(Locale.US, "%.2f s", msg.latencyMs / 1000f)
                    Text(text = sec, color = HudCyan, fontSize = 10.sp)
                }
                if (!isUser && !msg.actionLabel.isNullOrBlank()) {
                    Text(text = msg.actionLabel, color = HudTextSecondary, fontSize = 10.sp)
                }
            }
        }
    }
}
