package com.ultron.assistant.device

import android.content.Context
import com.ultron.assistant.model.ActionIntent
import com.ultron.assistant.model.AssistantLanguage

/**
 * Facade routing validated device intents to their specialized Android bridges.
 */
class DeviceController(
    context: Context,
    val telemetryProvider: SystemTelemetryProvider = SystemTelemetryProvider(context),
    val callAndContacts: CallAndContactsBridge = CallAndContactsBridge(context),
    val smsBridge: SmsBridge = SmsBridge(context, callAndContacts),
    val whatsAppBridge: WhatsAppBridge = WhatsAppBridge(context, callAndContacts),
    val mediaAndApps: MediaAndAppBridge = MediaAndAppBridge(context),
    val cameraBridge: CameraBridge = CameraBridge(context),
    val reminderScheduler: ReminderScheduler = ReminderScheduler(context)
) {

    fun executeAction(intent: ActionIntent, language: AssistantLanguage): Result<String> {
        return when (intent) {
            is ActionIntent.CallPhone -> {
                val resolved = intent.resolvedNumber?.let {
                    ResolvedContact(intent.resolvedName ?: intent.target, it)
                } ?: callAndContacts.resolvePhoneOrContact(intent.target)

                if (resolved == null) {
                    Result.failure(
                        IllegalStateException(
                            when (language.resolvedUiLanguage()) {
                                AssistantLanguage.BENGALI -> "'${intent.target}' এর ফোন নম্বর পাওয়া যায়নি।"
                                AssistantLanguage.HINDI -> "'${intent.target}' का फ़ोन नंबर नहीं मिला।"
                                else -> "Could not find phone number for '${intent.target}'."
                            }
                        )
                    )
                } else {
                    callAndContacts.placeCall(resolved.phoneNumber).map {
                        when (language.resolvedUiLanguage()) {
                            AssistantLanguage.BENGALI -> "${resolved.displayName}-কে কল করছি।"
                            AssistantLanguage.HINDI -> "${resolved.displayName} को कॉल कर रहा हूँ।"
                            else -> "Calling ${resolved.displayName}."
                        }
                    }
                }
            }

            is ActionIntent.SendSms -> {
                smsBridge.sendSms(intent.resolvedNumber ?: intent.recipient, intent.message)
            }

            is ActionIntent.ReadSmsAndNotifications -> {
                Result.success(smsBridge.readRecentMessagesSummary(language, intent.filter))
            }

            is ActionIntent.SendWhatsApp -> {
                whatsAppBridge.sendMessage(intent.resolvedNumber ?: intent.recipient, intent.message)
            }

            is ActionIntent.OpenApp -> {
                mediaAndApps.openApp(intent.appName, intent.packageName)
            }

            is ActionIntent.YouTubeSearch -> {
                mediaAndApps.openYouTubeSearch(intent.query)
            }

            is ActionIntent.CameraCapturePhoto -> {
                cameraBridge.capturePhoto()
            }

            is ActionIntent.CameraCaptureVideo -> {
                cameraBridge.recordVideo()
            }

            is ActionIntent.ToggleFlashlight -> {
                cameraBridge.toggleFlashlight(intent.enable)
            }

            is ActionIntent.AdjustVolume -> {
                mediaAndApps.adjustVolume(intent.direction, intent.percent)
            }

            is ActionIntent.OpenSystemSetting -> {
                mediaAndApps.openSystemSetting(intent.setting)
            }

            is ActionIntent.WebSearch -> {
                mediaAndApps.openBrowserSearch(intent.query)
            }

            is ActionIntent.SetReminder -> {
                reminderScheduler.scheduleReminder(intent.title, intent.delayMinutes)
            }

            is ActionIntent.SystemStatus -> {
                val snap = telemetryProvider.capture()
                Result.success(telemetryProvider.formatSpokenReport(snap, language))
            }

            is ActionIntent.TriggerMacroDroid -> {
                mediaAndApps.triggerMacroDroid(intent.macroName, intent.payload)
            }

            else -> Result.success("")
        }
    }
}
