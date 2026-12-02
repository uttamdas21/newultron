package com.ultron.assistant.voice

import com.ultron.assistant.model.AssistantLanguage
import java.util.Locale

/**
 * Script and mixed-language detector adapted from JARVIS Translator.speechLocale.
 * Supports Bengali (0980..09FF), Hindi/Devanagari (0900..097F), English, and transliterated hints.
 */
object LanguageDetector {

    private val banglishHints = setOf(
        "kemon", "korcho", "korchi", "koro", "kholo", "chalao", "pathao",
        "amar", "tomar", "tumi", "bhalo", "kothay", "kobe", "ekhon", "ajker",
        "bangla", "bhai", "dada", "ma ke", "call koro", "sms pathao"
    )

    private val hinglishHints = setOf(
        "kya", "karo", "kaise", "kaisa", "mera", "meri", "batao", "kholo",
        "bhejo", "kitna", "chalo", "chalao", "aaj", "kal", "mausam", "bhai",
        "mummy", "papa", "hindi"
    )

    fun detect(text: String, fallback: AssistantLanguage = AssistantLanguage.BENGALI): AssistantLanguage {
        if (text.isBlank()) return fallback.resolvedUiLanguage()

        var bengaliCount = 0
        var hindiCount = 0
        var latinCount = 0

        for (ch in text) {
            when (ch.code) {
                in 0x0980..0x09FF -> bengaliCount++
                in 0x0900..0x097F -> hindiCount++
                in 'A'.code..'Z'.code, in 'a'.code..'z'.code -> latinCount++
            }
        }

        if (bengaliCount > 0 && bengaliCount >= hindiCount) {
            return AssistantLanguage.BENGALI
        }
        if (hindiCount > 0) {
            return AssistantLanguage.HINDI
        }

        if (latinCount > 0) {
            val lower = text.lowercase(Locale.ROOT)
            val tokens = lower.split(Regex("""\s+""")).toSet()
            if (banglishHints.any { it in tokens || lower.contains(it) }) {
                return AssistantLanguage.BENGALI
            }
            if (hinglishHints.any { it in tokens || lower.contains(it) }) {
                return AssistantLanguage.HINDI
            }
            return AssistantLanguage.ENGLISH
        }

        return fallback.resolvedUiLanguage()
    }

    fun toTtsLocaleCandidates(language: AssistantLanguage): List<Locale> {
        return when (language.resolvedUiLanguage()) {
            AssistantLanguage.BENGALI -> listOf(
                Locale("bn", "IN"),
                Locale("bn", "BD"),
                Locale("bn")
            )
            AssistantLanguage.HINDI -> listOf(
                Locale("hi", "IN"),
                Locale("hi")
            )
            else -> listOf(
                Locale.US,
                Locale("en", "IN"),
                Locale.ENGLISH
            )
        }
    }
}
