package com.ultron.assistant.ai

import com.ultron.assistant.model.UltronRoutine
import java.util.Locale

/**
 * Matches and breaks down multi-step custom routines adapted from JARVIS CustomRoutineParser & Routines.
 */
object RoutineEngine {

    fun matchRoutine(input: String, routines: List<UltronRoutine>): UltronRoutine? {
        val lower = input.trim().lowercase(Locale.ROOT)
        if (lower.isBlank()) return null
        return routines.firstOrNull { routine ->
            routine.enabled && (
                lower == routine.triggerPhrase.trim().lowercase(Locale.ROOT) ||
                    lower.contains(routine.triggerPhrase.trim().lowercase(Locale.ROOT)) ||
                    lower == routine.name.trim().lowercase(Locale.ROOT)
                )
        }
    }
}
