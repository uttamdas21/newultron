package com.ultron.assistant.device

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.ContactsContract
import android.provider.Settings
import android.util.Log
import androidx.core.content.ContextCompat
import com.ultron.assistant.model.PermissionStateSnapshot

data class ResolvedContact(
    val displayName: String,
    val phoneNumber: String
)

/**
 * Resolves device contacts and initiates phone calls safely with runtime permission fallbacks.
 */
class CallAndContactsBridge(private val context: Context) {

    companion object {
        private const val TAG = "CallAndContactsBridge"
    }

    fun inspectPermissions(): PermissionStateSnapshot {
        fun granted(perm: String): Boolean =
            ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED

        val postNotif = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            granted(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            true
        }

        return PermissionStateSnapshot(
            recordAudio = granted(Manifest.permission.RECORD_AUDIO),
            callPhone = granted(Manifest.permission.CALL_PHONE),
            readContacts = granted(Manifest.permission.READ_CONTACTS),
            sendSms = granted(Manifest.permission.SEND_SMS),
            readSms = granted(Manifest.permission.READ_SMS),
            camera = granted(Manifest.permission.CAMERA),
            postNotifications = postNotif,
            notificationListener = UltronNotificationListener.isConnected(context),
            overlay = Settings.canDrawOverlays(context)
        )
    }

    fun resolvePhoneOrContact(target: String): ResolvedContact? {
        val trimmed = target.trim()
        if (trimmed.isBlank()) return null

        val digitsOnly = trimmed.filter { it.isDigit() || it == '+' }
        if (digitsOnly.length >= 3 && digitsOnly.count { it.isDigit() } >= 3) {
            return ResolvedContact(displayName = trimmed, phoneNumber = digitsOnly)
        }

        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return null
        }

        val uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )

        return try {
            val candidates = mutableListOf<ResolvedContact>()
            context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                val nameIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
                val queryLower = trimmed.lowercase()
                while (cursor.moveToNext()) {
                    val name = cursor.getString(nameIdx)?.trim().orEmpty()
                    val num = cursor.getString(numIdx)?.filter { it.isDigit() || it == '+' }.orEmpty()
                    if (name.isBlank() || num.isBlank()) continue
                    val nameLower = name.lowercase()
                    if (nameLower == queryLower) {
                        return ResolvedContact(name, num)
                    }
                    if (nameLower.contains(queryLower) || queryLower.contains(nameLower)) {
                        candidates += ResolvedContact(name, num)
                    }
                }
            }
            candidates.firstOrNull()
        } catch (e: Exception) {
            Log.e(TAG, "Failed resolving contact for $target", e)
            null
        }
    }

    fun placeCall(phoneNumber: String): Result<String> {
        val clean = phoneNumber.filter { it.isDigit() || it == '+' }
        if (clean.isBlank()) {
            return Result.failure(IllegalArgumentException("Valid phone number is required"))
        }

        val hasCallPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CALL_PHONE
        ) == PackageManager.PERMISSION_GRANTED

        val intent = if (hasCallPermission) {
            Intent(Intent.ACTION_CALL, Uri.parse("tel:$clean"))
        } else {
            Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean"))
        }.apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }

        return runCatching {
            context.startActivity(intent)
            if (hasCallPermission) "Calling $clean" else "Opened dialer for $clean"
        }
    }
}
