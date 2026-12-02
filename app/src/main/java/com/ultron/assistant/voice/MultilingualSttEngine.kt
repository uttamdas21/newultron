package com.ultron.assistant.voice

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import androidx.core.content.ContextCompat
import com.ultron.assistant.model.AssistantLanguage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Multilingual Speech-to-Text engine adapted from JARVIS AndroidSpeechSession.
 * Supports Bengali (bn-IN), Hindi (hi-IN), English (en-IN/en-US), and Android 13+ auto language detection.
 */
class MultilingualSttEngine(private val context: Context) {

    companion object {
        private const val TAG = "MultilingualStt"
        private const val EXTRA_ENABLE_LANGUAGE_DETECTION = "android.speech.extra.ENABLE_LANGUAGE_DETECTION"
        private const val EXTRA_LANGUAGE_DETECTION_ALLOWED_LANGUAGES =
            "android.speech.extra.LANGUAGE_DETECTION_ALLOWED_LANGUAGES"
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var recognizer: SpeechRecognizer? = null
    private var restartJob: Job? = null

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()

    private val _partialText = MutableStateFlow("")
    val partialText: StateFlow<String> = _partialText.asStateFlow()

    private var activeLanguage: AssistantLanguage = AssistantLanguage.BENGALI
    private var continuousLoop: Boolean = false
    private var manuallyStopped: Boolean = true
    private var pausedForTts: Boolean = false
    private var consecutiveErrors: Int = 0

    var onFinalTranscript: ((String, AssistantLanguage) -> Unit)? = null
    var onErrorEvent: ((String) -> Unit)? = null

    fun hasRecordAudioPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

    fun isRecognitionAvailable(): Boolean =
        SpeechRecognizer.isRecognitionAvailable(context)

    fun startListening(language: AssistantLanguage, continuous: Boolean) {
        activeLanguage = language
        continuousLoop = continuous
        manuallyStopped = false
        pausedForTts = false

        if (!hasRecordAudioPermission()) {
            _isListening.value = false
            onErrorEvent?.invoke("Microphone permission required")
            return
        }

        if (!isRecognitionAvailable()) {
            _isListening.value = false
            onErrorEvent?.invoke("Speech recognition service unavailable on device")
            return
        }

        scope.launch {
            startInternal()
        }
    }

    fun pauseForSpeech() {
        pausedForTts = true
        restartJob?.cancel()
        try {
            recognizer?.cancel()
        } catch (_: Exception) {
        }
        _rmsLevel.value = 0f
    }

    fun resumeAfterSpeechIfContinuous() {
        pausedForTts = false
        if (continuousLoop && !manuallyStopped) {
            scheduleRestart(300L)
        } else {
            _isListening.value = false
        }
    }

    fun stopListening() {
        manuallyStopped = true
        continuousLoop = false
        pausedForTts = false
        restartJob?.cancel()
        try {
            recognizer?.stopListening()
            recognizer?.cancel()
        } catch (_: Exception) {
        }
        _isListening.value = false
        _rmsLevel.value = 0f
    }

    fun destroy() {
        stopListening()
        try {
            recognizer?.destroy()
        } catch (_: Exception) {
        }
        recognizer = null
    }

    private fun ensureRecognizer() {
        if (recognizer == null) {
            recognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                setRecognitionListener(recognitionListener)
            }
        }
    }

    private fun startInternal() {
        if (manuallyStopped || pausedForTts) return
        restartJob?.cancel()
        ensureRecognizer()

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)

            val langTag = activeLanguage.sttTag
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, langTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, langTag)

            if (activeLanguage == AssistantLanguage.AUTO && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                putExtra(EXTRA_ENABLE_LANGUAGE_DETECTION, true)
                putStringArrayListExtra(
                    EXTRA_LANGUAGE_DETECTION_ALLOWED_LANGUAGES,
                    arrayListOf("bn-IN", "bn-BD", "hi-IN", "en-IN", "en-US")
                )
            }
        }

        try {
            recognizer?.startListening(intent)
            _isListening.value = true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start SpeechRecognizer", e)
            _isListening.value = false
            onErrorEvent?.invoke(e.localizedMessage ?: "Speech recognizer error")
        }
    }

    private fun scheduleRestart(delayMs: Long) {
        if (manuallyStopped || pausedForTts || !continuousLoop) return
        restartJob?.cancel()
        restartJob = scope.launch {
            delay(delayMs)
            if (!manuallyStopped && !pausedForTts && continuousLoop) {
                startInternal()
            }
        }
    }

    private val recognitionListener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            _isListening.value = true
            consecutiveErrors = 0
        }

        override fun onBeginningOfSpeech() {
            _isListening.value = true
        }

        override fun onRmsChanged(rmsdB: Float) {
            val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
            _rmsLevel.value = normalized
        }

        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() {
            _rmsLevel.value = 0f
        }

        override fun onError(error: Int) {
            _rmsLevel.value = 0f
            if (manuallyStopped || pausedForTts) {
                _isListening.value = false
                return
            }

            if (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                _isListening.value = false
                manuallyStopped = true
                onErrorEvent?.invoke("Microphone permission denied")
                return
            }

            if (error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY || error == SpeechRecognizer.ERROR_CLIENT) {
                try {
                    recognizer?.destroy()
                } catch (_: Exception) {
                }
                recognizer = null
            }

            if (continuousLoop) {
                consecutiveErrors++
                val backoffMs = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH,
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> 280L
                    else -> (450L * consecutiveErrors.coerceAtMost(5))
                }
                scheduleRestart(backoffMs)
            } else {
                _isListening.value = false
                if (error != SpeechRecognizer.ERROR_NO_MATCH && error != SpeechRecognizer.ERROR_SPEECH_TIMEOUT) {
                    onErrorEvent?.invoke("Speech recognition error ($error)")
                }
            }
        }

        override fun onResults(results: Bundle?) {
            _rmsLevel.value = 0f
            consecutiveErrors = 0
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val best = matches?.firstOrNull()?.trim().orEmpty()
            if (best.isNotBlank()) {
                _partialText.value = best
                val detected = LanguageDetector.detect(best, fallback = activeLanguage)
                onFinalTranscript?.invoke(best, detected)
            }

            if (continuousLoop && !manuallyStopped && !pausedForTts) {
                scheduleRestart(320L)
            } else {
                _isListening.value = false
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val partial = partialResults
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (partial.isNotBlank()) {
                _partialText.value = partial
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }
}
