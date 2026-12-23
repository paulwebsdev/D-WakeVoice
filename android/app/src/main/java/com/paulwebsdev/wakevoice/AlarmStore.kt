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
                AlarmItem(
                    id = item.getInt("id"),
                    hour = item.getInt("hour"),
                    minute = item.getInt("minute"),
                    label = item.optString("label", "Alarm"),
                    message = item.optString("message", "Wake up!"),
                    enabled = item.optBoolean("enabled", true)
                )
            }
        }.getOrDefault(emptyList()).sortedBy { it.hour * 60 + it.minute }
    }

    fun save(items: List<AlarmItem>) {
        val array = JSONArray()
        items.forEach { alarm ->
            array.put(JSONObject().apply {
                put("id", alarm.id)
                put("hour", alarm.hour)
                put("minute", alarm.minute)
                put("label", alarm.label)
                put("message", alarm.message)
                put("enabled", alarm.enabled)
            })
        }
        prefs.edit().putString("items", array.toString()).apply()
    }
}
