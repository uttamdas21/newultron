package com.ultron.assistant.device

import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.Uri
import android.provider.Settings
import android.util.Log
import java.util.Locale

/**
 * Handles YouTube video/music search, installed app launching (including Bengali/Hindi aliases),
 * system volume/settings, web browser opening, and MacroDroid automation dispatch.
 */
class MediaAndAppBridge(private val context: Context) {

    companion object {
        private const val TAG = "MediaAndAppBridge"
        const val ACTION_MACRODROID_EVENT = "com.ultron.assistant.MACRODROID_TRIGGER"

        private val knownAliases = mapOf(
            "youtube" to "com.google.android.youtube",
            "ইউটিউব" to "com.google.android.youtube",
            "यूट्यूब" to "com.google.android.youtube",
            "whatsapp" to "com.whatsapp",
            "হোয়াটসঅ্যাপ" to "com.whatsapp",
            "হোয়াটসঅ্যাপ" to "com.whatsapp",
            "व्हाट्सएप" to "com.whatsapp",
            "facebook" to "com.facebook.katana",
            "ফেসবুক" to "com.facebook.katana",
            "फेसबुक" to "com.facebook.katana",
            "chrome" to "com.android.chrome",
            "ক্রোম" to "com.android.chrome",
            "क्रोम" to "com.android.chrome",
            "instagram" to "com.instagram.android",
            "ইনস্টাগ্রাম" to "com.instagram.android",
            "telegram" to "org.telegram.messenger",
            "টেলিগ্রাম" to "org.telegram.messenger",
            "maps" to "com.google.android.apps.maps",
            "ম্যাপস" to "com.google.android.apps.maps",
            "gmail" to "com.google.android.gm",
            "জিমেইল" to "com.google.android.gm",
            "macrodroid" to "com.arlosoft.macrodroid",
            "ম্যাক্রোড্রয়েড" to "com.arlosoft.macrodroid"
        )
    }

    private val audioManager by lazy {
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }

    fun openYouTubeSearch(query: String): Result<String> {
        val trimmed = query.trim()
        if (trimmed.isBlank()) {
            return openApp("youtube", "com.google.android.youtube")
        }

        val ytSearchIntent = Intent(Intent.ACTION_SEARCH).apply {
            setPackage("com.google.android.youtube")
            putExtra("query", trimmed)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        val appSearch = runCatching {
            context.startActivity(ytSearchIntent)
            "Searching YouTube for '$trimmed'"
        }
        if (appSearch.isSuccess) return appSearch

        val webUrl = "https://www.youtube.com/results?search_query=${Uri.encode(trimmed)}"
        return openUrl(webUrl).map { "Opened YouTube search for '$trimmed'" }
    }

    fun openApp(appName: String, explicitPackage: String? = null): Result<String> {
        val cleanName = appName.trim()
        val lower = cleanName.lowercase(Locale.ROOT)

        if (lower in setOf("settings", "সেটিংস", "সেটিং", "सेटिंग", "सेटिंग्स")) {
            return openSystemSetting("settings")
        }

        val pm = context.packageManager
        val directPkg = explicitPackage ?: knownAliases[lower] ?: findInstalledPackageByName(lower, pm)

        if (directPkg != null) {
            val launch = pm.getLaunchIntentForPackage(directPkg)
            if (launch != null) {
                launch.flags = Intent.FLAG_ACTIVITY_NEW_TASK
                return runCatching {
                    context.startActivity(launch)
                    "Opened $cleanName"
                }
            }
        }

        return when {
            lower.contains("youtube") || lower.contains("ইউটিউব") || lower.contains("यूट्यूब") ->
                openUrl("https://www.youtube.com")
            lower.contains("facebook") || lower.contains("ফেসবুক") || lower.contains("फेसबुक") ->
                openUrl("https://www.facebook.com")
            else -> Result.failure(IllegalStateException("App '$cleanName' not found on device"))
        }
    }

    fun openBrowserSearch(query: String): Result<String> {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return Result.failure(IllegalArgumentException("Empty search query"))

        val searchIntent = Intent(Intent.ACTION_WEB_SEARCH).apply {
            putExtra(SearchManager.QUERY, trimmed)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        return runCatching {
            context.startActivity(searchIntent)
            "Searching web for '$trimmed'"
        }.recoverCatching {
            openUrl("https://www.google.com/search?q=${Uri.encode(trimmed)}").getOrThrow()
        }
    }

    fun adjustVolume(direction: String, percent: Int? = null): Result<String> {
        return runCatching {
            val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            if (percent != null) {
                val target = ((percent.coerceIn(0, 100) / 100f) * maxVol).toInt()
                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, AudioManager.FLAG_SHOW_UI)
                return@runCatching "Volume set to $percent%"
            }

            when (direction.lowercase(Locale.ROOT)) {
                "up", "raise", "increase" -> {
                    audioManager.adjustStreamVolume(
                        AudioManager.STREAM_MUSIC,
                        AudioManager.ADJUST_RAISE,
                        AudioManager.FLAG_SHOW_UI
                    )
                    "Volume increased"
                }
                "down", "lower", "decrease" -> {
                    audioManager.adjustStreamVolume(
                        AudioManager.STREAM_MUSIC,
                        AudioManager.ADJUST_LOWER,
                        AudioManager.FLAG_SHOW_UI
                    )
                    "Volume decreased"
                }
                "mute", "silent" -> {
                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, 0, AudioManager.FLAG_SHOW_UI)
                    "Media muted"
                }
                "max", "full" -> {
                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, maxVol, AudioManager.FLAG_SHOW_UI)
                    "Volume set to maximum"
                }
                else -> "Volume adjusted"
            }
        }
    }

    fun openSystemSetting(setting: String): Result<String> {
        val action = when (setting.lowercase(Locale.ROOT)) {
            "wifi", "wi-fi" -> Settings.ACTION_WIFI_SETTINGS
            "bluetooth" -> Settings.ACTION_BLUETOOTH_SETTINGS
            "battery" -> Settings.ACTION_BATTERY_SAVER_SETTINGS
            "display", "brightness" -> Settings.ACTION_DISPLAY_SETTINGS
            else -> Settings.ACTION_SETTINGS
        }
        val intent = Intent(action).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK }
        return runCatching {
            context.startActivity(intent)
            "Opened ${setting.uppercase(Locale.ROOT)} settings"
        }
    }

    fun triggerMacroDroid(macroName: String, payload: String = ""): Result<String> {
        val cleanMacro = macroName.trim()
        if (cleanMacro.isBlank()) {
            return Result.failure(IllegalArgumentException("Macro name is empty"))
        }

        val broadcast = Intent(ACTION_MACRODROID_EVENT).apply {
            putExtra("macro_name", cleanMacro)
            putExtra("payload", payload)
            putExtra("source", "ULTRON")
        }
        context.sendBroadcast(broadcast)

        val macroDroidIntent = Intent("com.arlosoft.macrodroid.action.RUN_MACRO").apply {
            setPackage("com.arlosoft.macrodroid")
            putExtra("macro_name", cleanMacro)
            putExtra("payload", payload)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        return runCatching {
            if (isPackageInstalled("com.arlosoft.macrodroid")) {
                context.sendBroadcast(macroDroidIntent)
                "MacroDroid trigger sent: $cleanMacro"
            } else {
                "Automation broadcast sent: $cleanMacro (install MacroDroid to bind external macros)"
            }
        }.onFailure {
            Log.w(TAG, "MacroDroid dispatch warning", it)
        }
    }

    fun openUrl(url: String): Result<String> {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        return runCatching {
            context.startActivity(intent)
            "Opened $url"
        }
    }

    private fun findInstalledPackageByName(queryLower: String, pm: PackageManager): String? {
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val activities = pm.queryIntentActivities(launcherIntent, 0)
        for (resolve in activities) {
            val label = resolve.loadLabel(pm).toString().lowercase(Locale.ROOT)
            val pkg = resolve.activityInfo.packageName
            if (label == queryLower || label.contains(queryLower) || pkg.lowercase(Locale.ROOT).contains(queryLower)) {
                return pkg
            }
        }
        return null
    }

    private fun isPackageInstalled(pkg: String): Boolean = try {
        context.packageManager.getPackageInfo(pkg, 0)
        true
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }
}
