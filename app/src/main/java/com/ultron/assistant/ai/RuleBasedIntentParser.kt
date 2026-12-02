package com.ultron.assistant.ai

import com.ultron.assistant.model.ActionIntent
import com.ultron.assistant.model.AssistantLanguage
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.util.Locale

/**
 * Zero-latency multilingual intent parser adapted from JARVIS RuleBasedIntentResolver.
 * Recognizes Bengali, Hindi, English, and mixed natural commands.
 */
object RuleBasedIntentParser {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    fun parseQuickCommand(rawInput: String): ActionIntent? {
        val text = rawInput.trim()
        if (text.isBlank()) return null
        val lower = text.lowercase(Locale.ROOT)

        // 1. Read incoming SMS / Notifications
        if (matchesAny(
                lower, text,
                "read sms", "read message", "read messages", "read notifications", "check sms", "check messages",
                "মেসেজ পড়", "এসএমএস পড়", "নোটিফিকেশন পড়", "নতুন মেসেজ",
                "मैसेज पढ़", "एसएमएस पढ़", "नोटिफिकेशन पढ़", "संदेश पढ़"
            )
        ) {
            return ActionIntent.ReadSmsAndNotifications()
        }

        // 2. Daily Briefing & System Status
        if (matchesAny(
                lower, text,
                "daily briefing", "morning briefing", "today's briefing",
                "ব্রিফিং", "আজকের সারাংশ", "সারাদিনের রিপোর্ট",
                "ब्रीफिंग", "आज का सारांश", "दैनिक सारांश"
            )
        ) {
            return ActionIntent.DailyBriefing
        }

        if (matchesAny(
                lower, text,
                "system status", "battery status", "ram status", "device status", "phone status",
                "সিস্টেম স্ট্যাটাস", "ব্যাটারি কত", "মেমোরি কত", "ফোনের অবস্থা",
                "सिस्टम स्थिति", "बैटरी कितनी", "मेमोरी कितनी", "फ़ोन की स्थिति"
            )
        ) {
            return ActionIntent.SystemStatus
        }

        // 3. Camera Photo & Video
        if (matchesAny(
                lower, text,
                "record video", "start video", "take a video", "shoot video",
                "ভিডিও রেকর্ড", "ভিডিও কর", "ভিডিও তোল",
                "वीडियो रिकॉर्ड", "वीडियो बनाओ", "वीडियो शूट"
            )
        ) {
            return ActionIntent.CameraCaptureVideo
        }

        if (matchesAny(
                lower, text,
                "take photo", "take a photo", "take picture", "take a picture", "open camera", "click photo",
                "ছবি তোল", "ফটো তোল", "ক্যামেরা খোল", "ক্যামেরা চালু",
                "फोटो लो", "फोटो खींच", "कैमरा खोल"
            )
        ) {
            return ActionIntent.CameraCapturePhoto
        }

        // 4. Flashlight / Torch
        if (matchesAny(
                lower, text,
                "turn on flashlight", "flashlight on", "torch on",
                "টর্চ জ্বালা", "টর্চ চালু", "ফ্ল্যাশলাইট চালু", "লাইট জ্বালা",
                "टॉर्च चालू", "टॉर्च जला", "फ्लैशलाइट चालू"
            )
        ) {
            return ActionIntent.ToggleFlashlight(enable = true)
        }
        if (matchesAny(
                lower, text,
                "turn off flashlight", "flashlight off", "torch off",
                "টর্চ বন্ধ", "টর্চ নিভা", "ফ্ল্যাশলাইট বন্ধ", "লাইট বন্ধ",
                "टॉर्च बंद", "फ्लैशलाइट बंद"
            )
        ) {
            return ActionIntent.ToggleFlashlight(enable = false)
        }

        // 5. Volume
        if (matchesAny(lower, text, "volume up", "increase volume", "ভলিউম বাড়া", "আওয়াজ বাড়া", "वॉल्यूम बढ़ा", "आवाज़ बढ़ा")) {
            return ActionIntent.AdjustVolume("up")
        }
        if (matchesAny(lower, text, "volume down", "decrease volume", "ভলিউম কমা", "আওয়াজ কমা", "वॉल्यूम कम", "आवाज़ कम")) {
            return ActionIntent.AdjustVolume("down")
        }
        if (matchesAny(lower, text, "volume mute", "mute volume", "মিউট কর", "साउंड बंद", "म्यूट करो")) {
            return ActionIntent.AdjustVolume("mute")
        }

        // 6. YouTube Search & Play
        val ytQuery = extractYouTubeQuery(text, lower)
        if (ytQuery != null) {
            return if (ytQuery.isBlank()) {
                ActionIntent.OpenApp("YouTube", "com.google.android.youtube")
            } else {
                ActionIntent.YouTubeSearch(ytQuery)
            }
        }

        // 7. WhatsApp Message
        val waCmd = extractWhatsAppIntent(text)
        if (waCmd != null) return waCmd

        // 8. Send SMS
        val smsCmd = extractSendSmsIntent(text)
        if (smsCmd != null) return smsCmd

        // 9. Phone Call
        val callTarget = extractCallTarget(text)
        if (callTarget != null) {
            return ActionIntent.CallPhone(target = callTarget)
        }

        // 10. Weather & News
        if (matchesAny(lower, text, "weather", "আবহাওয়া", "তাপমাত্রা", "मौसम", "तापमान")) {
            val city = Regex("""(?:weather in|weather of|in)\s+([A-Za-z\s]+)""", RegexOption.IGNORE_CASE)
                .find(text)?.groupValues?.getOrNull(1)?.trim().orEmpty()
            return ActionIntent.WeatherQuery(city = city)
        }
        if (matchesAny(lower, text, "latest news", "today's news", "news headlines", "আজকের খবর", "তাজা খবর", "ताज़ा खबरें", "आज की खबर")) {
            return ActionIntent.NewsQuery()
        }

        // 11. Reminders
        val reminder = extractReminder(text)
        if (reminder != null) return reminder

        // 12. Forget Memory Fact
        val forgetRegex = Regex("""^(?:forget|ভুলে যাও|भूल जाओ)\s+(.+)$""", RegexOption.IGNORE_CASE)
        forgetRegex.find(text)?.let {
            return ActionIntent.ForgetFact(it.groupValues[1].trim())
        }

        // 13. MacroDroid Trigger
        val macroRegex = Regex("""^(?:run macro|trigger macro|macrodroid|ম্যাক্রো চালাও)\s+(.+)$""", RegexOption.IGNORE_CASE)
        macroRegex.find(text)?.let {
            return ActionIntent.TriggerMacroDroid(it.groupValues[1].trim())
        }

        // 14. System Settings
        if (matchesAny(lower, text, "wifi settings", "open wifi", "ওয়াইফাই সেটিং", "वाईफाई सेटिंग")) {
            return ActionIntent.OpenSystemSetting("wifi")
        }
        if (matchesAny(lower, text, "bluetooth settings", "open bluetooth", "ব্লুটুথ সেটিং", "ब्लूटूथ सेटिंग")) {
            return ActionIntent.OpenSystemSetting("bluetooth")
        }

        // 15. Open Apps (YouTube, WhatsApp, Facebook, Chrome, Settings, or generic app)
        val openAppRegex = Regex(
            """^(?:open|launch|start)\s+([A-Za-z0-9\s.+_-]{2,30})$""",
            RegexOption.IGNORE_CASE
        )
        openAppRegex.find(text)?.let { m ->
            val app = m.groupValues[1].trim()
            if (app.isNotBlank()) return ActionIntent.OpenApp(app)
        }
        val bnHiOpenRegex = Regex("""^(.+?)\s+(?:খোলো|খোল|চালু করো|ওপেন করো|खोलो|खोलें|चालू करो)$""")
        bnHiOpenRegex.find(text)?.let { m ->
            val app = m.groupValues[1].trim()
            if (app.length in 2..30) return ActionIntent.OpenApp(app)
        }

        // 16. Explicit Web Search
        val searchRegex = Regex(
            """^(?:search|google|ওয়েবে সার্চ করো|সার্চ করো|गूगल करो|सर्च करो)\s+(.+)$""",
            RegexOption.IGNORE_CASE
        )
        searchRegex.find(text)?.let { m ->
            return ActionIntent.WebSearch(m.groupValues[1].trim())
        }

        return null
    }

    private fun extractYouTubeQuery(text: String, lower: String): String? {
        if (lower == "open youtube" || text == "ইউটিউব খোলো" || text == "यूट्यूब खोलो") {
            return ""
        }
        val patterns = listOf(
            Regex("""(?:search|play|watch)\s+(.+?)\s+(?:on|in)\s+youtube""", RegexOption.IGNORE_CASE),
            Regex("""youtube\s+(?:search|play)\s+(.+)""", RegexOption.IGNORE_CASE),
            Regex("""(?:ইউটিউবে|ইউটিউব\s+থেকে)\s+(.+?)\s*(?:চালাও|সার্চ করো|খোলো|দেখাও)?$"""),
            Regex("""(?:यूट्यूब पर|यूट्यूब में)\s+(.+?)\s*(?:चलाओ|खोजो|सर्च करो|दिखाओ)?$""")
        )
        for (p in patterns) {
            val match = p.find(text)
            if (match != null) {
                return match.groupValues[1].trim()
            }
        }
        return null
    }

    private fun extractCallTarget(text: String): String? {
        val enCall = Regex("""^(?:please\s+)?(?:call|dial|phone)\s+(.+)$""", RegexOption.IGNORE_CASE).find(text)
        if (enCall != null) return enCall.groupValues[1].trim()

        val bnCall = Regex("""^(.+?)(?:-কে|\s+কে|কে)\s+(?:কল করো|ফোন করো|কল দাও|ফোন দাও)$""").find(text)
            ?: Regex("""^(.+?)\s+(?:কল করো|ফোন করো|কল দাও|ফোন দাও)$""").find(text)
        if (bnCall != null) return bnCall.groupValues[1].trim()

        val hiCall = Regex("""^(.+?)\s+(?:को|से)\s+(?:कॉल करो|फ़ोन करो|फोन करो|कॉल लगाओ)$""").find(text)
        if (hiCall != null) return hiCall.groupValues[1].trim()

        return null
    }

    private fun extractWhatsAppIntent(text: String): ActionIntent.SendWhatsApp? {
        val enWa = Regex(
            """^(?:send\s+)?whatsapp\s+(?:message\s+)?(?:to\s+)?([^\s:]+)\s+(?:saying\s+|that\s+|:?\s*)(.+)$""",
            RegexOption.IGNORE_CASE
        ).find(text)
        if (enWa != null) {
            return ActionIntent.SendWhatsApp(
                recipient = enWa.groupValues[1].trim(),
                message = enWa.groupValues[2].trim()
            )
        }
        val bnWa = (Regex("""^(.+?)(?:-কে|\s+কে|কে)\s+(?:হোয়াটসঅ্যাপে|হোয়াটসঅ্যাপে|whatsapp-এ|whatsapp এ)\s+(?:মেসেজ পাঠাও|পাঠাও|লেখো)\s+(.+)$""", RegexOption.IGNORE_CASE).find(text)
            ?: Regex("""^(.+?)\s+(?:হোয়াটসঅ্যাপে|হোয়াটসঅ্যাপে|whatsapp-এ|whatsapp এ)\s+(?:মেসেজ পাঠাও|পাঠাও|লেখো)\s+(.+)$""", RegexOption.IGNORE_CASE).find(text))
        if (bnWa != null) {
            return ActionIntent.SendWhatsApp(
                recipient = bnWa.groupValues[1].trim(),
                message = bnWa.groupValues[2].trim()
            )
        }
        val hiWa = Regex("""^(.+?)\s+को\s+(?:व्हाट्सएप|whatsapp)\s+(?:पर\s+)?(?:मैसेज\s+)?(?:भेजो|लिखो)\s+(.+)$""", RegexOption.IGNORE_CASE).find(text)
        if (hiWa != null) {
            return ActionIntent.SendWhatsApp(
                recipient = hiWa.groupValues[1].trim(),
                message = hiWa.groupValues[2].trim()
            )
        }
        return null
    }

    private fun extractSendSmsIntent(text: String): ActionIntent.SendSms? {
        val enSms = Regex(
            """^(?:send\s+)?sms\s+(?:to\s+)?([^\s:]+)\s+(?:saying\s+|that\s+|:?\s*)(.+)$""",
            RegexOption.IGNORE_CASE
        ).find(text)
        if (enSms != null) {
            return ActionIntent.SendSms(
                recipient = enSms.groupValues[1].trim(),
                message = enSms.groupValues[2].trim()
            )
        }
        val bnSms = (Regex("""^(.+?)(?:-কে|\s+কে|কে)\s+(?:SMS|এসএমএস)\s+(?:পাঠাও|করো)\s+(.+)$""", RegexOption.IGNORE_CASE).find(text)
            ?: Regex("""^(.+?)\s+(?:SMS|এসএমএস)\s+(?:পাঠাও|করো)\s+(.+)$""", RegexOption.IGNORE_CASE).find(text))
        if (bnSms != null) {
            return ActionIntent.SendSms(
                recipient = bnSms.groupValues[1].trim(),
                message = bnSms.groupValues[2].trim()
            )
        }
        val hiSms = Regex("""^(.+?)\s+को\s+(?:SMS|एसएमएस)\s+(?:भेजो|करो)\s+(.+)$""", RegexOption.IGNORE_CASE).find(text)
        if (hiSms != null) {
            return ActionIntent.SendSms(
                recipient = hiSms.groupValues[1].trim(),
                message = hiSms.groupValues[2].trim()
            )
        }
        return null
    }

    private fun extractReminder(text: String): ActionIntent.SetReminder? {
        val normalized = normalizeIndicDigits(text)
        val enRem = Regex(
            """remind me in\s+(\d+)\s+(?:min|mins|minute|minutes)\s+(?:to\s+)?(.+)$""",
            RegexOption.IGNORE_CASE
        ).find(normalized)
        if (enRem != null) {
            val mins = enRem.groupValues[1].toIntOrNull() ?: 5
            return ActionIntent.SetReminder(enRem.groupValues[2].trim(), mins)
        }
        val bnRem = Regex("""(\d+)\s+(?:মিনিট পর|মিনিট)\s+(.+?)\s*(?:মনে করিয়ে দিও|রিমাইন্ডার দাও)$""").find(normalized)
        if (bnRem != null) {
            val mins = bnRem.groupValues[1].toIntOrNull() ?: 5
            return ActionIntent.SetReminder(bnRem.groupValues[2].trim(), mins)
        }
        val hiRem = Regex("""(\d+)\s+(?:मिनट में|मिनट)\s+(.+?)\s*(?:याद दिलाना|याद दिलाओ|रिमाइंडर लगाओ)$""").find(normalized)
        if (hiRem != null) {
            val mins = hiRem.groupValues[1].toIntOrNull() ?: 5
            return ActionIntent.SetReminder(hiRem.groupValues[2].trim(), mins)
        }
        return null
    }

    private fun normalizeIndicDigits(input: String): String = buildString(input.length) {
        for (ch in input) {
            when (ch.code) {
                in 0x09E6..0x09EF -> append(('0'.code + (ch.code - 0x09E6)).toChar())
                in 0x0966..0x096F -> append(('0'.code + (ch.code - 0x0966)).toChar())
                else -> append(ch)
            }
        }
    }

    /**
     * Parses spoken reply + optional ```action { ... } ``` block returned by LLM.
     */
    fun parseLlmEnvelope(rawReply: String): Pair<String, ActionIntent?> {
        val blockRegex = Regex("""```action\s*(\{[\s\S]*?\})\s*```""")
        val match = blockRegex.find(rawReply) ?: return rawReply.trim() to null
        val spoken = rawReply.replace(match.value, "").trim()
        val intent = parseActionJson(match.groupValues[1])
        return spoken to intent
    }

    fun parseActionJson(jsonStr: String): ActionIntent? {
        return try {
            val obj = json.parseToJsonElement(jsonStr).jsonObject
            val type = obj["type"]?.jsonPrimitive?.content?.uppercase(Locale.ROOT) ?: return null
            fun str(key: String): String = obj[key]?.jsonPrimitive?.content?.trim().orEmpty()

            when (type) {
                "CALL" -> ActionIntent.CallPhone(target = str("target").ifBlank { str("number") })
                "SMS" -> ActionIntent.SendSms(
                    recipient = str("recipient").ifBlank { str("number") },
                    message = str("message")
                )
                "READ_SMS" -> ActionIntent.ReadSmsAndNotifications(filter = str("filter").ifBlank { "all" })
                "WHATSAPP" -> ActionIntent.SendWhatsApp(
                    recipient = str("recipient").ifBlank { str("number") }.ifBlank { null },
                    message = str("message")
                )
                "OPEN_APP" -> ActionIntent.OpenApp(
                    appName = str("app"),
                    packageName = str("package").ifBlank { null }
                )
                "YOUTUBE" -> ActionIntent.YouTubeSearch(query = str("query"))
                "CAMERA_PHOTO" -> ActionIntent.CameraCapturePhoto
                "CAMERA_VIDEO" -> ActionIntent.CameraCaptureVideo
                "FLASHLIGHT" -> ActionIntent.ToggleFlashlight(obj["enable"]?.jsonPrimitive?.booleanOrNull)
                "VOLUME" -> ActionIntent.AdjustVolume(
                    direction = str("direction").ifBlank { "up" },
                    percent = obj["percent"]?.jsonPrimitive?.intOrNull
                )
                "SETTING" -> ActionIntent.OpenSystemSetting(str("setting").ifBlank { "settings" })
                "WEB_SEARCH" -> ActionIntent.WebSearch(str("query"))
                "WEB_ANSWER" -> ActionIntent.WebAnswer(str("query"))
                "WEATHER" -> ActionIntent.WeatherQuery(str("city"))
                "NEWS" -> ActionIntent.NewsQuery(str("topic"))
                "REMINDER" -> ActionIntent.SetReminder(
                    title = str("title").ifBlank { "Reminder" },
                    delayMinutes = obj["minutes"]?.jsonPrimitive?.intOrNull ?: 5
                )
                "SYSTEM_STATUS" -> ActionIntent.SystemStatus
                "BRIEFING" -> ActionIntent.DailyBriefing
                "MACRODROID" -> ActionIntent.TriggerMacroDroid(str("macro"), str("payload"))
                else -> null
            }
        } catch (_: Exception) {
            null
        }
    }

    fun systemPrompt(language: AssistantLanguage, memoryContext: String): String {
        val langHint = when (language.resolvedUiLanguage()) {
            AssistantLanguage.BENGALI -> "Respond primarily in natural Bengali (বাংলা) unless the user clearly speaks Hindi or English."
            AssistantLanguage.HINDI -> "Respond primarily in natural Hindi (हिन्दी) unless the user clearly speaks Bengali or English."
            else -> "Respond in natural English unless the user speaks Bengali or Hindi."
        }
        return buildString {
            appendLine("You are ULTRON, an advanced, crisp, intelligent, and loyal Android AI voice assistant.")
            appendLine("Always match the user's language (Bengali, Hindi, English, or natural mixed phrasing). $langHint")
            appendLine("Keep voice answers concise (1-4 sentences) and free of heavy markdown unless coding/technical output is requested.")
            if (memoryContext.isNotBlank()) {
                appendLine()
                appendLine(memoryContext)
            }
            appendLine()
            appendLine("When the user requests a device or web action, write a short natural response and append ONE JSON block at the end enclosed in ```action ... ```:")
            appendLine("""- Call: {"type":"CALL","target":"<name or number>"}""")
            appendLine("""- Send SMS: {"type":"SMS","recipient":"<name or number>","message":"<text>"}""")
            appendLine("""- Read SMS/Alerts: {"type":"READ_SMS","filter":"all"}""")
            appendLine("""- WhatsApp: {"type":"WHATSAPP","recipient":"<name or number>","message":"<text>"}""")
            appendLine("""- YouTube Search: {"type":"YOUTUBE","query":"<search query>"}""")
            appendLine("""- Open App: {"type":"OPEN_APP","app":"<app name>"}""")
            appendLine("""- Camera Photo / Video: {"type":"CAMERA_PHOTO"} or {"type":"CAMERA_VIDEO"}""")
            appendLine("""- Flashlight: {"type":"FLASHLIGHT","enable":true}""")
            appendLine("""- Volume / Setting: {"type":"VOLUME","direction":"up|down|mute|max"} or {"type":"SETTING","setting":"wifi|bluetooth|settings"}""")
            appendLine("""- Reminder: {"type":"REMINDER","title":"<title>","minutes":10}""")
            appendLine("""- System Status / Briefing: {"type":"SYSTEM_STATUS"} or {"type":"BRIEFING"}""")
            appendLine("""- Live Web Search / Weather / News: {"type":"WEB_SEARCH","query":"<q>"} or {"type":"WEATHER","city":"<city>"} or {"type":"NEWS"}""")
            appendLine("""- MacroDroid Hook: {"type":"MACRODROID","macro":"<macro name>"}""")
        }.trim()
    }

    private fun matchesAny(lower: String, raw: String, vararg tokens: String): Boolean =
        tokens.any { lower.contains(it) || raw.contains(it) }
}
