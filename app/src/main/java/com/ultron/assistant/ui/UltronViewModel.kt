package com.ultron.assistant.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ultron.assistant.di.UltronContainer
import com.ultron.assistant.memory.ApiSettingsSnapshot
import com.ultron.assistant.model.ActiveSheet
import com.ultron.assistant.model.AssistantLanguage
import com.ultron.assistant.model.CorePhase
import com.ultron.assistant.model.LLMProvider
import com.ultron.assistant.model.LocalizedStrings
import com.ultron.assistant.model.MemoryFact
import com.ultron.assistant.model.NavTab
import com.ultron.assistant.model.TelemetrySnapshot
import com.ultron.assistant.model.TtsMode
import com.ultron.assistant.model.UltronRoutine
import com.ultron.assistant.model.UltronUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class UltronViewModel(private val container: UltronContainer) : ViewModel() {

    private val activeTab = MutableStateFlow(NavTab.HOME)
    private val activeSheet = MutableStateFlow(ActiveSheet.NONE)
    private val currentTimeText = MutableStateFlow(readTimeText())
    private val telemetry = MutableStateFlow(container.deviceController.telemetryProvider.capture())
    private val permissions = MutableStateFlow(container.deviceController.callAndContacts.inspectPermissions())
    private val situationReport = MutableStateFlow("")
    private val isSituationLoading = MutableStateFlow(false)
    private val skills = MutableStateFlow(container.skillCatalog.loadSkills())

    val apiSettings: StateFlow<ApiSettingsSnapshot> = container.configStore.apiSettings
        .stateIn(viewModelScope, SharingStarted.Eagerly, container.configStore.currentApiSettings())

    private val coreRuntimeFlow = combine(
        container.phase,
        container.sttEngine.isListening,
        container.sttEngine.rmsLevel,
        container.sttEngine.partialText,
        container.lastResponse
    ) { phase, isListening, rms, partial, lastResp ->
        CoreRuntimeTuple(phase, isListening, rms, partial, lastResp)
    }

    private val configPrefsFlow = combine(
        container.configStore.selectedLanguage,
        container.configStore.activeProvider,
        container.configStore.activeTtsMode,
        container.configStore.liveModeEnabled,
        container.configStore.handsFreeNoWakeWord
    ) { lang, provider, ttsMode, liveMode, handsFree ->
        ConfigTuple(lang, provider, ttsMode, liveMode, handsFree)
    }

    private val configExtraFlow = combine(
        container.configStore.wakeWordRequired,
        container.configStore.confirmBeforeCallSms,
        container.configStore.macroDroidHookEnabled,
        container.lastDetectedLang,
        container.errorMessage
    ) { wakeReq, confirmCallSms, macroHook, detectedLang, errMsg ->
        ConfigExtraTuple(wakeReq, confirmCallSms, macroHook, detectedLang, errMsg)
    }

    private val dataFlow = combine(
        container.memoryStore.messages,
        container.memoryStore.facts,
        container.memoryStore.routines,
        container.notificationAlerts,
        container.pendingConfirmation
    ) { msgs, facts, routines, alerts, pending ->
        DataTuple(msgs, facts, routines, alerts, pending)
    }

    private val uiMetaFlow = combine(
        activeTab,
        activeSheet,
        currentTimeText,
        telemetry,
        permissions
    ) { tab, sheet, timeStr, snap, perms ->
        UiMetaTuple(tab, sheet, timeStr, snap, perms)
    }

    private val analysisFlow = combine(
        situationReport,
        isSituationLoading,
        skills
    ) { report, loading, skillList ->
        Triple(report, loading, skillList)
    }

    val uiState: StateFlow<UltronUiState> = combine(
        coreRuntimeFlow,
        configPrefsFlow,
        configExtraFlow,
        dataFlow,
        combine(uiMetaFlow, analysisFlow) { meta, analysis -> meta to analysis }
    ) { core, cfg, cfgExtra, data, (meta, analysis) ->
        UltronUiState(
            activeTab = meta.tab,
            activeSheet = meta.sheet,
            phase = core.phase,
            selectedLanguage = cfg.selectedLanguage,
            uiLanguage = cfg.selectedLanguage.resolvedUiLanguage(),
            lastDetectedSpeechLanguage = cfgExtra.lastDetectedLang,
            liveModeEnabled = cfg.liveMode,
            handsFreeNoWakeWord = cfg.handsFreeNoWake,
            wakeWordRequired = cfgExtra.wakeWordRequired,
            isListening = core.isListening,
            rmsLevel = core.rmsLevel,
            partialTranscript = core.partialTranscript,
            statusBannerText = core.lastResponse,
            lastResponse = core.lastResponse,
            currentTimeText = meta.timeText,
            telemetry = meta.telemetry,
            messages = data.messages,
            facts = data.facts,
            routines = data.routines,
            skills = analysis.third,
            notifications = data.alerts,
            permissions = meta.permissions,
            pendingConfirmation = data.pendingConfirmation,
            situationReport = analysis.first,
            isSituationLoading = analysis.second,
            activeProvider = cfg.provider,
            activeTtsMode = cfg.ttsMode,
            confirmBeforeCallSms = cfgExtra.confirmBeforeCallSms,
            macroDroidHookEnabled = cfgExtra.macroDroidHook,
            errorMessage = cfgExtra.errorMessage
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UltronUiState())

    init {
        startTelemetryTicker()
    }

    private fun startTelemetryTicker() {
        viewModelScope.launch {
            while (true) {
                currentTimeText.value = readTimeText()
                telemetry.value = container.deviceController.telemetryProvider.capture()
                permissions.value = container.deviceController.callAndContacts.inspectPermissions()
                delay(2500L)
            }
        }
    }

    fun refreshPermissionsAndTelemetry() {
        telemetry.value = container.deviceController.telemetryProvider.capture()
        permissions.value = container.deviceController.callAndContacts.inspectPermissions()
        currentTimeText.value = readTimeText()
    }

    fun selectTab(tab: NavTab) {
        activeTab.value = tab
    }

    fun openSheet(sheet: ActiveSheet) {
        activeSheet.value = sheet
        if (sheet == ActiveSheet.SITUATION_ANALYSIS && situationReport.value.isBlank()) {
            refreshSituationAnalysis()
        }
    }

    fun closeSheet() {
        activeSheet.value = ActiveSheet.NONE
    }

    fun onMicPressed() {
        val st = uiState.value
        if (st.phase == CorePhase.LISTENING || st.phase == CorePhase.SPEAKING) {
            container.stopVoiceListening()
        } else if (st.liveModeEnabled) {
            container.startLiveListening(useForegroundService = true)
        } else {
            container.startSingleVoiceTurn()
        }
    }

    fun toggleLiveMode() {
        viewModelScope.launch {
            val next = !uiState.value.liveModeEnabled
            container.configStore.setLiveModeEnabled(next)
            if (next) {
                container.startLiveListening(useForegroundService = true)
            } else {
                container.stopVoiceListening()
            }
        }
    }

    fun toggleHandsFreeMode() {
        viewModelScope.launch {
            val next = !uiState.value.handsFreeNoWakeWord
            container.configStore.setHandsFreeNoWakeWord(next)
            container.configStore.setWakeWordRequired(!next)
        }
    }

    fun cycleLanguage() {
        viewModelScope.launch {
            val order = listOf(
                AssistantLanguage.BENGALI,
                AssistantLanguage.HINDI,
                AssistantLanguage.ENGLISH,
                AssistantLanguage.AUTO
            )
            val idx = order.indexOf(uiState.value.selectedLanguage)
            val next = order[(idx + 1) % order.size]
            container.configStore.setSelectedLanguage(next)
            if (uiState.value.isListening) {
                if (uiState.value.liveModeEnabled) {
                    container.startLiveListening(useForegroundService = true)
                } else {
                    container.startSingleVoiceTurn()
                }
            }
        }
    }

    fun setLanguage(language: AssistantLanguage) {
        viewModelScope.launch {
            container.configStore.setSelectedLanguage(language)
        }
    }

    fun sendCommand(text: String) {
        container.processUserCommand(text, shouldSpeak = true)
    }

    fun confirmPendingAction() = container.confirmPendingAction()

    fun dismissPendingConfirmation() = container.dismissPendingConfirmation()

    fun addMemoryFact(key: String, value: String) {
        if (key.isBlank() || value.isBlank()) return
        viewModelScope.launch {
            container.memoryStore.upsertFact(MemoryFact(key = key.trim(), value = value.trim()))
        }
    }

    fun deleteMemoryFact(id: String) {
        viewModelScope.launch {
            container.memoryStore.forgetFactById(id)
        }
    }

    fun clearChatHistory() {
        viewModelScope.launch {
            container.memoryStore.clearChatHistory()
        }
    }

    fun runRoutine(routine: UltronRoutine) {
        activeSheet.value = ActiveSheet.NONE
        container.runRoutine(routine)
    }

    fun addRoutine(name: String, trigger: String, stepsRaw: String) {
        val steps = stepsRaw.lines().map { it.trim() }.filter { it.isNotBlank() }
        if (name.isBlank() || trigger.isBlank() || steps.isEmpty()) return
        viewModelScope.launch {
            container.memoryStore.saveRoutine(
                UltronRoutine(name = name.trim(), triggerPhrase = trigger.trim(), steps = steps)
            )
        }
    }

    fun deleteRoutine(id: String) {
        viewModelScope.launch {
            container.memoryStore.deleteRoutine(id)
        }
    }

    fun refreshSituationAnalysis() {
        if (isSituationLoading.value) return
        viewModelScope.launch {
            isSituationLoading.value = true
            val city = container.memoryStore.getHomeCity() ?: "Kolkata"
            val snap = container.deviceController.telemetryProvider.capture()
            telemetry.value = snap
            situationReport.value = container.webSearchHandler.buildSituationAnalysis(
                language = uiState.value.selectedLanguage,
                city = city,
                telemetry = snap
            )
            isSituationLoading.value = false
        }
    }

    fun setProvider(provider: LLMProvider) {
        viewModelScope.launch { container.configStore.setActiveProvider(provider) }
    }

    fun setTtsMode(mode: TtsMode) {
        viewModelScope.launch { container.configStore.setActiveTtsMode(mode) }
    }

    fun setConfirmBeforeCallSms(enabled: Boolean) {
        viewModelScope.launch { container.configStore.setConfirmBeforeCallSms(enabled) }
    }

    fun setMacroDroidHookEnabled(enabled: Boolean) {
        viewModelScope.launch { container.configStore.setMacroDroidHookEnabled(enabled) }
    }

    fun saveApiSettings(snapshot: ApiSettingsSnapshot) {
        container.configStore.updateApiSettings(snapshot)
    }

    fun localizedNetworkLabel(): String =
        container.deviceController.telemetryProvider.localizedNetworkLabel(
            uiState.value.telemetry,
            uiState.value.selectedLanguage
        )

    fun contextualGreeting(): String =
        LocalizedStrings.contextualGreeting(
            language = uiState.value.selectedLanguage,
            userName = container.memoryStore.getUserName()
        )

    private fun readTimeText(): String =
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

    companion object {
        fun provideFactory(container: UltronContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    UltronViewModel(container) as T
            }
    }

    private data class CoreRuntimeTuple(
        val phase: CorePhase,
        val isListening: Boolean,
        val rms: Float,
        val partialTranscript: String,
        val lastResponse: String
    )

    private data class ConfigTuple(
        val selectedLanguage: AssistantLanguage,
        val provider: LLMProvider,
        val ttsMode: TtsMode,
        val liveMode: Boolean,
        val handsFreeNoWake: Boolean
    )

    private data class ConfigExtraTuple(
        val wakeWordRequired: Boolean,
        val confirmBeforeCallSms: Boolean,
        val macroDroidHook: Boolean,
        val lastDetectedLang: AssistantLanguage,
        val errorMessage: String?
    )

    private data class DataTuple(
        val messages: List<com.ultron.assistant.model.ChatMessage>,
        val facts: List<MemoryFact>,
        val routines: List<UltronRoutine>,
        val alerts: List<com.ultron.assistant.model.NotificationAlert>,
        val pendingConfirmation: com.ultron.assistant.model.PendingConfirmation?
    )

    private data class UiMetaTuple(
        val tab: NavTab,
        val sheet: ActiveSheet,
        val timeText: String,
        val telemetry: TelemetrySnapshot,
        val permissions: com.ultron.assistant.model.PermissionStateSnapshot
    )
}
