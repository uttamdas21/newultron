package com.ultron.assistant.memory

import com.ultron.assistant.model.MemoryFact

/**
 * Privacy-filtered personal fact extractor adapted from JARVIS FactExtractor.
 * Supports Bengali, Hindi, and English conversational statements while blocking secrets/OTPs/PINs.
 */
object FactExtractor {

    private val secretWordRegex = Regex(
        """\b(password|passcode|pin|otp|cvv|secret|token|api[_\s-]*key|পাসওয়ার্ড|পিন|ওটিপি|पासवर्ड|पिन|ओटीपी)\b""",
        RegexOption.IGNORE_CASE
    )

    private val questionRegex = Regex("""[?？]$|^(who|what|when|where|why|how|কি|কী|কে|কোথায়|क्या|कौन|कहाँ|कैसे)\b""", RegexOption.IGNORE_CASE)

    private val namePatterns = listOf(
        Regex("""(?:my name is|call me|i am)\s+([A-Za-z][A-Za-z\s]{1,28})""", RegexOption.IGNORE_CASE),
        Regex("""(?:আমার নাম|আমাকে)\s+([^\s।,!?\n]{2,24})(?:\s+বলে ডাকবে)?"""),
        Regex("""(?:मेरा नाम|मुझे)\s+([^\s।,!?\n]{2,24})(?:\s+है|\s+बोलो)?""")
    )

    private val locationPatterns = listOf(
        Regex("""(?:i live in|my city is|i am from)\s+([A-Za-z][A-Za-z\s]{1,28})""", RegexOption.IGNORE_CASE),
        Regex("""আমি\s+([^\s।,!?\n]{2,24})(?:য়|তে|এ)?\s+থাকি"""),
        Regex("""मैं\s+([^\s।,!?\n]{2,24})\s+में रहता\s*(?:हूँ|हूं)?""")
    )

    private val explicitRememberPatterns = listOf(
        Regex("""^remember(?:\s+that)?\s+(.+)$""", RegexOption.IGNORE_CASE),
        Regex("""^(?:মনে রেখো|সেভ করো|নোট রাখো)\s+(.+)$"""),
        Regex("""^(?:याद रखो|याद रखना|सेव करो)\s+(.+)$""")
    )

    fun extractFacts(userInput: String): List<MemoryFact> {
        val trimmed = userInput.trim()
        if (trimmed.length < 4 || secretWordRegex.containsMatchIn(trimmed) || questionRegex.containsMatchIn(trimmed)) {
            return emptyList()
        }

        val extracted = mutableListOf<MemoryFact>()

        for (regex in namePatterns) {
            val match = regex.find(trimmed)
            val name = match?.groupValues?.getOrNull(1)?.trim()?.trimEnd('.', '।', ',')
            if (!name.isNullOrBlank() && name.length <= 28) {
                extracted += MemoryFact(
                    key = "user_name",
                    value = name,
                    category = "identity"
                )
                break
            }
        }

        for (regex in locationPatterns) {
            val match = regex.find(trimmed)
            val city = match?.groupValues?.getOrNull(1)?.trim()?.trimEnd('.', '।', ',')
            if (!city.isNullOrBlank() && city.length <= 28) {
                extracted += MemoryFact(
                    key = "home_city",
                    value = city,
                    category = "location"
                )
                break
            }
        }

        for (regex in explicitRememberPatterns) {
            val match = regex.find(trimmed)
            val body = match?.groupValues?.getOrNull(1)?.trim()
            if (!body.isNullOrBlank() && extracted.isEmpty()) {
                val parts = body.split(":", "=", " is ", " হলো ", " है ", limit = 2)
                val key = if (parts.size == 2) parts[0].trim().take(32) else "note_${System.currentTimeMillis() % 10000}"
                val value = if (parts.size == 2) parts[1].trim() else body
                extracted += MemoryFact(
                    key = key,
                    value = value,
                    category = "custom"
                )
                break
            }
        }

        return extracted
    }
}
