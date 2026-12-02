package com.ultron.assistant.device

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Telephony
import android.telephony.SmsManager
import android.util.Log
import androidx.core.content.ContextCompat
import com.ultron.assistant.model.AssistantLanguage

data class SmsEntry(
    val sender: String,
    val body: String,
    val timestamp: Long
)

/**
 * Handles reading incoming SMS messages (via Telephony inbox & NotificationListener)
 * and sending SMS via SmsManager or system SMS composer fallback.
 */
class SmsBridge(
    private val context: Context,
    private val contactsBridge: CallAndContactsBridge
) {

    companion object {
        private const val TAG = "SmsBridge"
    }

    fun sendSms(recipientOrNumber: String, message: String): Result<String> {
        val resolved = contactsBridge.resolvePhoneOrContact(recipientOrNumber)
        val cleanNumber = resolved?.phoneNumber
            ?: recipientOrNumber.filter { it.isDigit() || it == '+' }

        val hasSendPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.SEND_SMS
        ) == PackageManager.PERMISSION_GRANTED

        if (hasSendPermission && cleanNumber.isNotBlank() && message.isNotBlank()) {
            return runCatching {
                val smsManager: SmsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    context.getSystemService(SmsManager::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    SmsManager.getDefault()
                }
                val parts = smsManager.divideMessage(message)
                if (parts.size > 1) {
                    smsManager.sendMultipartTextMessage(cleanNumber, null, parts, null, null)
                } else {
                    smsManager.sendTextMessage(cleanNumber, null, message, null, null)
                }
                "SMS sent to ${resolved?.displayName ?: cleanNumber}"
            }
        }

        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("smsto:$cleanNumber")
            putExtra("sms_body", message)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        return runCatching {
            context.startActivity(intent)
            "Opened SMS composer for ${resolved?.displayName ?: cleanNumber.ifBlank { "recipient" }}"
        }
    }

    fun readRecentMessagesSummary(language: AssistantLanguage, filter: String = "all"): String {
        val smsList = readInboxSms(limit = 4)
        val notifAlerts = UltronNotificationListener.alerts.value
            .filter {
                filter == "all" ||
                    it.appName.contains(filter, ignoreCase = true) ||
                    it.packageName.contains(filter, ignoreCase = true) ||
                    it.title.contains(filter, ignoreCase = true)
            }
            .take(4)

        if (smsList.isEmpty() && notifAlerts.isEmpty()) {
            val hasSmsPerm = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_SMS
            ) == PackageManager.PERMISSION_GRANTED
            val hasNotifAccess = UltronNotificationListener.isConnected(context)

            return when {
                !hasSmsPerm && !hasNotifAccess -> when (language.resolvedUiLanguage()) {
                    AssistantLanguage.BENGALI ->
                        "ইনকামিং মেসেজ পড়তে দয়া করে SMS রিড এবং নোটিফিকেশন অ্যাক্সেস পারমিশন দিন (More -> Permissions)।"
                    AssistantLanguage.HINDI ->
                        "आने वाले संदेश पढ़ने के लिए कृपया SMS और नोटिफिकेशन एक्सेस की अनुमति दें।"
                    else ->
                        "Please grant Read SMS or Notification Access in More -> Permissions so I can read incoming messages."
                }
                else -> when (language.resolvedUiLanguage()) {
                    AssistantLanguage.BENGALI -> "নতুন কোনো SMS বা মেসেজ নোটিফিকেশন পাওয়া যায়নি।"
                    AssistantLanguage.HINDI -> "कोई नया SMS या संदेश नोटिफिकेशन नहीं मिला।"
                    else -> "No recent SMS messages or notifications found."
                }
            }
        }

        return buildString {
            if (smsList.isNotEmpty()) {
                when (language.resolvedUiLanguage()) {
                    AssistantLanguage.BENGALI -> appendLine("সাম্প্রতিক SMS:")
                    AssistantLanguage.HINDI -> appendLine("हाल के SMS:")
                    else -> appendLine("Recent SMS:")
                }
                smsList.forEachIndexed { idx, sms ->
                    appendLine("${idx + 1}. ${sms.sender}: ${sms.body.take(120)}")
                }
            }
            if (notifAlerts.isNotEmpty()) {
                when (language.resolvedUiLanguage()) {
                    AssistantLanguage.BENGALI -> appendLine("সাম্প্রতিক নোটিফিকেশন:")
                    AssistantLanguage.HINDI -> appendLine("हाल की सूचनाएं:")
                    else -> appendLine("Recent Alerts:")
                }
                notifAlerts.forEachIndexed { idx, alert ->
                    appendLine("${idx + 1}. [${alert.appName}] ${alert.title}: ${alert.text.take(110)}")
                }
            }
        }.trim()
    }

    private fun readInboxSms(limit: Int): List<SmsEntry> {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return emptyList()
        }

        val entries = mutableListOf<SmsEntry>()
        try {
            val projection = arrayOf(
                Telephony.Sms.ADDRESS,
                Telephony.Sms.BODY,
                Telephony.Sms.DATE
            )
            context.contentResolver.query(
                Telephony.Sms.Inbox.CONTENT_URI,
                projection,
                null,
                null,
                "${Telephony.Sms.DATE} DESC"
            )?.use { cursor ->
                val addrIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.ADDRESS)
                val bodyIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.BODY)
                val dateIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.DATE)
                while (cursor.moveToNext() && entries.size < limit) {
                    val rawAddr = cursor.getString(addrIdx)?.trim().orEmpty()
                    val body = cursor.getString(bodyIdx)?.trim().orEmpty()
                    val ts = cursor.getLong(dateIdx)
                    if (body.isNotBlank()) {
                        val resolved = contactsBridge.resolvePhoneOrContact(rawAddr)?.displayName ?: rawAddr
                        entries += SmsEntry(sender = resolved.ifBlank { "Unknown" }, body = body, timestamp = ts)
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error reading SMS inbox", e)
        }
        return entries
    }
}
