package com.paulwebsdev.wakevoice

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val alarm = AlarmStore(context).find(intent.getIntExtra(EXTRA_ID, -1)) ?: return
        if (!alarm.enabled) return
        if (alarm.soundEnabled) runCatching {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            RingtoneManager.getRingtone(context, uri)?.play()
        }
        val prefix = when (alarm.speakingStyle.lowercase()) {
            "energetic" -> "Let's go! "
            "commanding" -> "Listen up. "
            "playful" -> "Hey there! "
            "motivational" -> "You can do this. "
            else -> ""
        }
        AlarmPlaybackService.start(context, prefix + alarm.label + ". " + alarm.nextMessage())
        if (alarm.repeats()) AlarmScheduler(context).schedule(alarm)
    }
    companion object { const val EXTRA_ID = "alarm_id" }
}