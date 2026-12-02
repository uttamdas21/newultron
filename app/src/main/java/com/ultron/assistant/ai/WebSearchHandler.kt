package com.ultron.assistant.ai

import android.net.Uri
import android.util.Log
import com.ultron.assistant.model.AssistantLanguage
import com.ultron.assistant.model.TelemetrySnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Keyless live web intelligence handler adapted from JARVIS knowledge, weather, news, and web_answer skills.
 * Fetches Wikipedia summaries, DuckDuckGo instant answers, Open-Meteo weather, and Google News RSS.
 */
class WebSearchHandler {

    companion object {
        private const val TAG = "WebSearchHandler"
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    suspend fun fetchInstantAnswer(query: String, language: AssistantLanguage): String =
        withContext(Dispatchers.IO) {
            val trimmed = query.trim()
            if (trimmed.isBlank()) return@withContext ""

            val wiki = fetchWikipediaSummary(trimmed, language)
            if (wiki.isNotBlank()) return@withContext wiki

            val ddg = fetchDuckDuckGoAnswer(trimmed)
            if (ddg.isNotBlank()) return@withContext ddg

            ""
        }

    suspend fun fetchWeather(city: String, language: AssistantLanguage): String =
        withContext(Dispatchers.IO) {
            val targetCity = city.trim().ifBlank { "Kolkata" }
            try {
                val geoUrl =
                    "https://geocoding-api.open-meteo.com/v1/search?name=${Uri.encode(targetCity)}&count=1&language=en&format=json"
                val geoJson = getJsonObject(geoUrl)
                val first = geoJson?.optJSONArray("results")?.optJSONObject(0)
                    ?: return@withContext localizedWeatherUnavailable(targetCity, language)

                val name = first.optString("name", targetCity)
                val lat = first.optDouble("latitude")
                val lon = first.optDouble("longitude")
                val weatherUrl =
                    "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,relative_humidity_2m,wind_speed_10m,weather_code&timezone=auto"
                val weatherJson = getJsonObject(weatherUrl)
                val current = weatherJson?.optJSONObject("current")
                    ?: return@withContext localizedWeatherUnavailable(name, language)

                val temp = current.optDouble("temperature_2m", 0.0)
                val humidity = current.optInt("relative_humidity_2m", 0)
                val wind = current.optDouble("wind_speed_10m", 0.0)

                when (language.resolvedUiLanguage()) {
                    AssistantLanguage.BENGALI ->
                        "$name-এর বর্তমান তাপমাত্রা $temp°C, আর্দ্রতা $humidity% এবং বাতাসের গতি $wind কিমি/ঘণ্টা।"
                    AssistantLanguage.HINDI ->
                        "$name का वर्तमान तापमान $temp°C, नमी $humidity% और हवा की गति $wind किमी/घंटा है।"
                    else ->
                        "Current weather in $name: $temp°C, humidity $humidity%, wind $wind km/h."
                }
            } catch (e: Exception) {
                Log.w(TAG, "Weather lookup failed", e)
                localizedWeatherUnavailable(targetCity, language)
            }
        }

    suspend fun fetchTopHeadlines(language: AssistantLanguage, limit: Int = 4): List<String> =
        withContext(Dispatchers.IO) {
            val rssUrl = when (language.resolvedUiLanguage()) {
                AssistantLanguage.BENGALI -> "https://news.google.com/rss?hl=bn&gl=IN&ceid=IN:bn"
                AssistantLanguage.HINDI -> "https://news.google.com/rss?hl=hi&gl=IN&ceid=IN:hi"
                else -> "https://news.google.com/rss?hl=en-IN&gl=IN&ceid=IN:en"
            }
            try {
                val xml = getText(rssUrl) ?: return@withContext emptyList()
                val titleRegex = Regex("""<item>[\s\S]*?<title>(?:<!\[CDATA\[)?(.*?)(?:\]\]>)?</title>""")
                titleRegex.findAll(xml)
                    .map { decodeBasicEntities(it.groupValues[1].trim()) }
                    .filter { it.isNotBlank() }
                    .take(limit)
                    .toList()
            } catch (e: Exception) {
                Log.w(TAG, "News RSS fetch failed", e)
                emptyList()
            }
        }

    suspend fun buildSituationAnalysis(
        language: AssistantLanguage,
        city: String,
        telemetry: TelemetrySnapshot
    ): String {
        val weather = if (telemetry.isOnline) fetchWeather(city, language) else ""
        val news = if (telemetry.isOnline) fetchTopHeadlines(language, limit = 3) else emptyList()

        return buildString {
            when (language.resolvedUiLanguage()) {
                AssistantLanguage.BENGALI -> {
                    appendLine("• ডিভাইস: ব্যাটারি ${telemetry.batteryPercent}%, RAM ${telemetry.ramUsedPercent}%, নেটওয়ার্ক ${telemetry.networkLabel}")
                    if (weather.isNotBlank()) appendLine("• আবহাওয়া: $weather")
                    if (news.isNotEmpty()) {
                        appendLine("• শীর্ষ খবর:")
                        news.forEachIndexed { i, h -> appendLine("  ${i + 1}. $h") }
                    } else if (!telemetry.isOnline) {
                        appendLine("• ইন্টারনেট অফলাইন থাকায় লাইভ খবর লোড করা যায়নি।")
                    }
                }
                AssistantLanguage.HINDI -> {
                    appendLine("• डिवाइस: बैटरी ${telemetry.batteryPercent}%, RAM ${telemetry.ramUsedPercent}%, नेटवर्क ${telemetry.networkLabel}")
                    if (weather.isNotBlank()) appendLine("• मौसम: $weather")
                    if (news.isNotEmpty()) {
                        appendLine("• मुख्य समाचार:")
                        news.forEachIndexed { i, h -> appendLine("  ${i + 1}. $h") }
                    } else if (!telemetry.isOnline) {
                        appendLine("• इंटरनेट ऑफ़लाइन होने के कारण ताज़ा खबरें लोड नहीं हो सकीं।")
                    }
                }
                else -> {
                    appendLine("• Device: Battery ${telemetry.batteryPercent}%, RAM ${telemetry.ramUsedPercent}%, Network ${telemetry.networkLabel}")
                    if (weather.isNotBlank()) appendLine("• Weather: $weather")
                    if (news.isNotEmpty()) {
                        appendLine("• Top Headlines:")
                        news.forEachIndexed { i, h -> appendLine("  ${i + 1}. $h") }
                    } else if (!telemetry.isOnline) {
                        appendLine("• Device is offline; live web analysis unavailable.")
                    }
                }
            }
        }.trim()
    }

    private fun fetchWikipediaSummary(query: String, language: AssistantLanguage): String {
        val wikiLang = when (language.resolvedUiLanguage()) {
            AssistantLanguage.BENGALI -> "bn"
            AssistantLanguage.HINDI -> "hi"
            else -> "en"
        }
        val langsToTry = listOf(wikiLang, "en").distinct()
        for (lang in langsToTry) {
            try {
                val searchUrl =
                    "https://$lang.wikipedia.org/w/api.php?action=opensearch&search=${Uri.encode(query)}&limit=1&format=json"
                val arrText = getText(searchUrl) ?: continue
                val arr = JSONArray(arrText)
                val titles = arr.optJSONArray(1)
                val bestTitle = titles?.optString(0)?.takeIf { it.isNotBlank() } ?: continue
                val summaryUrl =
                    "https://$lang.wikipedia.org/api/rest_v1/page/summary/${Uri.encode(bestTitle)}"
                val summaryObj = getJsonObject(summaryUrl) ?: continue
                val extract = summaryObj.optString("extract").trim()
                if (extract.isNotBlank()) {
                    return extract.take(420)
                }
            } catch (_: Exception) {
            }
        }
        return ""
    }

    private fun fetchDuckDuckGoAnswer(query: String): String {
        return try {
            val url = "https://api.duckduckgo.com/?q=${Uri.encode(query)}&format=json&no_html=1&skip_disambig=1"
            val obj = getJsonObject(url) ?: return ""
            obj.optString("AbstractText").trim()
                .ifBlank { obj.optString("Answer").trim() }
                .ifBlank {
                    val related = obj.optJSONArray("RelatedTopics")
                    related?.optJSONObject(0)?.optString("Text")?.trim().orEmpty()
                }
        } catch (_: Exception) {
            ""
        }
    }

    private fun getJsonObject(url: String): JSONObject? {
        val body = getText(url) ?: return null
        return runCatching { JSONObject(body) }.getOrNull()
    }

    private fun getText(url: String): String? {
        val req = Request.Builder()
            .url(url)
            .addHeader("User-Agent", "ULTRON-Android-Assistant/1.0")
            .build()
        return client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) null else resp.body?.string()
        }
    }

    private fun localizedWeatherUnavailable(city: String, language: AssistantLanguage): String =
        when (language.resolvedUiLanguage()) {
            AssistantLanguage.BENGALI -> "$city-এর আবহাওয়ার তথ্য এই মুহূর্তে পাওয়া যায়নি।"
            AssistantLanguage.HINDI -> "$city का मौसम इस समय उपलब्ध नहीं है।"
            else -> "Weather data for $city is currently unavailable."
        }

    private fun decodeBasicEntities(s: String): String = s
        .replace("&amp;", "&")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
}
