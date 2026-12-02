package com.ultron.assistant.voice

import java.util.Locale

data class WakeMatchResult(
    val detected: Boolean,
    val remainderCommand: String
)

/**
 * Multilingual wake-word detector supporting "Ultron" in English, Bengali, and Hindi,
 * including common Android STT phonetic variants (e.g. "altron", "walton").
 */
object WakeWordMatcher {

    private val latinWakeRegex = Regex(
        """^\s*(?:hey|ok|okay|hi|hello)?\s*(?:ultron|ultran|altron|altran|oltron|walton)\b[,:\s।-]*""",
        RegexOption.IGNORE_CASE
    )

    private val latinInlineRegex = Regex(
        """\b(?:hey|ok|okay|hi)?\s*(?:ultron|ultran|altron|altran|oltron)\b[,:\s।-]*""",
        RegexOption.IGNORE_CASE
    )

    private val bengaliWakeRegex = Regex(
        """^\s*(?:এই|হেই|ওকে|হ্যালো|শোনো)?\s*(?:আলট্রন|আলট্রোন|উল্ট্রন|ওল্ট্রন|ওয়াল্টন)\s*[,:\s।-]*"""
    )

    private val hindiWakeRegex = Regex(
        """^\s*(?:हे|ओके|सुनो|अरे)?\s*(?:अल्ट्रॉन|अल्ट्रोन|अल्ट्रान|उल्ट्रॉन)\s*[,:\s।-]*"""
    )

    fun match(transcript: String): WakeMatchResult {
        val trimmed = transcript.trim()
        if (trimmed.isBlank()) return WakeMatchResult(false, "")

        val bnMatch = bengaliWakeRegex.find(trimmed)
        if (bnMatch != null) {
            val rest = trimmed.removeRange(bnMatch.range).trim()
            return WakeMatchResult(true, rest)
        }

        val hiMatch = hindiWakeRegex.find(trimmed)
        if (hiMatch != null) {
            val rest = trimmed.removeRange(hiMatch.range).trim()
            return WakeMatchResult(true, rest)
        }

        val enPrefixMatch = latinWakeRegex.find(trimmed)
        if (enPrefixMatch != null) {
            val rest = trimmed.removeRange(enPrefixMatch.range).trim()
            return WakeMatchResult(true, rest)
        }

        val lower = trimmed.lowercase(Locale.ROOT)
        val inlineMatch = latinInlineRegex.find(lower)
        if (inlineMatch != null) {
            val rest = trimmed.removeRange(inlineMatch.range).trim()
            return WakeMatchResult(true, rest)
        }

        if (trimmed.contains("আলট্রন") || trimmed.contains("আলট্রোন") ||
            trimmed.contains("अल्ट्रॉन") || trimmed.contains("अल्ट्रोन")
        ) {
            val cleaned = trimmed
                .replace("আলট্রন", "")
                .replace("আলট্রোন", "")
                .replace("अल्ट्रॉन", "")
                .replace("अल्ट्रोन", "")
                .trim(' ', ',', '।', '.')
            return WakeMatchResult(true, cleaned)
        }

        return WakeMatchResult(false, trimmed)
    }
}
