package com.ultron.assistant.device

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.ultron.assistant.model.NotificationAlert
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Notification listener adapted from JARVIS JarvisNotificationListenerService.
 * Captures incoming SMS, WhatsApp, and important app notifications for voice reading.
 */
class UltronNotificationListener : NotificationListenerService() {

    companion object {
        private const val MAX_ALERTS = 30
        private val _alerts = MutableStateFlow<List<NotificationAlert>>(emptyList())
        val alerts: StateFlow<List<NotificationAlert>> = _alerts.asStateFlow()

        @Volatile
        private var instance: UltronNotificationListener? = null

        fun isConnected(context: Context): Boolean {
            if (instance != null) return true
            val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
                ?: return false
            val expected = ComponentName(context, UltronNotificationListener::class.java).flattenToString()
            return flat.split(':').any { it.equals(expected, ignoreCase = true) }
        }

        fun dismissAlert(key: String) {
            runCatching { instance?.cancelNotification(key) }
            _alerts.value = _alerts.value.filterNot { it.key == key }
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        instance = this
        refreshActiveNotifications()
    }

    override fun onListenerDisconnected() {
        if (instance === this) {
            instance = null
        }
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        if (sbn.packageName == packageName) return
        if ((sbn.notification.flags and Notification.FLAG_ONGOING_EVENT) != 0) return

        val alert = toAlert(sbn) ?: return
        val updated = (_alerts.value.filterNot { it.key == alert.key } + alert)
            .sortedByDescending { it.timestamp }
            .take(MAX_ALERTS)
        _alerts.value = updated
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        sbn ?: return
        _alerts.value = _alerts.value.filterNot { it.key == sbn.key }
    }

    private fun refreshActiveNotifications() {
        val active = runCatching { activeNotifications }.getOrNull() ?: return
        val mapped = active
            .filter { it.packageName != packageName && (it.notification.flags and Notification.FLAG_ONGOING_EVENT) == 0 }
            .mapNotNull { toAlert(it) }
            .sortedByDescending { it.timestamp }
            .take(MAX_ALERTS)
        _alerts.value = mapped
    }

    private fun toAlert(sbn: StatusBarNotification): NotificationAlert? {
        val extras = sbn.notification.extras ?: return null
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim().orEmpty()
        val body = bigText.ifBlank {
            extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        }
        if (title.isBlank() && body.isBlank()) return null

        val appLabel = runCatching {
            val ai = packageManager.getApplicationInfo(sbn.packageName, 0)
            packageManager.getApplicationLabel(ai).toString()
        }.getOrDefault(sbn.packageName)

        return NotificationAlert(
            key = sbn.key,
            appName = appLabel,
            packageName = sbn.packageName,
            title = title,
            text = body,
            timestamp = sbn.postTime
        )
    }
}
