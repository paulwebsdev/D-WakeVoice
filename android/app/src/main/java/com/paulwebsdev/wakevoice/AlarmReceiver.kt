package com.paulwebsdev.wakevoice

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val message = intent.getStringExtra(EXTRA_MESSAGE) ?: "Wake up!"
        val label = intent.getStringExtra(EXTRA_LABEL) ?: "WakeVoice alarm"
        SpeechController.speak(context, "$label. $message")
    }

    companion object {
        const val EXTRA_MESSAGE = "alarm_message"
        const val EXTRA_LABEL = "alarm_label"
    }
}
