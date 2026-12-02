package com.ultron.assistant.memory

import android.content.Context
import android.util.Log
import com.ultron.assistant.model.ChatMessage
import com.ultron.assistant.model.MemoryFact
import com.ultron.assistant.model.UltronRoutine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Persistent Long-Term Memory, Conversation History, and Routine storage
 * adapted from JARVIS LongTermMemory & RoutinePersistence.
 */
class MemoryStore(private val context: Context) {

    companion object {
        private const val TAG = "MemoryStore"
        private const val MAX_CHAT_HISTORY = 80
    }

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val mutex = Mutex()
    private val memoryDir: File by lazy {
        File(context.filesDir, "ultron_memory").apply { mkdirs() }
    }
    private val factsFile: File get() = File(memoryDir, "facts.json")
    private val chatFile: File get() = File(memoryDir, "chat_history.json")
    private val routinesFile: File get() = File(memoryDir, "routines.json")

    private val _facts = MutableStateFlow<List<MemoryFact>>(emptyList())
    val facts: StateFlow<List<MemoryFact>> = _facts.asStateFlow()

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _routines = MutableStateFlow<List<UltronRoutine>>(emptyList())
    val routines: StateFlow<List<UltronRoutine>> = _routines.asStateFlow()

    suspend fun initialize() = withContext(Dispatchers.IO) {
        mutex.withLock {
            _facts.value = readJsonList<MemoryFact>(factsFile) ?: emptyList()
            _messages.value = readJsonList<ChatMessage>(chatFile) ?: emptyList()
            _routines.value = readJsonList<UltronRoutine>(routinesFile)?.takeIf { it.isNotEmpty() }
                ?: defaultRoutines().also { writeJsonList(routinesFile, it) }
        }
    }

    suspend fun upsertFact(fact: MemoryFact) = withContext(Dispatchers.IO) {
        mutex.withLock {
            val current = _facts.value.toMutableList()
            val normalizedKey = fact.key.trim().lowercase()
            val idx = current.indexOfFirst { it.key.trim().lowercase() == normalizedKey }
            if (idx >= 0) {
                current[idx] = current[idx].copy(
                    value = fact.value.trim(),
                    category = fact.category,
                    updatedAt = System.currentTimeMillis()
                )
            } else {
                current.add(0, fact.copy(key = fact.key.trim(), value = fact.value.trim()))
            }
            _facts.value = current
            writeJsonList(factsFile, current)
        }
    }

    suspend fun forgetFactById(id: String) = withContext(Dispatchers.IO) {
        mutex.withLock {
            val updated = _facts.value.filterNot { it.id == id }
            _facts.value = updated
            writeJsonList(factsFile, updated)
        }
    }

    suspend fun forgetFactMatching(query: String): Int = withContext(Dispatchers.IO) {
        val q = query.trim().lowercase()
        if (q.isBlank()) return@withContext 0
        mutex.withLock {
            val before = _facts.value
            val after = before.filterNot {
                it.key.lowercase().contains(q) || it.value.lowercase().contains(q)
            }
            _facts.value = after
            writeJsonList(factsFile, after)
            before.size - after.size
        }
    }

    suspend fun appendMessage(message: ChatMessage) = withContext(Dispatchers.IO) {
        mutex.withLock {
            val updated = (_messages.value + message).takeLast(MAX_CHAT_HISTORY)
            _messages.value = updated
            writeJsonList(chatFile, updated)
        }
    }

    suspend fun clearChatHistory() = withContext(Dispatchers.IO) {
        mutex.withLock {
            _messages.value = emptyList()
            writeJsonList(chatFile, emptyList<ChatMessage>())
        }
    }

    suspend fun saveRoutine(routine: UltronRoutine) = withContext(Dispatchers.IO) {
        mutex.withLock {
            val current = _routines.value.toMutableList()
            val idx = current.indexOfFirst { it.id == routine.id }
            if (idx >= 0) current[idx] = routine else current.add(0, routine)
            _routines.value = current
            writeJsonList(routinesFile, current)
        }
    }

    suspend fun deleteRoutine(id: String) = withContext(Dispatchers.IO) {
        mutex.withLock {
            val updated = _routines.value.filterNot { it.id == id }
            _routines.value = updated
            writeJsonList(routinesFile, updated)
        }
    }

    fun getUserName(): String? =
        _facts.value.firstOrNull { it.key.equals("user_name", ignoreCase = true) }?.value

    fun getHomeCity(): String? =
        _facts.value.firstOrNull { it.key.equals("home_city", ignoreCase = true) }?.value

    fun buildMemoryContextPrompt(): String {
        val currentFacts = _facts.value
        if (currentFacts.isEmpty()) return ""
        return buildString {
            appendLine("Known User Memory Facts:")
            currentFacts.take(20).forEach { fact ->
                appendLine("- ${fact.key}: ${fact.value}")
            }
        }
    }

    private inline fun <reified T> readJsonList(file: File): List<T>? {
        if (!file.exists()) return null
        return try {
            json.decodeFromString<List<T>>(file.readText())
        } catch (e: Exception) {
            Log.e(TAG, "Failed to read ${file.name}", e)
            null
        }
    }

    private inline fun <reified T> writeJsonList(file: File, items: List<T>) {
        try {
            file.writeText(json.encodeToString(items))
        } catch (e: Exception) {
            Log.e(TAG, "Failed to write ${file.name}", e)
        }
    }

    private fun defaultRoutines(): List<UltronRoutine> = listOf(
        UltronRoutine(
            name = "Morning Briefing / সকালের ব্রিফিং",
            triggerPhrase = "morning routine",
            steps = listOf("daily briefing", "read sms", "weather today")
        ),
        UltronRoutine(
            name = "Focus Mode / কাজের মোড",
            triggerPhrase = "focus routine",
            steps = listOf("volume mute", "system status")
        ),
        UltronRoutine(
            name = "Night Check / রাতের রুটিন",
            triggerPhrase = "night routine",
            steps = listOf("flashlight off", "system status")
        )
    )
}
