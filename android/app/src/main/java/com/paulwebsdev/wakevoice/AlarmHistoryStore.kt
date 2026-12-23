package com.paulwebsdev.wakevoice

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class AlarmHistoryEntry(
    val alarmId: Int,
    val label: String,
    val event: String,
    val timestamp: Long
)

class AlarmHistoryStore(context: Context) {
    private val prefs = context.getSharedPreferences("wakevoice_history", Context.MODE_PRIVATE)

    @Synchronized
    fun add(alarmId: Int, label: String, event: String, timestamp: Long = System.currentTimeMillis()) {
        val entries = getAll().toMutableList()
        entries.add(0, AlarmHistoryEntry(alarmId, label.take(80), event, timestamp))
        val array = JSONArray()
        entries.take(100).forEach { entry ->
            array.put(JSONObject().apply {
                put("alarmId", entry.alarmId)
                put("label", entry.label)
                put("event", entry.event)
                put("timestamp", entry.timestamp)
            })
        }
        prefs.edit().putString("entries", array.toString()).apply()
    }

    @Synchronized
    fun getAll(): List<AlarmHistoryEntry> {
        return runCatching {
            val array = JSONArray(prefs.getString("entries", "[]") ?: "[]")
            (0 until array.length()).map { index ->
                val item = array.getJSONObject(index)
                AlarmHistoryEntry(
                    item.optInt("alarmId", -1),
                    item.optString("label", "Alarm"),
                    item.optString("event", "TRIGGERED"),
                    item.optLong("timestamp", 0L)
                )
            }.sortedByDescending { it.timestamp }
        }.getOrDefault(emptyList())
    }

    fun clear() {
        prefs.edit().remove("entries").apply()
    }
}
