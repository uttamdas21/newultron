package com.ultron.assistant.ai

import com.ultron.assistant.device.DeviceController
import com.ultron.assistant.device.UltronNotificationListener
import com.ultron.assistant.memory.ApiSettingsSnapshot
import com.ultron.assistant.memory.FactExtractor
import com.ultron.assistant.memory.MemoryStore
import com.ultron.assistant.model.ActionIntent
import com.ultron.assistant.model.AssistantLanguage
import com.ultron.assistant.model.ChatMessage
import com.ultron.assistant.model.LLMProvider
import com.ultron.assistant.model.MemoryFact
import com.ultron.assistant.model.PendingConfirmation
import com.ultron.assistant.model.UltronRoutine
import com.ultron.assistant.voice.LanguageDetector
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class BrainTurnOutcome(
    val replyText: String,
    val detectedLanguage: AssistantLanguage,
    val actionLabel: String? = null,
    val latencyMs: Long = 0L,
    val pendingConfirmation: PendingConfirmation? = null
)

/**
 * Hybrid deterministic + LLM brain adapted from JARVIS BrainRouter & AssistantOrchestrator.
 */
class UltronBrain(
    private val memoryStore: MemoryStore,
    private val deviceController: DeviceController,
    private val webSearchHandler: WebSearchHandler = WebSearchHandler(),
    private val llmClient: CloudLlmClient = CloudLlmClient()
) {

    suspend fun handleInput(
        userText: String,
        selectedLanguage: AssistantLanguage,
        provider: LLMProvider,
        apiSettings: ApiSettingsSnapshot,
        history: List<ChatMessage>,
        confirmBeforeCallSms: Boolean
    ): BrainTurnOutcome {
        val startMs = System.currentTimeMillis()
        val detectedLang = LanguageDetector.detect(userText, fallback = selectedLanguage)
        val responseLang = if (selectedLanguage == AssistantLanguage.AUTO) detectedLang else selectedLanguage

        // 1. Automatic privacy-safe fact memory extraction
        val extractedFacts = FactExtractor.extractFacts(userText)
        if (extractedFacts.isNotEmpty()) {
            extractedFacts.forEach { memoryStore.upsertFact(it) }
            val userExplicitRemember = userText.lowercase(Locale.ROOT).let {
                it.startsWith("remember") || userText.startsWith("মনে রেখো") ||
                    userText.startsWith("সেভ করো") || userText.startsWith("याद रखो")
            }
            if (userExplicitRemember) {
                return BrainTurnOutcome(
                    replyText = localizedMemorySaved(extractedFacts.first(), responseLang),
                    detectedLanguage = responseLang,
                    actionLabel = "Memory Saved",
                    latencyMs = System.currentTimeMillis() - startMs
                )
            }
        }

        // 2. Routine trigger check
        val matchedRoutine = RoutineEngine.matchRoutine(userText, memoryStore.routines.value)
        if (matchedRoutine != null) {
            return executeRoutine(matchedRoutine, responseLang, startMs)
        }

        // 3. Deterministic zero-latency intent parser
        val quickIntent = RuleBasedIntentParser.parseQuickCommand(userText)
        if (quickIntent != null) {
            return executeOrConfirmIntent(
                intent = quickIntent,
                spokenPrefix = null,
                language = responseLang,
                confirmBeforeCallSms = confirmBeforeCallSms,
                startMs = startMs
            )
        }

        // 4. Route to Cloud LLM (Groq -> Gemini -> Custom OpenAI failover)
        val memoryContext = memoryStore.buildMemoryContextPrompt()
        val sysPrompt = RuleBasedIntentParser.systemPrompt(responseLang, memoryContext)
        val llmResult = llmClient.generate(
            prompt = userText,
            history = history,
            systemPrompt = sysPrompt,
            preferredProvider = provider,
            settings = apiSettings
        )

        llmResult.onSuccess { llmResp ->
            val (cleanSpeech, parsedAction) = RuleBasedIntentParser.parseLlmEnvelope(llmResp.text)
            if (parsedAction != null) {
                return executeOrConfirmIntent(
                    intent = parsedAction,
                    spokenPrefix = cleanSpeech.takeIf { it.isNotBlank() },
                    language = responseLang,
                    confirmBeforeCallSms = confirmBeforeCallSms,
                    startMs = startMs
                )
            }
            return BrainTurnOutcome(
                replyText = cleanSpeech.ifBlank { llmResp.text },
                detectedLanguage = LanguageDetector.detect(cleanSpeech, responseLang),
                actionLabel = llmResp.providerUsed.name,
                latencyMs = llmResp.latencyMs
            )
        }

        // 5. Keyless / Offline smart fallback (Wikipedia + DuckDuckGo Instant Answer)
        val telemetry = deviceController.telemetryProvider.capture()
        if (telemetry.isOnline) {
            val instant = webSearchHandler.fetchInstantAnswer(userText, responseLang)
            if (instant.isNotBlank()) {
                return BrainTurnOutcome(
                    replyText = instant,
                    detectedLanguage = LanguageDetector.detect(instant, responseLang),
                    actionLabel = "Web Knowledge",
                    latencyMs = System.currentTimeMillis() - startMs
                )
            }
        }

        val err = llmResult.exceptionOrNull()?.message.orEmpty()
        val fallbackReply = if (err == "NO_API_KEY") {
            when (responseLang.resolvedUiLanguage()) {
                AssistantLanguage.BENGALI ->
                    "সাধারণ চ্যাটের জন্য 'আরও -> AI ইঞ্জিন ও API কী' সেটিংসে ফ্রি Groq বা Gemini API কী যোগ করুন। ফোন কল, SMS, হোয়াটসঅ্যাপ, ইউটিউব, ক্যামেরা ও টর্চ কমান্ড এখনই কাজ করবে।"
                AssistantLanguage.HINDI ->
                    "सामान्य बातचीत के लिए 'अधिक -> AI इंजन और API कुंजी' में अपना मुफ्त Groq या Gemini API की जोड़ें। कॉल, SMS, व्हाट्सएप, यूट्यूब, कैमरा और टॉर्च कमांड अभी भी काम करेंगे।"
                else ->
                    "Add a free Groq or Gemini API key in More -> AI Models & API Keys for full AI conversation. Phone calls, SMS, WhatsApp, YouTube, Camera, and device commands already work immediately."
            }
        } else {
            when (responseLang.resolvedUiLanguage()) {
                AssistantLanguage.BENGALI -> "AI সার্ভারে সংযোগ করতে সমস্যা হয়েছে ($err)। দয়া করে নেটওয়ার্ক বা API কী পরীক্ষা করুন।"
                AssistantLanguage.HINDI -> "AI सर्वर से जुड़ने में समस्या आई ($err)। कृपया नेटवर्क या API कुंजी जांचें।"
                else -> "Unable to reach AI provider ($err). Please verify your network or API key."
            }
        }

        return BrainTurnOutcome(
            replyText = fallbackReply,
            detectedLanguage = responseLang,
            latencyMs = System.currentTimeMillis() - startMs
        )
    }

    suspend fun executeConfirmedIntent(
        intent: ActionIntent,
        language: AssistantLanguage
    ): BrainTurnOutcome {
        val start = System.currentTimeMillis()
        return executeOrConfirmIntent(
            intent = intent,
            spokenPrefix = null,
            language = language,
            confirmBeforeCallSms = false,
            startMs = start
        )
    }

    suspend fun executeRoutine(
        routine: UltronRoutine,
        language: AssistantLanguage,
        startMs: Long = System.currentTimeMillis()
    ): BrainTurnOutcome {
        val stepResults = mutableListOf<String>()
        for (step in routine.steps) {
            val intent = RuleBasedIntentParser.parseQuickCommand(step)
            if (intent != null) {
                val res = executeOrConfirmIntent(
                    intent = intent,
                    spokenPrefix = null,
                    language = language,
                    confirmBeforeCallSms = false,
                    startMs = startMs
                )
                stepResults += res.replyText
            }
        }
        val summary = if (stepResults.isNotEmpty()) {
            stepResults.joinToString("\n")
        } else {
            when (language.resolvedUiLanguage()) {
                AssistantLanguage.BENGALI -> "${routine.name} রুটিন সম্পন্ন হয়েছে।"
                AssistantLanguage.HINDI -> "${routine.name} रूटीन पूरा हुआ।"
                else -> "Routine ${routine.name} completed."
            }
        }
        return BrainTurnOutcome(
            replyText = summary,
            detectedLanguage = language,
            actionLabel = "Routine",
            latencyMs = System.currentTimeMillis() - startMs
        )
    }

    private suspend fun executeOrConfirmIntent(
        intent: ActionIntent,
        spokenPrefix: String?,
        language: AssistantLanguage,
        confirmBeforeCallSms: Boolean,
        startMs: Long
    ): BrainTurnOutcome {
        // Safety confirmation gate for direct Call / SMS
        if (confirmBeforeCallSms && (intent is ActionIntent.CallPhone || intent is ActionIntent.SendSms)) {
            val confirmation = buildConfirmation(intent, language)
            val promptSpeech = confirmation.description
            return BrainTurnOutcome(
                replyText = promptSpeech,
                detectedLanguage = language,
                actionLabel = "Confirm Required",
                latencyMs = System.currentTimeMillis() - startMs,
                pendingConfirmation = confirmation
            )
        }

        val reply = when (intent) {
            is ActionIntent.WeatherQuery -> {
                val city = intent.city.ifBlank { memoryStore.getHomeCity() ?: "Kolkata" }
                webSearchHandler.fetchWeather(city, language)
            }

            is ActionIntent.NewsQuery -> {
                val headlines = webSearchHandler.fetchTopHeadlines(language, limit = 4)
                if (headlines.isEmpty()) {
                    when (language.resolvedUiLanguage()) {
                        AssistantLanguage.BENGALI -> "এই মুহূর্তে তাজা খবর লোড করা যায়নি।"
                        AssistantLanguage.HINDI -> "इस समय ताज़ा खबरें लोड नहीं हो सकीं।"
                        else -> "Unable to load news headlines right now."
                    }
                } else {
                    headlines.mapIndexed { idx, title -> "${idx + 1}. $title" }.joinToString("\n")
                }
            }

            is ActionIntent.WebAnswer -> {
                val ans = webSearchHandler.fetchInstantAnswer(intent.query, language)
                if (ans.isNotBlank()) ans else {
                    deviceController.executeAction(ActionIntent.WebSearch(intent.query), language)
                        .getOrElse { it.localizedMessage ?: "Search opened" }
                }
            }

            is ActionIntent.DailyBriefing -> buildDailyBriefing(language)

            is ActionIntent.ForgetFact -> {
                val removed = memoryStore.forgetFactMatching(intent.query)
                when (language.resolvedUiLanguage()) {
                    AssistantLanguage.BENGALI ->
                        if (removed > 0) "মেমোরি থেকে মুছে ফেলা হয়েছে।" else "এই সংক্রান্ত কোনো মেমোরি পাওয়া যায়নি।"
                    AssistantLanguage.HINDI ->
                        if (removed > 0) "मेमोरी से हटा दिया गया है।" else "इससे जुड़ी कोई मेमोरी नहीं मिली।"
                    else ->
                        if (removed > 0) "Removed from memory." else "No matching memory found."
                }
            }

            is ActionIntent.RememberFact -> {
                memoryStore.upsertFact(MemoryFact(key = intent.key, value = intent.value))
                localizedMemorySaved(MemoryFact(key = intent.key, value = intent.value), language)
            }

            else -> {
                val exec = deviceController.executeAction(intent, language)
                exec.getOrElse { err -> err.localizedMessage ?: "Action failed" }
            }
        }

        val combined = if (!spokenPrefix.isNullOrBlank() && !reply.contains(spokenPrefix)) {
            "$spokenPrefix $reply".trim()
        } else {
            reply
        }

        return BrainTurnOutcome(
            replyText = combined,
            detectedLanguage = language,
            actionLabel = intent::class.simpleName,
            latencyMs = System.currentTimeMillis() - startMs
        )
    }

    private suspend fun buildDailyBriefing(language: AssistantLanguage): String {
        val snap = deviceController.telemetryProvider.capture()
        val timeStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        val city = memoryStore.getHomeCity() ?: "Kolkata"
        val weather = if (snap.isOnline) webSearchHandler.fetchWeather(city, language) else ""
        val notifCount = UltronNotificationListener.alerts.value.size
        val userName = memoryStore.getUserName()

        return buildString {
            when (language.resolvedUiLanguage()) {
                AssistantLanguage.BENGALI -> {
                    append("এখন সময় $timeStr${if (userName != null) ", $userName" else ""}। ")
                    append("ব্যাটারি ${snap.batteryPercent}% এবং RAM ${snap.ramUsedPercent}% ব্যবহৃত। ")
                    append("অপঠিত নোটিফিকেশন $notifCount টি। ")
                    if (weather.isNotBlank()) append(weather)
                }
                AssistantLanguage.HINDI -> {
                    append("अभी समय $timeStr है${if (userName != null) ", $userName" else ""}। ")
                    append("बैटरी ${snap.batteryPercent}% और मेमोरी उपयोग ${snap.ramUsedPercent}% है। ")
                    append("$notifCount सक्रिय नोटिफिकेशन हैं। ")
                    if (weather.isNotBlank()) append(weather)
                }
                else -> {
                    append("Current time is $timeStr${if (userName != null) ", $userName" else ""}. ")
                    append("Battery is at ${snap.batteryPercent}% and memory usage is ${snap.ramUsedPercent}%. ")
                    append("You have $notifCount active notifications. ")
                    if (weather.isNotBlank()) append(weather)
                }
            }
        }.trim()
    }

    private fun buildConfirmation(intent: ActionIntent, language: AssistantLanguage): PendingConfirmation {
        return when (intent) {
            is ActionIntent.CallPhone -> {
                val resolved = deviceController.callAndContacts.resolvePhoneOrContact(intent.target)
                val label = resolved?.let { "${it.displayName} (${it.phoneNumber})" } ?: intent.target
                val enriched = intent.copy(
                    resolvedNumber = resolved?.phoneNumber,
                    resolvedName = resolved?.displayName
                )
                val title = when (language.resolvedUiLanguage()) {
                    AssistantLanguage.BENGALI -> "কল নিশ্চিত করুন"
                    AssistantLanguage.HINDI -> "कॉल की पुष्टि करें"
                    else -> "Confirm Phone Call"
                }
                val desc = when (language.resolvedUiLanguage()) {
                    AssistantLanguage.BENGALI -> "আপনি কি $label-এ ফোন কল করতে চান?"
                    AssistantLanguage.HINDI -> "क्या आप $label को कॉल करना चाहते हैं?"
                    else -> "Place a phone call to $label?"
                }
                PendingConfirmation(title = title, description = desc, intent = enriched, language = language)
            }

            is ActionIntent.SendSms -> {
                val resolved = deviceController.callAndContacts.resolvePhoneOrContact(intent.recipient)
                val label = resolved?.let { "${it.displayName} (${it.phoneNumber})" } ?: intent.recipient
                val enriched = intent.copy(resolvedNumber = resolved?.phoneNumber)
                val title = when (language.resolvedUiLanguage()) {
                    AssistantLanguage.BENGALI -> "SMS পাঠানো নিশ্চিত করুন"
                    AssistantLanguage.HINDI -> "SMS भेजने की पुष्टि करें"
                    else -> "Confirm Send SMS"
                }
                val desc = when (language.resolvedUiLanguage()) {
                    AssistantLanguage.BENGALI -> "$label-এ SMS পাঠাব: \"${intent.message}\"?"
                    AssistantLanguage.HINDI -> "$label को SMS भेजें: \"${intent.message}\"?"
                    else -> "Send SMS to $label: \"${intent.message}\"?"
                }
                PendingConfirmation(title = title, description = desc, intent = enriched, language = language)
            }

            else -> PendingConfirmation(
                title = "Confirm Action",
                description = "Execute action?",
                intent = intent,
                language = language
            )
        }
    }

    private fun localizedMemorySaved(fact: MemoryFact, language: AssistantLanguage): String =
        when (language.resolvedUiLanguage()) {
            AssistantLanguage.BENGALI -> "মনে রেখেছি: ${fact.value}।"
            AssistantLanguage.HINDI -> "याद रख लिया: ${fact.value}।"
            else -> "Remembered: ${fact.key} = ${fact.value}."
        }
}
