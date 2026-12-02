package com.ultron.assistant.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.ultron.assistant.model.PendingConfirmation
import com.ultron.assistant.model.UiStrings
import com.ultron.assistant.ui.theme.HudBlueAccent
import com.ultron.assistant.ui.theme.HudCardBg
import com.ultron.assistant.ui.theme.HudCyan
import com.ultron.assistant.ui.theme.HudTextPrimary
import com.ultron.assistant.ui.theme.HudTextSecondary

/**
 * Confirmation dialog safeguarding high-impact actions like direct phone calls and SMS dispatch.
 */
@Composable
fun ActionConfirmationDialog(
    confirmation: PendingConfirmation,
    strings: UiStrings,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = HudCardBg,
        title = {
            Text(text = confirmation.title, color = HudCyan)
        },
        text = {
            Text(text = confirmation.description, color = HudTextPrimary)
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = HudBlueAccent)
            ) {
                Text(text = strings.confirmYes, color = HudTextPrimary)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text(text = strings.confirmNo, color = HudTextSecondary)
            }
        }
    )
}
