package com.ultron.assistant.memory

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.ultron.assistant.BuildConfig
import com.ultron.assistant.model.AssistantLanguage
import com.ultron.assistant.model.LLMProvider
import com.ultron.assistant.model.TtsMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map

private val Context.ultronDataStore by preferencesDataStore(name = "ultron_preferences")

data class ApiSettingsSnapshot(
    val groqApiKey: String = "",
    val geminiApiKey: String = "",
    val openAiApiKey: String = "",
    val elevenLabsApiKey: String = "",
    val aiBaseUrl: String = "https://api.groq.com/openai/v1",
    val groqModel: String = LLMProvider.GROQ.defaultModel,
    val geminiModel: String = LLMProvider.GEMINI.defaultModel,
    val openAiModel: String = LLMProvider.CUSTOM_OPENAI.defaultModel
)

/**
 * Stores API secrets in EncryptedSharedPreferences (with safe private prefs fallback)
 * and reactive behavioral preferences in Jetpack DataStore.
 */
class SecureConfigStore(private val context: Context) {

    companion object {
        private const val TAG = "SecureConfigStore"
        private const val SECRET_PREFS_NAME = "ultron_secure_keys"
        private const val FALLBACK_PREFS_NAME = "ultron_keys_fallback"

        private const val SECRET_GROQ_KEY = "groq_api_key"
        private const val SECRET_GEMINI_KEY = "gemini_api_key"
        private const val SECRET_OPENAI_KEY = "openai_api_key"
        private const val SECRET_ELEVENLABS_KEY = "elevenlabs_api_key"
        private const val SECRET_BASE_URL = "ai_base_url"
        private const val SECRET_GROQ_MODEL = "groq_model"
        private const val SECRET_GEMINI_MODEL = "gemini_model"
        private const val SECRET_OPENAI_MODEL = "openai_model"

        private val KEY_LANGUAGE = stringPreferencesKey("selected_language")
        private val KEY_PROVIDER = stringPreferencesKey("active_provider")
        private val KEY_TTS_MODE = stringPreferencesKey("active_tts_mode")
        private val KEY_LIVE_MODE = booleanPreferencesKey("live_mode_enabled")
        private val KEY_HANDS_FREE_NO_WAKE = booleanPreferencesKey("hands_free_no_wake")
        private val KEY_WAKE_WORD_REQUIRED = booleanPreferencesKey("wake_word_required")
        private val KEY_CONFIRM_CALL_SMS = booleanPreferencesKey("confirm_call_sms")
        private val KEY_MACRODROID_HOOK = booleanPreferencesKey("macrodroid_hook_enabled")
    }

    private val secretPrefs: SharedPreferences by lazy {
        try {
            val masterKey = MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            EncryptedSharedPreferences.create(
                context,
                SECRET_PREFS_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        } catch (e: Exception) {
            Log.w(TAG, "EncryptedSharedPreferences unavailable, falling back to private prefs", e)
            context.getSharedPreferences(FALLBACK_PREFS_NAME, Context.MODE_PRIVATE)
        }
    }

    private val _apiSettings = MutableStateFlow(loadApiSettings())
    val apiSettings: Flow<ApiSettingsSnapshot> = _apiSettings.asStateFlow()

    fun currentApiSettings(): ApiSettingsSnapshot = _apiSettings.value

    private fun loadApiSettings(): ApiSettingsSnapshot {
        fun readOrBuildConfig(prefKey: String, buildVal: String): String {
            val stored = secretPrefs.getString(prefKey, null)
            return if (!stored.isNullOrBlank()) stored else buildVal
        }
        return ApiSettingsSnapshot(
            groqApiKey = readOrBuildConfig(SECRET_GROQ_KEY, BuildConfig.GROQ_API_KEY),
            geminiApiKey = readOrBuildConfig(SECRET_GEMINI_KEY, BuildConfig.GEMINI_API_KEY),
            openAiApiKey = readOrBuildConfig(SECRET_OPENAI_KEY, BuildConfig.OPENAI_API_KEY),
            elevenLabsApiKey = readOrBuildConfig(SECRET_ELEVENLABS_KEY, BuildConfig.ELEVENLABS_API_KEY),
            aiBaseUrl = readOrBuildConfig(SECRET_BASE_URL, BuildConfig.AI_BASE_URL)
                .ifBlank { "https://api.groq.com/openai/v1" },
            groqModel = secretPrefs.getString(SECRET_GROQ_MODEL, null)
                ?.takeIf { it.isNotBlank() } ?: LLMProvider.GROQ.defaultModel,
            geminiModel = secretPrefs.getString(SECRET_GEMINI_MODEL, null)
                ?.takeIf { it.isNotBlank() } ?: LLMProvider.GEMINI.defaultModel,
            openAiModel = secretPrefs.getString(SECRET_OPENAI_MODEL, null)
                ?.takeIf { it.isNotBlank() } ?: LLMProvider.CUSTOM_OPENAI.defaultModel
        )
    }

    fun updateApiSettings(snapshot: ApiSettingsSnapshot) {
        secretPrefs.edit()
            .putString(SECRET_GROQ_KEY, snapshot.groqApiKey.trim())
            .putString(SECRET_GEMINI_KEY, snapshot.geminiApiKey.trim())
            .putString(SECRET_OPENAI_KEY, snapshot.openAiApiKey.trim())
            .putString(SECRET_ELEVENLABS_KEY, snapshot.elevenLabsApiKey.trim())
            .putString(SECRET_BASE_URL, snapshot.aiBaseUrl.trim().ifBlank { "https://api.groq.com/openai/v1" })
            .putString(SECRET_GROQ_MODEL, snapshot.groqModel.trim().ifBlank { LLMProvider.GROQ.defaultModel })
            .putString(SECRET_GEMINI_MODEL, snapshot.geminiModel.trim().ifBlank { LLMProvider.GEMINI.defaultModel })
            .putString(SECRET_OPENAI_MODEL, snapshot.openAiModel.trim().ifBlank { LLMProvider.CUSTOM_OPENAI.defaultModel })
            .apply()
        _apiSettings.value = loadApiSettings()
    }

    val selectedLanguage: Flow<AssistantLanguage> = context.ultronDataStore.data.map { prefs ->
        val raw = prefs[KEY_LANGUAGE] ?: AssistantLanguage.BENGALI.name
        runCatching { AssistantLanguage.valueOf(raw) }.getOrDefault(AssistantLanguage.BENGALI)
    }

    val activeProvider: Flow<LLMProvider> = context.ultronDataStore.data.map { prefs ->
        val raw = prefs[KEY_PROVIDER] ?: LLMProvider.GROQ.name
        runCatching { LLMProvider.valueOf(raw) }.getOrDefault(LLMProvider.GROQ)
    }

    val activeTtsMode: Flow<TtsMode> = context.ultronDataStore.data.map { prefs ->
        val raw = prefs[KEY_TTS_MODE] ?: TtsMode.ANDROID_NATIVE.name
        runCatching { TtsMode.valueOf(raw) }.getOrDefault(TtsMode.ANDROID_NATIVE)
    }

    val liveModeEnabled: Flow<Boolean> = context.ultronDataStore.data.map { prefs ->
        prefs[KEY_LIVE_MODE] ?: false
    }

    val handsFreeNoWakeWord: Flow<Boolean> = context.ultronDataStore.data.map { prefs ->
        prefs[KEY_HANDS_FREE_NO_WAKE] ?: true
    }

    val wakeWordRequired: Flow<Boolean> = context.ultronDataStore.data.map { prefs ->
        prefs[KEY_WAKE_WORD_REQUIRED] ?: true
    }

    val confirmBeforeCallSms: Flow<Boolean> = context.ultronDataStore.data.map { prefs ->
        prefs[KEY_CONFIRM_CALL_SMS] ?: true
    }

    val macroDroidHookEnabled: Flow<Boolean> = context.ultronDataStore.data.map { prefs ->
        prefs[KEY_MACRODROID_HOOK] ?: false
    }

    suspend fun setSelectedLanguage(language: AssistantLanguage) {
        context.ultronDataStore.edit { it[KEY_LANGUAGE] = language.name }
    }

    suspend fun setActiveProvider(provider: LLMProvider) {
        context.ultronDataStore.edit { it[KEY_PROVIDER] = provider.name }
    }

    suspend fun setActiveTtsMode(mode: TtsMode) {
        context.ultronDataStore.edit { it[KEY_TTS_MODE] = mode.name }
    }

    suspend fun setLiveModeEnabled(enabled: Boolean) {
        context.ultronDataStore.edit { it[KEY_LIVE_MODE] = enabled }
    }

    suspend fun setHandsFreeNoWakeWord(enabled: Boolean) {
        context.ultronDataStore.edit { it[KEY_HANDS_FREE_NO_WAKE] = enabled }
    }

    suspend fun setWakeWordRequired(required: Boolean) {
        context.ultronDataStore.edit { it[KEY_WAKE_WORD_REQUIRED] = required }
    }

    suspend fun setConfirmBeforeCallSms(confirm: Boolean) {
        context.ultronDataStore.edit { it[KEY_CONFIRM_CALL_SMS] = confirm }
    }

    suspend fun setMacroDroidHookEnabled(enabled: Boolean) {
        context.ultronDataStore.edit { it[KEY_MACRODROID_HOOK] = enabled }
    }
}
