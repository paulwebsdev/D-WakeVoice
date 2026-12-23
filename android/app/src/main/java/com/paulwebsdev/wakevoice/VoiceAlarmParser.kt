package com.paulwebsdev.wakevoice

import java.util.Calendar
import java.util.Locale

data class VoiceAlarmDraft(
    val hour: Int,
    val minute: Int,
    val label: String = "Voice alarm",
    val tomorrow: Boolean = false,
    val repeatDays: List<Int> = emptyList()
)

/** Small, offline parser for common spoken alarm phrases. Saving always requires user confirmation. */
object VoiceAlarmParser {
    fun parse(command: String): VoiceAlarmDraft? {
        val text = command.lowercase(Locale.ROOT).replace(".", "").trim()
        val time = Regex("""(?:at|for)\s+(\d{1,2})(?::(\d{2}))?\s*(am|pm)?""")
            .find(text) ?: Regex("""\b(\d{1,2}):(\d{2})\s*(am|pm)?\b""").find(text)
            ?: return null
        var hour = time.groupValues[1].toIntOrNull() ?: return null
        val minute = time.groupValues[2].ifBlank { "0" }.toIntOrNull() ?: return null
        val meridiem = time.groupValues[3]
        if (minute !in 0..59) return null
        if (meridiem.isBlank()) {
            // Without AM/PM, accept both 12-hour shorthand and explicit 24-hour times.
            if (hour !in 0..23) return null
        } else {
            if (hour !in 1..12) return null
            if (meridiem == "pm" && hour < 12) hour += 12
            if (meridiem == "am" && hour == 12) hour = 0
        }

        val dayMap = mapOf(
            "monday" to Calendar.MONDAY, "tuesday" to Calendar.TUESDAY,
            "wednesday" to Calendar.WEDNESDAY, "thursday" to Calendar.THURSDAY,
            "friday" to Calendar.FRIDAY, "saturday" to Calendar.SATURDAY,
            "sunday" to Calendar.SUNDAY
        )
        val repeats = dayMap.filterKeys { day -> Regex("""\b$day\b""").containsMatchIn(text) }.values.toList()
        val label = when {
            "wake" in text || "morning" in text -> "Morning alarm"
            "school" in text || "class" in text -> "School alarm"
            "work" in text -> "Work alarm"
            else -> "Voice alarm"
        }
        return VoiceAlarmDraft(hour, minute, label, "tomorrow" in text, repeats)
    }
}
