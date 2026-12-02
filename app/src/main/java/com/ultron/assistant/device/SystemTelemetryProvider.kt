package com.ultron.assistant.device

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import android.os.SystemClock
import com.ultron.assistant.model.AssistantLanguage
import com.ultron.assistant.model.TelemetrySnapshot
import java.util.Locale

/**
 * Live device telemetry reader adapted from JARVIS SystemStatusReport & StatusScreen.
 */
class SystemTelemetryProvider(private val context: Context) {

    fun capture(): TelemetrySnapshot {
        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt() else 0
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val tempC = tempTenths / 10f

        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        activityManager?.getMemoryInfo(memInfo)
        val totalMb = (memInfo.totalMem / (1024L * 1024L)).coerceAtLeast(1L)
        val availMb = memInfo.availMem / (1024L * 1024L)
        val usedMb = (totalMb - availMb).coerceAtLeast(0L)
        val ramPct = ((usedMb * 100f) / totalMb).toInt().coerceIn(0, 100)

        val statFs = StatFs(Environment.getDataDirectory().path)
        val totalStorageGb = statFs.totalBytes / (1024f * 1024f * 1024f)
        val freeStorageGb = statFs.availableBytes / (1024f * 1024f * 1024f)

        val (online, netLabel) = readNetworkState()
        val uptimeMins = SystemClock.elapsedRealtime() / 60_000L

        return TelemetrySnapshot(
            batteryPercent = batteryPct,
            isCharging = isCharging,
            batteryTempC = tempC,
            ramUsedPercent = ramPct,
            ramUsedMb = usedMb,
            ramTotalMb = totalMb,
            storageFreeGb = freeStorageGb,
            storageTotalGb = totalStorageGb,
            networkLabel = netLabel,
            isOnline = online,
            uptimeMinutes = uptimeMins
        )
    }

    private fun readNetworkState(): Pair<Boolean, String> {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false to "Offline"
        val network = cm.activeNetwork ?: return false to "Offline"
        val caps = cm.getNetworkCapabilities(network) ?: return false to "Offline"
        return when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> true to "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> true to "Mobile Data"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> true to "Ethernet"
            else -> true to "Connected"
        }
    }

    fun localizedNetworkLabel(snapshot: TelemetrySnapshot, language: AssistantLanguage): String {
        return when (language.resolvedUiLanguage()) {
            AssistantLanguage.BENGALI -> when (snapshot.networkLabel) {
                "Wi-Fi" -> "ওয়াই-ফাই"
                "Mobile Data" -> "মোবাইল নেট"
                "Offline" -> "অফলাইন"
                else -> "সংযুক্ত"
            }
            AssistantLanguage.HINDI -> when (snapshot.networkLabel) {
                "Wi-Fi" -> "वाई-फ़ाई"
                "Mobile Data" -> "मोबाइल नेटवर्क"
                "Offline" -> "ऑफ़लाइन"
                else -> "कनेक्टेड"
            }
            else -> snapshot.networkLabel
        }
    }

    fun formatSpokenReport(snapshot: TelemetrySnapshot, language: AssistantLanguage): String {
        val freeStr = String.format(Locale.US, "%.1f", snapshot.storageFreeGb)
        val tempStr = String.format(Locale.US, "%.1f", snapshot.batteryTempC)
        val net = localizedNetworkLabel(snapshot, language)
        return when (language.resolvedUiLanguage()) {
            AssistantLanguage.BENGALI ->
                "ব্যাটারি ${snapshot.batteryPercent} শতাংশ${if (snapshot.isCharging) " (চার্জ হচ্ছে)" else ""}, " +
                    "তাপমাত্রা $tempStr ডিগ্রি। RAM ব্যবহার ${snapshot.ramUsedPercent} শতাংশ, " +
                    "ফাঁকা স্টোরেজ $freeStr জিবি, এবং নেটওয়ার্ক $net।"

            AssistantLanguage.HINDI ->
                "बैटरी ${snapshot.batteryPercent} प्रतिशत${if (snapshot.isCharging) " (चार्ज हो रही है)" else ""}, " +
                    "तापमान $tempStr डिग्री। मेमोरी उपयोग ${snapshot.ramUsedPercent} प्रतिशत, " +
                    "खाली स्टोरेज $freeStr जीबी, और नेटवर्क $net है।"

            else ->
                "Battery is at ${snapshot.batteryPercent}%${if (snapshot.isCharging) " and charging" else ""} " +
                    "at ${tempStr}°C. RAM usage is ${snapshot.ramUsedPercent}%, free storage is $freeStr GB, " +
                    "and network is $net."
        }
    }
}
