package com.ultron.assistant.device

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build

/**
 * Schedules reminder notifications safely across Android API levels without crashing on exact alarm restrictions.
 */
class ReminderScheduler(private val context: Context) {

    fun scheduleReminder(title: String, delayMinutes: Int): Result<String> {
        val safeMinutes = delayMinutes.coerceIn(1, 1440)
        val triggerAt = System.currentTimeMillis() + safeMinutes * 60_000L
        val requestCode = (System.currentTimeMillis() % Int.MAX_VALUE).toInt()

        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(ReminderReceiver.EXTRA_TITLE, title)
            putExtra(ReminderReceiver.EXTRA_ID, requestCode)
        }

        val pending = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return runCatching {
            val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            }
            "Reminder set for $safeMinutes min: $title"
        }
    }
}
