package com.paulwebsdev.wakevoice

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class AlarmStore(context: Context) {
    private val prefs = context.getSharedPreferences("wakevoice_alarms", Context.MODE_PRIVATE)
    fun getAll(): List<AlarmItem> {
        val raw = prefs.getString("items", "[]") ?: "[]"
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).map { index ->
                val item = array.getJSONObject(index)
                val days = item.optJSONArray("repeatDays") ?: JSONArray()
                val variants = item.optJSONArray("messageVariants") ?: JSONArray()
                AlarmItem(item.getInt("id"), item.getInt("hour"), item.getInt("minute"),
                    item.optString("label", "Alarm"), item.optString("message", "Wake up!"),
                    item.optBoolean("enabled", true),
                    (0 until days.length()).map { days.getInt(it) },
                    (0 until variants.length()).map { variants.getString(it) },
                    item.optString("category", "General"), item.optString("speakingStyle", "Calm"),
                    item.optBoolean("soundEnabled", true),
                    item.optString("ringtoneUri", "").takeIf { it.isNotBlank() },
                    item.optInt("snoozeMinutes", 5).coerceIn(1, 30),
                    item.optString("recordingPath", "").takeIf { it.isNotBlank() },
                    item.optBoolean("vibrationEnabled", true),
                    item.optString("vibrationPattern", "Standard"),
                    item.optBoolean("gradualVolumeEnabled", false),
                    item.optBoolean("flashlightEnabled", false),
                    item.optLong("scheduledAtMillis", 0L).takeIf { it > 0L })
            }
        }.getOrDefault(emptyList()).sortedBy { it.hour * 60 + it.minute }
    }
    fun exportJson(): String = prefs.getString("items", "[]") ?: "[]"

    fun importJson(raw: String): Boolean {
        return runCatching {
            val array = JSONArray(raw)
            require(array.length() <= 500) { "Backup contains too many alarms." }
            for (index in 0 until array.length()) {
                val item = array.getJSONObject(index)
                require(item.has("id") && item.has("hour") && item.has("minute")) { "Invalid alarm backup." }
                require(item.getInt("hour") in 0..23 && item.getInt("minute") in 0..59) { "Invalid alarm time." }
            }
            prefs.edit().putString("items", array.toString()).commit()
        }.getOrDefault(false)
    }

    fun find(id: Int): AlarmItem? = getAll().firstOrNull { it.id == id }
    fun save(items: List<AlarmItem>) {
        val array = JSONArray()
        items.forEach { alarm -> array.put(JSONObject().apply {
            put("id", alarm.id); put("hour", alarm.hour); put("minute", alarm.minute)
            put("label", alarm.label); put("message", alarm.message); put("enabled", alarm.enabled)
            put("repeatDays", JSONArray(alarm.repeatDays)); put("messageVariants", JSONArray(alarm.messageVariants))
            put("category", alarm.category); put("speakingStyle", alarm.speakingStyle); put("soundEnabled", alarm.soundEnabled)
            put("ringtoneUri", alarm.ringtoneUri ?: ""); put("snoozeMinutes", alarm.snoozeMinutes.coerceIn(1, 30))
            put("recordingPath", alarm.recordingPath ?: ""); put("vibrationEnabled", alarm.vibrationEnabled)
            put("vibrationPattern", alarm.vibrationPattern); put("gradualVolumeEnabled", alarm.gradualVolumeEnabled); put("flashlightEnabled", alarm.flashlightEnabled)
            put("scheduledAtMillis", alarm.scheduledAtMillis ?: JSONObject.NULL)
        }) }
        prefs.edit().putString("items", array.toString()).apply()
    }
}