package com.ultron.assistant.voice

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.ultron.assistant.R
import com.ultron.assistant.UltronApplication
import com.ultron.assistant.ui.MainActivity

/**
 * Foreground voice service adapted from JARVIS VoiceService with Android 14/15
 * FOREGROUND_SERVICE_MICROPHONE permission & eligibility guards so it never crashes.
 */
class UltronVoiceService : Service() {

    companion object {
        private const val TAG = "UltronVoiceService"
        private const val NOTIFICATION_ID = 4101
        const val ACTION_START = "com.ultron.assistant.voice.START"
        const val ACTION_STOP = "com.ultron.assistant.voice.STOP"

        fun startSafely(context: Context): Boolean {
            val hasMic = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (!hasMic) {
                Log.w(TAG, "Skipping voice service start: RECORD_AUDIO not granted")
                return false
            }

            val intent = Intent(context, UltronVoiceService::class.java).apply {
                action = ACTION_START
            }
            return try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
                true
            } catch (e: Exception) {
                Log.w(TAG, "Unable to start foreground voice service cleanly", e)
                false
            }
        }

        fun stopSafely(context: Context) {
            try {
                context.stopService(Intent(context, UltronVoiceService::class.java))
            } catch (_: Exception) {
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            val app = application as? UltronApplication
            app?.container?.stopVoiceListening()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        val hasMic = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasMic) {
            Log.w(TAG, "Stopping service: RECORD_AUDIO missing")
            stopSelf()
            return START_NOT_STICKY
        }

        val notification = buildNotification()
        val enteredForeground = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            true
        } catch (se: SecurityException) {
            Log.e(TAG, "FGS microphone eligibility denied by OS; falling back safely", se)
            false
        }

        if (!enteredForeground) {
            stopSelf()
            return START_NOT_STICKY
        }

        return START_STICKY
    }

    private fun buildNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, UltronVoiceService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, UltronApplication.CHANNEL_VOICE_SERVICE)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("ULTRON Active")
            .setContentText("Listening for 'Ultron' in Bengali, Hindi & English")
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openIntent)
            .addAction(0, "Stop", stopIntent)
            .build()
    }

    override fun onDestroy() {
        val manager = getSystemService(NotificationManager::class.java)
        manager?.cancel(NOTIFICATION_ID)
        super.onDestroy()
    }
}
