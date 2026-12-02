package com.ultron.assistant

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.ultron.assistant.di.UltronContainer

class UltronApplication : Application() {

    companion object {
        const val CHANNEL_VOICE_SERVICE = "ultron_voice_channel"
        const val CHANNEL_REMINDERS = "ultron_reminders_channel"
    }

    lateinit var container: UltronContainer
        private set

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
        container = UltronContainer(this)
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java) ?: return

            val voiceChannel = NotificationChannel(
                CHANNEL_VOICE_SERVICE,
                "ULTRON Voice Listener",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Persistent background listening notification for ULTRON"
                setShowBadge(false)
            }

            val reminderChannel = NotificationChannel(
                CHANNEL_REMINDERS,
                "ULTRON Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Scheduled timers and voice reminders from ULTRON"
            }

            manager.createNotificationChannel(voiceChannel)
            manager.createNotificationChannel(reminderChannel)
        }
    }
}
