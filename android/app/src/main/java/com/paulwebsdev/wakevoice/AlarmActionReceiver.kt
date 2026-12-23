package com.paulwebsdev.wakevoice

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

class AlarmActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = if (intent.action == AlarmPlaybackService.ACTION_SNOOZE)
            AlarmPlaybackService.ACTION_SNOOZE else AlarmPlaybackService.ACTION_STOP
        val service = Intent(context, AlarmPlaybackService::class.java).setAction(action)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && action == AlarmPlaybackService.ACTION_SNOOZE)
            context.startForegroundService(service)
        else context.startService(service)
    }
}