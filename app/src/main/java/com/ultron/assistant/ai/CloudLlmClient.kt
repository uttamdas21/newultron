package com.ultron.assistant.ai

import com.ultron.assistant.memory.ApiSettingsSnapshot
import com.ultron.assistant.model.ChatMessage
import com.ultron.assistant.model.LLMProvider
import com.ultron.assistant.model.MessageSender
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class LlmResponse(
    val text: String,
    val providerUsed: LLMProvider,
    val latencyMs: Long
)

/**
 * Multi-provider Cloud LLM client adapted from JARVIS ChainCloudProvider.
 * Supports Groq, Google Gemini, and custom OpenAI-compatible endpoints with automatic failover.
 */
class CloudLlmClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
        .build()

    fun hasAnyConfiguredKey(settings: ApiSettingsSnapshot): Boolean =
        settings.groqApiKey.isNotBlank() ||
            settings.geminiApiKey.isNotBlank() ||
            settings.openAiApiKey.isNotBlank()

    suspend fun generate(
        prompt: String,
        history: List<ChatMessage>,
        systemPrompt: String,
        preferredProvider: LLMProvider,
        settings: ApiSettingsSnapshot
    ): Result<LlmResponse> = withContext(Dispatchers.IO) {
        val order = listOf(preferredProvider, LLMProvider.GROQ, LLMProvider.GEMINI, LLMProvider.CUSTOM_OPENAI)
            .distinct()
            .filter { hasKeyFor(it, settings) }

        if (order.isEmpty()) {
            return@withContext Result.failure(IllegalStateException("NO_API_KEY"))
        }

        var lastError: Throwable? = null
        for (provider in order) {
            val start = System.currentTimeMillis()
            val attempt = when (provider) {
                LLMProvider.GROQ -> callOpenAiCompatible(
                    baseUrl = "https://api.groq.com/openai/v1",
                    apiKey = settings.groqApiKey,
                    model = settings.groqModel,
                    prompt = prompt,
                    history = history,
                    systemPrompt = systemPrompt
                )
                LLMProvider.CUSTOM_OPENAI -> callOpenAiCompatible(
                    baseUrl = settings.aiBaseUrl.trimEnd('/'),
                    apiKey = settings.openAiApiKey,
                    model = settings.openAiModel,
                    prompt = prompt,
                    history = history,
                    systemPrompt = systemPrompt
                )
                LLMProvider.GEMINI -> callGemini(
                    apiKey = settings.geminiApiKey,
                    model = settings.geminiModel,
                    prompt = prompt,
                    history = history,
                    systemPrompt = systemPrompt
                )
            }
            if (attempt.isSuccess) {
                val elapsed = System.currentTimeMillis() - start
                return@withContext Result.success(
                    LlmResponse(
                        text = attempt.getOrThrow(),
                        providerUsed = provider,
                        latencyMs = elapsed
                    )
                )
            } else {
                lastError = attempt.exceptionOrNull()
            }
        }

        Result.failure(lastError ?: IllegalStateException("All AI providers failed"))
    }

    private fun hasKeyFor(provider: LLMProvider, s: ApiSettingsSnapshot): Boolean = when (provider) {
        LLMProvider.GROQ -> s.groqApiKey.isNotBlank()
        LLMProvider.GEMINI -> s.geminiApiKey.isNotBlank()
        LLMProvider.CUSTOM_OPENAI -> s.openAiApiKey.isNotBlank() && s.aiBaseUrl.isNotBlank()
    }

    private fun callOpenAiCompatible(
        baseUrl: String,
        apiKey: String,
        model: String,
        prompt: String,
        history: List<ChatMessage>,
        systemPrompt: String
    ): Result<String> = runCatching {
        val messagesArr = JSONArray().apply {
            put(JSONObject().put("role", "system").put("content", systemPrompt))
            history.takeLast(8).forEach { msg ->
                if (msg.sender != MessageSender.SYSTEM) {
                    val role = if (msg.sender == MessageSender.USER) "user" else "assistant"
                    put(JSONObject().put("role", role).put("content", msg.text))
                }
            }
            put(JSONObject().put("role", "user").put("content", prompt))
        }

        val bodyJson = JSONObject().apply {
            put("model", model)
            put("messages", messagesArr)
            put("temperature", 0.6)
            put("max_tokens", 700)
        }.toString()

        val req = Request.Builder()
            .url("$baseUrl/chat/completions")
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Content-Type", "application/json")
            .post(bodyJson.toRequestBody("application/json".toMediaType()))
            .build()

        client.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                error("HTTP ${resp.code}: ${raw.take(220)}")
            }
            val parsed = JSONObject(raw)
            val content = parsed
                .getJSONArray("choices")
                .getJSONObject(0)
                .getJSONObject("message")
                .getString("content")
                .trim()
            if (content.isBlank()) error("Empty LLM response")
            content
        }
    }

    private fun callGemini(
        apiKey: String,
        model: String,
        prompt: String,
        history: List<ChatMessage>,
        systemPrompt: String
    ): Result<String> = runCatching {
        val contents = JSONArray().apply {
            history.takeLast(8).forEach { msg ->
                if (msg.sender != MessageSender.SYSTEM) {
                    val role = if (msg.sender == MessageSender.USER) "user" else "model"
                    put(
                        JSONObject().put("role", role).put(
                            "parts",
                            JSONArray().put(JSONObject().put("text", msg.text))
                        )
                    )
                }
            }
            put(
                JSONObject().put("role", "user").put(
                    "parts",
                    JSONArray().put(JSONObject().put("text", prompt))
                )
            )
        }

        val bodyJson = JSONObject().apply {
            put(
                "systemInstruction",
                JSONObject().put(
                    "parts",
                    JSONArray().put(JSONObject().put("text", systemPrompt))
                )
            )
            put("contents", contents)
            put(
                "generationConfig",
                JSONObject().put("temperature", 0.6).put("maxOutputTokens", 700)
            )
        }.toString()

        val url = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$apiKey"
        val req = Request.Builder()
            .url(url)
            .addHeader("Content-Type", "application/json")
            .post(bodyJson.toRequestBody("application/json".toMediaType()))
            .build()

        client.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                error("Gemini HTTP ${resp.code}: ${raw.take(220)}")
            }
            val parsed = JSONObject(raw)
            val text = parsed
                .getJSONArray("candidates")
                .getJSONObject(0)
                .getJSONObject("content")
                .getJSONArray("parts")
                .getJSONObject(0)
                .getString("text")
                .trim()
            if (text.isBlank()) error("Empty Gemini response")
            text
        }
    }
}
