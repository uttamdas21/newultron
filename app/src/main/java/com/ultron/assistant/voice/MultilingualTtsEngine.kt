package com.ultron.assistant.voice

import android.content.Context
import android.media.MediaPlayer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.ultron.assistant.model.AssistantLanguage
import com.ultron.assistant.model.TtsMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * Multilingual Text-to-Speech engine adapted from JARVIS AndroidSystemTtsBackend & HybridTtsBridge.
 * Automatically picks Bengali, Hindi, or English TTS voice per spoken response, with optional ElevenLabs.
 */
class MultilingualTtsEngine(private val context: Context) : TextToSpeech.OnInitListener {

    companion object {
        private const val TAG = "MultilingualTts"
        private const val DEFAULT_ELEVENLABS_VOICE_ID = "pNInz6obpgDQGcFmaJgB" // Adam
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    private var tts: TextToSpeech? = null
    private var isInitialized = false
    private var mediaPlayer: MediaPlayer? = null

    var onSpeakStart: (() -> Unit)? = null
    var onSpeakDone: (() -> Unit)? = null

    init {
        tts = TextToSpeech(context.applicationContext, this)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            isInitialized = true
            tts?.apply {
                setPitch(0.90f)
                setSpeechRate(1.03f)
                setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        scope.launch { onSpeakStart?.invoke() }
                    }

                    override fun onDone(utteranceId: String?) {
                        scope.launch { onSpeakDone?.invoke() }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        scope.launch { onSpeakDone?.invoke() }
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        scope.launch { onSpeakDone?.invoke() }
                    }
                })
            }
        } else {
            Log.e(TAG, "Android TTS initialization failed: status=$status")
        }
    }

    fun speak(
        text: String,
        preferredLanguage: AssistantLanguage,
        mode: TtsMode = TtsMode.ANDROID_NATIVE,
        elevenLabsApiKey: String = ""
    ) {
        val cleaned = sanitizeForSpeech(text)
        if (cleaned.isBlank()) {
            onSpeakDone?.invoke()
            return
        }

        stop()
        val spokenLanguage = LanguageDetector.detect(cleaned, fallback = preferredLanguage)

        if (mode == TtsMode.ELEVEN_LABS && elevenLabsApiKey.isNotBlank()) {
            scope.launch {
                onSpeakStart?.invoke()
                val ok = speakWithElevenLabs(cleaned, elevenLabsApiKey)
                if (!ok) {
                    speakWithAndroidTts(cleaned, spokenLanguage)
                }
            }
        } else {
            speakWithAndroidTts(cleaned, spokenLanguage)
        }
    }

    private fun speakWithAndroidTts(text: String, language: AssistantLanguage) {
        val engine = tts
        if (!isInitialized || engine == null) {
            Log.w(TAG, "TTS not ready yet")
            onSpeakDone?.invoke()
            return
        }

        val candidates = LanguageDetector.toTtsLocaleCandidates(language)
        val bestLocale = candidates.firstOrNull { locale ->
            val avail = engine.isLanguageAvailable(locale)
            avail == TextToSpeech.LANG_AVAILABLE ||
                avail == TextToSpeech.LANG_COUNTRY_AVAILABLE ||
                avail == TextToSpeech.LANG_COUNTRY_VAR_AVAILABLE
        } ?: candidates.last()

        try {
            engine.language = bestLocale
        } catch (e: Exception) {
            Log.w(TAG, "Failed setting locale $bestLocale", e)
        }

        val utteranceId = UUID.randomUUID().toString()
        val res = engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
        if (res != TextToSpeech.SUCCESS) {
            onSpeakDone?.invoke()
        }
    }

    private suspend fun speakWithElevenLabs(text: String, apiKey: String): Boolean =
        withContext(Dispatchers.IO) {
            try {
                val payload = JSONObject().apply {
                    put("text", text)
                    put("model_id", "eleven_multilingual_v2")
                }.toString()

                val req = Request.Builder()
                    .url("https://api.elevenlabs.io/v1/text-to-speech/$DEFAULT_ELEVENLABS_VOICE_ID")
                    .addHeader("xi-api-key", apiKey)
                    .addHeader("Accept", "audio/mpeg")
                    .post(payload.toRequestBody("application/json".toMediaType()))
                    .build()

                val bytes = httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@withContext false
                    resp.body?.bytes()
                } ?: return@withContext false

                val tempFile = File(context.cacheDir, "ultron_tts_${System.currentTimeMillis()}.mp3")
                tempFile.writeBytes(bytes)

                withContext(Dispatchers.Main) {
                    mediaPlayer?.release()
                    mediaPlayer = MediaPlayer().apply {
                        setDataSource(tempFile.absolutePath)
                        setOnCompletionListener {
                            tempFile.delete()
                            onSpeakDone?.invoke()
                        }
                        setOnErrorListener { _, _, _ ->
                            tempFile.delete()
                            onSpeakDone?.invoke()
                            true
                        }
                        prepare()
                        start()
                    }
                }
                true
            } catch (e: Exception) {
                Log.w(TAG, "ElevenLabs TTS failed, falling back to Android TTS", e)
                false
            }
        }

    fun stop() {
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
    }

    fun shutdown() {
        stop()
        try {
            tts?.shutdown()
        } catch (_: Exception) {
        }
        tts = null
    }

    private fun sanitizeForSpeech(raw: String): String {
        return raw
            .replace(Regex("""```[\s\S]*?```"""), " ")
            .replace(Regex("""[*_`#>|]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }
}
