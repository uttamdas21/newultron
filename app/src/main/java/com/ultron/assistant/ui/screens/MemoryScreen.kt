package com.ultron.assistant.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ultron.assistant.model.UiStrings
import com.ultron.assistant.model.UltronUiState
import com.ultron.assistant.ui.theme.HudBlueAccent
import com.ultron.assistant.ui.theme.HudCardBg
import com.ultron.assistant.ui.theme.HudCardBorder
import com.ultron.assistant.ui.theme.HudCyan
import com.ultron.assistant.ui.theme.HudErrorRed
import com.ultron.assistant.ui.theme.HudTextMuted
import com.ultron.assistant.ui.theme.HudTextPrimary
import com.ultron.assistant.ui.theme.HudTextSecondary
import kotlin.math.cos
import kotlin.math.sin

/**
 * Long-term memory screen with neural node graph visualization adapted from JARVIS MemoryGraphView.
 */
@Composable
fun MemoryScreen(
    state: UltronUiState,
    strings: UiStrings,
    onAddFact: (String, String) -> Unit,
    onDeleteFact: (String) -> Unit
) {
    var factKey by remember { mutableStateOf("") }
    var factVal by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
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
                text = strings.memoryTitle,
                color = HudTextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        // Neural Memory Constellation Graph
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(HudCardBg)
                .border(1.dp, HudCardBorder, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            val nodeCount = state.facts.size.coerceIn(1, 12)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(size.width / 2f, size.height / 2f)
                drawCircle(color = HudCyan, radius = 10f, center = c)
                for (i in 0 until nodeCount) {
                    val angle = (2.0 * Math.PI * i) / nodeCount.coerceAtLeast(1)
                    val radius = (size.minDimension * 0.36f)
                    val p = Offset(
                        c.x + (radius * 1.7f * cos(angle)).toFloat(),
                        c.y + (radius * sin(angle)).toFloat()
                    )
                    drawLine(color = HudCardBorder, start = c, end = p, strokeWidth = 2f)
                    drawCircle(color = HudCyan.copy(alpha = 0.85f), radius = 6f, center = p)
                }
            }
            Text(
                text = "${state.facts.size} facts • ${state.messages.size} turns",
                color = HudTextSecondary,
                fontSize = 11.sp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp)
            )
        }

        // Quick Add Fact
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(HudCardBg)
                .border(1.dp, HudCardBorder, RoundedCornerShape(16.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = factKey,
                    onValueChange = { factKey = it },
                    placeholder = { Text("Key", color = HudTextMuted, fontSize = 12.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = HudCyan,
                        unfocusedBorderColor = HudCardBorder,
                        focusedTextColor = HudTextPrimary,
                        unfocusedTextColor = HudTextPrimary
                    ),
                    modifier = Modifier.weight(0.9f)
                )
                OutlinedTextField(
                    value = factVal,
                    onValueChange = { factVal = it },
                    placeholder = { Text(strings.addFactHint, color = HudTextMuted, fontSize = 12.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = HudCyan,
                        unfocusedBorderColor = HudCardBorder,
                        focusedTextColor = HudTextPrimary,
                        unfocusedTextColor = HudTextPrimary
                    ),
                    modifier = Modifier.weight(1.4f)
                )
            }
            Button(
                onClick = {
                    if (factKey.isNotBlank() && factVal.isNotBlank()) {
                        onAddFact(factKey, factVal)
                        factKey = ""
                        factVal = ""
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = HudBlueAccent),
                modifier = Modifier.align(Alignment.End)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, tint = HudTextPrimary)
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.saveLabel, color = HudTextPrimary)
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (state.facts.isEmpty()) {
                item {
                    Text(
                        text = strings.memoryEmpty,
                        color = HudTextSecondary,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            } else {
                items(state.facts, key = { it.id }) { fact ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(HudCardBg)
                            .border(1.dp, HudCardBorder, RoundedCornerShape(14.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = fact.key, color = HudCyan, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Text(text = fact.value, color = HudTextPrimary, fontSize = 14.sp)
                        }
                        IconButton(onClick = { onDeleteFact(fact.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Forget", tint = HudErrorRed)
                        }
                    }
                }
            }
        }
    }
}
