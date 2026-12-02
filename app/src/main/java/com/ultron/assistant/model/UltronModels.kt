package com.ultron.assistant.model

import kotlinx.serialization.Serializable
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class NavTab {
    HOME,
    CHAT,
    MEMORY,
    LIVE,
    SKILLS,
    MORE
}

enum class CorePhase {
    IDLE,
    LISTENING,
    THINKING,
    SPEAKING,
    ERROR
}

enum class AssistantLanguage(
    val code: String,
    val sttTag: String,
    val ttsLocaleTag: String,
    val shortLabel: String,
    val displayName: String,
    val wakeWordLabel: String
) {
    BENGALI("bn", "bn-IN", "bn-IN", "বাংলা", "বাংলা (Bengali)", "আলট্রন"),
    HINDI("hi", "hi-IN", "hi-IN", "हिन्दी", "हिन्दी (Hindi)", "अल्ट्रॉन"),
    ENGLISH("en", "en-IN", "en-US", "EN", "English", "Ultron"),
    AUTO("auto", "bn-IN", "bn-IN", "AUTO", "Auto (BN/HI/EN)", "Ultron");

    fun resolvedUiLanguage(): AssistantLanguage =
        if (this == AUTO) BENGALI else this
}

enum class LLMProvider(val displayName: String, val defaultModel: String) {
    GROQ("Groq (Fast Cloud)", "llama-3.3-70b-versatile"),
    GEMINI("Google Gemini", "gemini-2.5-flash"),
    CUSTOM_OPENAI("Custom OpenAI Endpoint", "gpt-4o-mini")
}

enum class TtsMode(val displayName: String) {
    ANDROID_NATIVE("Android Multilingual TTS"),
    ELEVEN_LABS("ElevenLabs AI Voice")
}

enum class MessageSender {
    USER,
    ULTRON,
    SYSTEM
}

enum class ActiveSheet {
    NONE,
    QUICK_ACTIONS,
    ROUTINES,
    SYSTEM_STATUS,
    SITUATION_ANALYSIS
}

@Serializable
data class TelemetrySnapshot(
    val batteryPercent: Int = 0,
    val isCharging: Boolean = false,
    val batteryTempC: Float = 0f,
    val ramUsedPercent: Int = 0,
    val ramUsedMb: Long = 0L,
    val ramTotalMb: Long = 0L,
    val storageFreeGb: Float = 0f,
    val storageTotalGb: Float = 0f,
    val networkLabel: String = "Offline",
    val isOnline: Boolean = false,
    val uptimeMinutes: Long = 0L
)

@Serializable
sealed class ActionIntent {
    @Serializable
    data class CallPhone(
        val target: String,
        val resolvedNumber: String? = null,
        val resolvedName: String? = null
    ) : ActionIntent()

    @Serializable
    data class SendSms(
        val recipient: String,
        val message: String,
        val resolvedNumber: String? = null
    ) : ActionIntent()

    @Serializable
    data class ReadSmsAndNotifications(
        val filter: String = "all"
    ) : ActionIntent()

    @Serializable
    data class SendWhatsApp(
        val recipient: String? = null,
        val message: String,
        val resolvedNumber: String? = null
    ) : ActionIntent()

    @Serializable
    data class OpenApp(
        val appName: String,
        val packageName: String? = null
    ) : ActionIntent()

    @Serializable
    data class YouTubeSearch(
        val query: String
    ) : ActionIntent()

    @Serializable
    data object CameraCapturePhoto : ActionIntent()

    @Serializable
    data object CameraCaptureVideo : ActionIntent()

    @Serializable
    data class ToggleFlashlight(
        val enable: Boolean? = null
    ) : ActionIntent()

    @Serializable
    data class AdjustVolume(
        val direction: String, // "up", "down", "mute", "max"
        val percent: Int? = null
    ) : ActionIntent()

    @Serializable
    data class OpenSystemSetting(
        val setting: String // "wifi", "bluetooth", "settings", "battery", "display"
    ) : ActionIntent()

    @Serializable
    data class WebSearch(
        val query: String
    ) : ActionIntent()

    @Serializable
    data class WebAnswer(
        val query: String
    ) : ActionIntent()

    @Serializable
    data class WeatherQuery(
        val city: String = ""
    ) : ActionIntent()

    @Serializable
    data class NewsQuery(
        val topic: String = ""
    ) : ActionIntent()

    @Serializable
    data class SetReminder(
        val title: String,
        val delayMinutes: Int = 5
    ) : ActionIntent()

    @Serializable
    data object SystemStatus : ActionIntent()

    @Serializable
    data object DailyBriefing : ActionIntent()

    @Serializable
    data class RunRoutine(
        val routineName: String
    ) : ActionIntent()

    @Serializable
    data class RememberFact(
        val key: String,
        val value: String
    ) : ActionIntent()

    @Serializable
    data class ForgetFact(
        val query: String
    ) : ActionIntent()

    @Serializable
    data class TriggerMacroDroid(
        val macroName: String,
        val payload: String = ""
    ) : ActionIntent()
}

data class PendingConfirmation(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val description: String,
    val intent: ActionIntent,
    val language: AssistantLanguage
)

@Serializable
data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val sender: MessageSender,
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val detectedLanguage: AssistantLanguage = AssistantLanguage.BENGALI,
    val actionLabel: String? = null,
    val latencyMs: Long? = null
) {
    val formattedTime: String
        get() = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(timestamp))
}

@Serializable
data class MemoryFact(
    val id: String = UUID.randomUUID().toString(),
    val key: String,
    val value: String,
    val category: String = "personal",
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
data class UltronRoutine(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val triggerPhrase: String,
    val steps: List<String>,
    val enabled: Boolean = true
)

@Serializable
data class SkillInfo(
    val id: String,
    val category: String,
    val nameEn: String,
    val nameBn: String,
    val nameHi: String,
    val descEn: String,
    val descBn: String,
    val descHi: String,
    val examples: List<String> = emptyList(),
    val riskLevel: String = "safe",
    val onlineRequired: Boolean = false
) {
    fun localizedName(lang: AssistantLanguage): String = when (lang.resolvedUiLanguage()) {
        AssistantLanguage.BENGALI -> nameBn
        AssistantLanguage.HINDI -> nameHi
        else -> nameEn
    }

    fun localizedDescription(lang: AssistantLanguage): String = when (lang.resolvedUiLanguage()) {
        AssistantLanguage.BENGALI -> descBn
        AssistantLanguage.HINDI -> descHi
        else -> descEn
    }
}

data class NotificationAlert(
    val key: String,
    val appName: String,
    val packageName: String,
    val title: String,
    val text: String,
    val timestamp: Long
)

data class PermissionStateSnapshot(
    val recordAudio: Boolean = false,
    val callPhone: Boolean = false,
    val readContacts: Boolean = false,
    val sendSms: Boolean = false,
    val readSms: Boolean = false,
    val camera: Boolean = false,
    val postNotifications: Boolean = true,
    val notificationListener: Boolean = false,
    val overlay: Boolean = false
)

data class UltronUiState(
    val activeTab: NavTab = NavTab.HOME,
    val activeSheet: ActiveSheet = ActiveSheet.NONE,
    val phase: CorePhase = CorePhase.IDLE,
    val selectedLanguage: AssistantLanguage = AssistantLanguage.BENGALI,
    val uiLanguage: AssistantLanguage = AssistantLanguage.BENGALI,
    val lastDetectedSpeechLanguage: AssistantLanguage = AssistantLanguage.BENGALI,
    val liveModeEnabled: Boolean = false,
    val handsFreeNoWakeWord: Boolean = true,
    val wakeWordRequired: Boolean = true,
    val isListening: Boolean = false,
    val rmsLevel: Float = 0f,
    val partialTranscript: String = "",
    val statusBannerText: String = "",
    val lastResponse: String = "",
    val currentTimeText: String = "00:00",
    val telemetry: TelemetrySnapshot = TelemetrySnapshot(),
    val messages: List<ChatMessage> = emptyList(),
    val facts: List<MemoryFact> = emptyList(),
    val routines: List<UltronRoutine> = emptyList(),
    val skills: List<SkillInfo> = emptyList(),
    val notifications: List<NotificationAlert> = emptyList(),
    val permissions: PermissionStateSnapshot = PermissionStateSnapshot(),
    val pendingConfirmation: PendingConfirmation? = null,
    val situationReport: String = "",
    val isSituationLoading: Boolean = false,
    val activeProvider: LLMProvider = LLMProvider.GROQ,
    val activeTtsMode: TtsMode = TtsMode.ANDROID_NATIVE,
    val confirmBeforeCallSms: Boolean = true,
    val macroDroidHookEnabled: Boolean = false,
    val errorMessage: String? = null
)
