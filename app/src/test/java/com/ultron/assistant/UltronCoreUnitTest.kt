package com.ultron.assistant

import com.ultron.assistant.ai.RuleBasedIntentParser
import com.ultron.assistant.memory.FactExtractor
import com.ultron.assistant.model.ActionIntent
import com.ultron.assistant.model.AssistantLanguage
import com.ultron.assistant.voice.LanguageDetector
import com.ultron.assistant.voice.WakeWordMatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UltronCoreUnitTest {

    @Test
    fun languageDetectorDetectsScriptsAndMixedText() {
        assertEquals(AssistantLanguage.BENGALI, LanguageDetector.detect("আজকের আবহাওয়া কেমন"))
        assertEquals(AssistantLanguage.HINDI, LanguageDetector.detect("आज का मौसम कैसा है"))
        assertEquals(AssistantLanguage.ENGLISH, LanguageDetector.detect("Open YouTube and search robotics"))
        assertEquals(AssistantLanguage.BENGALI, LanguageDetector.detect("kemon acho bhai"))
        assertEquals(AssistantLanguage.HINDI, LanguageDetector.detect("aaj ka mausam batao"))
    }

    @Test
    fun wakeWordMatcherExtractsCommandsAcrossLanguages() {
        val en = WakeWordMatcher.match("Hey Ultron, open YouTube")
        assertTrue(en.detected)
        assertEquals("open YouTube", en.remainderCommand)

        val bn = WakeWordMatcher.match("আলট্রন টর্চ জ্বালাও")
        assertTrue(bn.detected)
        assertEquals("টর্চ জ্বালাও", bn.remainderCommand)

        val hi = WakeWordMatcher.match("हे अल्ट्रॉन कैमरा खोलो")
        assertTrue(hi.detected)
        assertEquals("कैमरा खोलो", hi.remainderCommand)

        val phonetic = WakeWordMatcher.match("walton open youtube")
        assertTrue(phonetic.detected)
        assertEquals("open youtube", phonetic.remainderCommand)

        val none = WakeWordMatcher.match("what time is it")
        assertFalse(none.detected)
    }

    @Test
    fun ruleBasedIntentParserHandlesDeviceCommandsAndJsonEnvelope() {
        val call = RuleBasedIntentParser.parseQuickCommand("মা-কে কল করো")
        assertTrue(call is ActionIntent.CallPhone)
        assertEquals("মা", (call as ActionIntent.CallPhone).target)

        val yt = RuleBasedIntentParser.parseQuickCommand("ইউটিউবে রবীন্দ্রসঙ্গীত চালাও")
        assertTrue(yt is ActionIntent.YouTubeSearch)

        val smsRead = RuleBasedIntentParser.parseQuickCommand("नए मैसेज पढ़ो")
        assertTrue(smsRead is ActionIntent.ReadSmsAndNotifications)

        val camVideo = RuleBasedIntentParser.parseQuickCommand("ভিডিও রেকর্ড করো")
        assertTrue(camVideo is ActionIntent.CameraCaptureVideo)

        val bnRem = RuleBasedIntentParser.parseQuickCommand("১০ মিনিট পর জল খাওয়া মনে করিয়ে দিও")
        assertTrue(bnRem is ActionIntent.SetReminder)
        assertEquals(10, (bnRem as ActionIntent.SetReminder).delayMinutes)
        assertEquals("জল খাওয়া", bnRem.title)

        val bnWa = RuleBasedIntentParser.parseQuickCommand("রাহুল-কে হোয়াটসঅ্যাপে পাঠাও আমি আসছি")
        assertTrue(bnWa is ActionIntent.SendWhatsApp)
        assertEquals("রাহুল", (bnWa as ActionIntent.SendWhatsApp).recipient)
        assertEquals("আমি আসছি", bnWa.message)

        val llmRaw = """
            Opening WhatsApp now.
            ```action
            {"type":"WHATSAPP","recipient":"Uttam","message":"Hello there"}
            ```
        """.trimIndent()
        val (speech, parsed) = RuleBasedIntentParser.parseLlmEnvelope(llmRaw)
        assertEquals("Opening WhatsApp now.", speech)
        assertNotNull(parsed)
        assertTrue(parsed is ActionIntent.SendWhatsApp)
    }

    @Test
    fun factExtractorStoresPersonalFactsAndRejectsSecrets() {
        val bnFact = FactExtractor.extractFacts("আমার নাম উত্তম")
        assertEquals(1, bnFact.size)
        assertEquals("user_name", bnFact.first().key)
        assertEquals("উত্তম", bnFact.first().value)

        val secret = FactExtractor.extractFacts("Remember my bank password is 12345")
        assertTrue(secret.isEmpty())

        val otp = FactExtractor.extractFacts("My OTP is 448120")
        assertTrue(otp.isEmpty())
    }
}
