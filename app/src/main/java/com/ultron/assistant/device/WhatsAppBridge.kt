package com.ultron.assistant.device

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri

/**
 * Dispatches WhatsApp messages using contact phone resolution and WhatsApp Intent APIs.
 */
class WhatsAppBridge(
    private val context: Context,
    private val contactsBridge: CallAndContactsBridge
) {

    fun sendMessage(recipient: String?, message: String): Result<String> {
        val resolved = recipient?.takeIf { it.isNotBlank() }?.let {
            contactsBridge.resolvePhoneOrContact(it)
        }
        val number = resolved?.phoneNumber?.filter { it.isDigit() || it == '+' }

        val waPackage = listOf("com.whatsapp", "com.whatsapp.w4b")
            .firstOrNull { isPackageInstalled(it) }

        val encodedMsg = Uri.encode(message)
        val url = if (!number.isNullOrBlank()) {
            val waPhone = number.removePrefix("+")
            "https://api.whatsapp.com/send?phone=$waPhone&text=$encodedMsg"
        } else {
            "https://api.whatsapp.com/send?text=$encodedMsg"
        }

        if (waPackage != null) {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                setPackage(waPackage)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            val direct = runCatching {
                context.startActivity(intent)
                "WhatsApp ready for ${resolved?.displayName ?: number ?: "contact"}"
            }
            if (direct.isSuccess) return direct
        }

        val fallback = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        return runCatching {
            context.startActivity(fallback)
            "Opened WhatsApp link"
        }
    }

    private fun isPackageInstalled(pkg: String): Boolean = try {
        context.packageManager.getPackageInfo(pkg, 0)
        true
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }
}
