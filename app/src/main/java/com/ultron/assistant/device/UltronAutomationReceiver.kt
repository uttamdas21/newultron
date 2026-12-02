package com.ultron.assistant.device

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.ultron.assistant.UltronApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Automation receiver allowing MacroDroid / Tasker to send voice or text commands to ULTRON
 * when enabled by the user in Settings -> Automation Hook.
 */
class UltronAutomationReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "UltronAutomationRx"
        const val EXTRA_COMMAND = "command"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val command = intent.getStringExtra(EXTRA_COMMAND)?.trim().orEmpty()
        if (command.isBlank()) return

        val app = context.applicationContext as? UltronApplication ?: return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.Main).launch {
            try {
                val enabled = app.container.configStore.macroDroidHookEnabled.first()
                if (!enabled) {
                    Log.i(TAG, "Ignoring external automation intent (disabled in settings)")
                } else {
                    app.container.processUserCommand(command, shouldSpeak = false)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
