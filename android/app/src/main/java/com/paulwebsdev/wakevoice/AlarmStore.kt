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
            require(raw.length <= 1_000_000) { "Backup file is too large." }
            val trimmed = raw.trim()
            val source = if (trimmed.startsWith("[")) JSONArray(trimmed)
                else JSONObject(trimmed).getJSONArray("alarms")
            require(source.length() <= 500) { "Backup contains too many alarms." }
            val normalized = JSONArray()
            val usedIds = mutableSetOf<Int>()
            for (index in 0 until source.length()) {
                val item = source.getJSONObject(index)
                val converted = if (item.has("hour") && item.has("minute")) {
                    JSONObject(item.toString())
                } else {
                    val parts = item.optString("time", "").split(":")
                    require(parts.size == 2) { "Invalid alarm time." }
                    val hour = parts[0].toIntOrNull() ?: error("Invalid alarm hour.")
                    val minute = parts[1].toIntOrNull() ?: error("Invalid alarm minute.")
                    val webDays = item.optJSONArray("days") ?: JSONArray()
                    val dayValues = (0 until webDays.length()).map { webDays.getInt(it) }
                    require(dayValues.all { it in 0..6 }) { "Invalid repeat days." }
                    val androidDays = dayValues.map { it + 1 }
                    val rawId = item.opt("id")
                    val id = (rawId as? Number)?.toInt()
                        ?: (rawId?.toString()?.hashCode()?.and(Int.MAX_VALUE) ?: 0)
                    JSONObject().apply {
                        put("id", if (id == 0) index + 1 else id)
                        put("hour", hour); put("minute", minute)
                        put("label", item.optString("label", "Alarm"))
                        put("message", item.optString("message", "Wake up!"))
                        put("enabled", item.optBoolean("enabled", true))
                        put("repeatDays", JSONArray(androidDays))
                        put("messageVariants", item.optJSONArray("variants") ?: JSONArray())
                        put("category", item.optString("category", "General"))
                        put("speakingStyle", "Calm")
                        put("soundEnabled", true)
                        put("snoozeMinutes", 5)
                        put("vibrationEnabled", true)
                    }
                }
                val id = converted.getInt("id")
                val hour = converted.getInt("hour")
                val minute = converted.getInt("minute")
                require(hour in 0..23 && minute in 0..59) { "Invalid alarm time." }
                require(id > 0 && usedIds.add(id)) { "Duplicate or invalid alarm ID." }
                normalized.put(converted)
            }
            prefs.edit().putString("items", normalized.toString()).commit()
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