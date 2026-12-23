package com.paulwebsdev.wakevoice

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class AlarmActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = if (intent.action == AlarmPlaybackService.ACTION_SNOOZE)
            AlarmPlaybackService.ACTION_SNOOZE else AlarmPlaybackService.ACTION_STOP
        // The playback service is already running in the foreground while this notification is visible.
        context.startService(Intent(context, AlarmPlaybackService::class.java).setAction(action))
    }
}