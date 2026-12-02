package com.ultron.assistant.ai

import android.content.Context
import android.util.Log
import com.ultron.assistant.model.SkillInfo
import kotlinx.serialization.json.Json

/**
 * Loads Ultron's localized skill definitions from assets/skills/ultron_skills.json
 * (adapted from JARVIS SkillManifestLoader).
 */
class SkillCatalogRepository(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }

    fun loadSkills(): List<SkillInfo> {
        return try {
            val raw = context.assets.open("skills/ultron_skills.json")
                .bufferedReader()
                .use { it.readText() }
            json.decodeFromString<List<SkillInfo>>(raw)
        } catch (e: Exception) {
            Log.e("SkillCatalogRepo", "Failed loading ultron_skills.json", e)
            emptyList()
        }
    }
}
