package com.ultron.assistant.di

import android.content.Context
import com.ultron.assistant.ai.SkillCatalogRepository
import com.ultron.assistant.ai.UltronBrain
import com.ultron.assistant.ai.WebSearchHandler
import com.ultron.assistant.device.DeviceController
import com.ultron.assistant.device.UltronNotificationListener
import com.ultron.assistant.memory.MemoryStore
import com.ultron.assistant.memory.SecureConfigStore
import com.ultron.assistant.model.AssistantLanguage
import com.ultron.assistant.model.ChatMessage
import com.ultron.assistant.model.CorePhase
import com.ultron.assistant.model.MessageSender
import com.ultron.assistant.model.PendingConfirmation
import com.ultron.assistant.model.UltronRoutine
import com.ultron.assistant.voice.MultilingualSttEngine
import com.ultron.assistant.voice.MultilingualTtsEngine
import com.ultron.assistant.voice.UltronVoiceService
import com.ultron.assistant.voice.WakeWordMatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Dependency container coordinating Ultron's voice, AI, device, and memory modules.
 */
class UltronContainer(private val appContext: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    val configStore = SecureConfigStore(appContext)
    val memoryStore = MemoryStore(appContext)
    val skillCatalog = SkillCatalogRepository(appContext)
    val deviceController = DeviceController(appContext)
    val webSearchHandler = WebSearchHandler()
    val brain = UltronBrain(memoryStore, deviceController, webSearchHandler)
    val sttEngine = MultilingualSttEngine(appContext)
    val ttsEngine = MultilingualTtsEngine(appContext)

    private val _phase = MutableStateFlow(CorePhase.IDLE)
    val phase: StateFlow<CorePhase> = _phase.asStateFlow()

    private val _statusMessage = MutableStateFlow("")
    val statusMessage: StateFlow<String> = _statusMessage.asStateFlow()

    private val _lastResponse = MutableStateFlow("")
    val lastResponse: StateFlow<String> = _lastResponse.asStateFlow()

    private val _lastDetectedLang = MutableStateFlow(AssistantLanguage.BENGALI)
    val lastDetectedLang: StateFlow<AssistantLanguage> = _lastDetectedLang.asStateFlow()

    private val _pendingConfirmation = MutableStateFlow<PendingConfirmation?>(null)
    val pendingConfirmation: StateFlow<PendingConfirmation?> = _pendingConfirmation.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    val notificationAlerts = UltronNotificationListener.alerts

    @Volatile
    private var wakeArmedUntilMs: Long = 0L

    init {
        scope.launch {
            memoryStore.initialize()
        }
        wireVoiceCallbacks()
    }

    private fun wireVoiceCallbacks() {
        sttEngine.onFinalTranscript = { transcript, detectedLang ->
            scope.launch {
                val liveMode = configStore.liveModeEnabled.first()
                val wakeRequired = configStore.wakeWordRequired.first()
                val handsFreeNoWake = configStore.handsFreeNoWakeWord.first()
                val now = System.currentTimeMillis()

                val wake = WakeWordMatcher.match(transcript)
                val isArmed = now <= wakeArmedUntilMs
                val shouldAcceptWithoutWake = !liveMode || !wakeRequired || handsFreeNoWake || isArmed

                if (wake.detected) {
                    if (wake.remainderCommand.isBlank()) {
                        wakeArmedUntilMs = now + 15_000L
                        val ack = when (detectedLang.resolvedUiLanguage()) {
                            AssistantLanguage.BENGALI -> "হ্যাঁ স্যার, শুনছি।"
                            AssistantLanguage.HINDI -> "जी सर, सुन रहा हूँ।"
                            else -> "Yes sir, listening."
                        }
                        speakReply(ack, detectedLang)
                    } else {
                        wakeArmedUntilMs = 0L
                        processUserCommand(wake.remainderCommand, shouldSpeak = true)
                    }
                } else if (shouldAcceptWithoutWake) {
                    wakeArmedUntilMs = 0L
                    processUserCommand(transcript, shouldSpeak = true)
                }
            }
        }

        sttEngine.onErrorEvent = { err ->
            _errorMessage.value = err
            _phase.value = CorePhase.IDLE
        }

        ttsEngine.onSpeakStart = {
            _phase.value = CorePhase.SPEAKING
            sttEngine.pauseForSpeech()
        }

        ttsEngine.onSpeakDone = {
            scope.launch {
                val live = configStore.liveModeEnabled.first()
                _phase.value = if (live) CorePhase.LISTENING else CorePhase.IDLE
                sttEngine.resumeAfterSpeechIfContinuous()
            }
        }
    }

    fun startSingleVoiceTurn() {
        scope.launch {
            val lang = configStore.selectedLanguage.first()
            _errorMessage.value = null
            _phase.value = CorePhase.LISTENING
            sttEngine.startListening(lang, continuous = false)
        }
    }

    fun startLiveListening(useForegroundService: Boolean = true) {
        scope.launch {
            val lang = configStore.selectedLanguage.first()
            _errorMessage.value = null
            _phase.value = CorePhase.LISTENING
            if (useForegroundService) {
                UltronVoiceService.startSafely(appContext)
            }
            sttEngine.startListening(lang, continuous = true)
        }
    }

    fun stopVoiceListening() {
        sttEngine.stopListening()
        ttsEngine.stop()
        UltronVoiceService.stopSafely(appContext)
        _phase.value = CorePhase.IDLE
    }

    fun processUserCommand(rawText: String, shouldSpeak: Boolean = true) {
        val trimmed = rawText.trim()
        if (trimmed.isBlank()) return

        sttEngine.pauseForSpeech()
        _phase.value = CorePhase.THINKING
        _errorMessage.value = null

        scope.launch {
            val selectedLang = configStore.selectedLanguage.first()
            val provider = configStore.activeProvider.first()
            val confirmCallSms = configStore.confirmBeforeCallSms.first()
            val apiSettings = configStore.currentApiSettings()

            val userMsg = ChatMessage(
                sender = MessageSender.USER,
                text = trimmed,
                detectedLanguage = selectedLang
            )
            memoryStore.appendMessage(userMsg)

            val outcome = brain.handleInput(
                userText = trimmed,
                selectedLanguage = selectedLang,
                provider = provider,
                apiSettings = apiSettings,
                history = memoryStore.messages.value,
                confirmBeforeCallSms = confirmCallSms
            )

            _lastDetectedLang.value = outcome.detectedLanguage
            _lastResponse.value = outcome.replyText
            _statusMessage.value = outcome.replyText

            val replyMsg = ChatMessage(
                sender = MessageSender.ULTRON,
                text = outcome.replyText,
                detectedLanguage = outcome.detectedLanguage,
                actionLabel = outcome.actionLabel,
                latencyMs = outcome.latencyMs
            )
            memoryStore.appendMessage(replyMsg)

            if (outcome.pendingConfirmation != null) {
                _pendingConfirmation.value = outcome.pendingConfirmation
            }

            if (shouldSpeak) {
                speakReply(outcome.replyText, outcome.detectedLanguage)
            } else {
                val live = configStore.liveModeEnabled.first()
                _phase.value = if (live) CorePhase.LISTENING else CorePhase.IDLE
                sttEngine.resumeAfterSpeechIfContinuous()
            }
        }
    }

    fun confirmPendingAction() {
        val pending = _pendingConfirmation.value ?: return
        _pendingConfirmation.value = null
        scope.launch {
            _phase.value = CorePhase.THINKING
            val outcome = brain.executeConfirmedIntent(pending.intent, pending.language)
            _lastResponse.value = outcome.replyText
            memoryStore.appendMessage(
                ChatMessage(
                    sender = MessageSender.ULTRON,
                    text = outcome.replyText,
                    detectedLanguage = outcome.detectedLanguage,
                    actionLabel = outcome.actionLabel
                )
            )
            speakReply(outcome.replyText, outcome.detectedLanguage)
        }
    }

    fun dismissPendingConfirmation() {
        _pendingConfirmation.value = null
        ttsEngine.stop()
        scope.launch {
            val live = configStore.liveModeEnabled.first()
            _phase.value = if (live) CorePhase.LISTENING else CorePhase.IDLE
        }
    }

    fun runRoutine(routine: UltronRoutine) {
        scope.launch {
            val lang = configStore.selectedLanguage.first()
            _phase.value = CorePhase.THINKING
            val outcome = brain.executeRoutine(routine, lang)
            _lastResponse.value = outcome.replyText
            memoryStore.appendMessage(
                ChatMessage(
                    sender = MessageSender.ULTRON,
                    text = outcome.replyText,
                    detectedLanguage = lang,
                    actionLabel = "Routine: ${routine.name}"
                )
            )
            speakReply(outcome.replyText, lang)
        }
    }

    private suspend fun speakReply(text: String, language: AssistantLanguage) {
        val ttsMode = configStore.activeTtsMode.first()
        val elevenKey = configStore.currentApiSettings().elevenLabsApiKey
        ttsEngine.speak(
            text = text,
            preferredLanguage = language,
            mode = ttsMode,
            elevenLabsApiKey = elevenKey
        )
    }
}
