package com.paulwebsdev.wakevoice

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val alarm = AlarmStore(context).find(intent.getIntExtra(EXTRA_ID, -1)) ?: return
        if (!alarm.enabled) return
        AlarmHistoryStore(context).add(alarm.id, alarm.label, "TRIGGERED")
        val prefix = when (alarm.speakingStyle.lowercase()) {
            "energetic" -> "Let's go! "
            "commanding" -> "Listen up. "
            "playful" -> "Hey there! "
            "motivational" -> "You can do this. "
            else -> ""
        }
        AlarmPlaybackService.start(context, prefix + alarm.label + ". " + alarm.nextMessage(),
            alarm.id, alarm.soundEnabled, alarm.ringtoneUri, alarm.snoozeMinutes, alarm.recordingPath, alarm.vibrationEnabled, alarm.vibrationPattern, alarm.gradualVolumeEnabled, alarm.flashlightEnabled)
        if (alarm.repeats()) {
            AlarmScheduler(context).schedule(alarm)
        } else if (alarm.scheduledAtMillis != null) {
            val store = AlarmStore(context)
            store.save(store.getAll().map { item -> if (item.id == alarm.id) item.copy(enabled = false) else item })
        }
    }
    companion object { const val EXTRA_ID = "alarm_id" }
}