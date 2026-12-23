package com.paulwebsdev.wakevoice

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

class AlarmPlaybackService : Service() {
    private var tts: TextToSpeech? = null
    private val channelId = "wakevoice_alarm_playback"

    override fun onCreate() { super.onCreate(); createChannel() }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) { stopPlayback(); return START_NOT_STICKY }
        val message = intent?.getStringExtra(EXTRA_MESSAGE).orEmpty()
        if (message.isBlank()) { stopSelf(startId); return START_NOT_STICKY }
        startForeground(NOTIFICATION_ID, buildNotification(message))
        tts?.stop(); tts?.shutdown()
        tts = TextToSpeech(applicationContext) { status ->
            val engine = tts ?: return@TextToSpeech
            if (status != TextToSpeech.SUCCESS) { stopPlayback(); return@TextToSpeech }
            engine.language = Locale.getDefault()
            engine.setSpeechRate(0.95f); engine.setPitch(1.0f)
            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) = Unit
                override fun onDone(utteranceId: String?) { stopPlayback() }
                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) { stopPlayback() }
                override fun onError(utteranceId: String?, errorCode: Int) { stopPlayback() }
            })
            engine.speak(message, TextToSpeech.QUEUE_FLUSH, null, "wakevoice-alarm-$startId")
        }
        return START_NOT_STICKY
    }

    private fun buildNotification(message: String): Notification {
        val stopIntent = PendingIntent.getService(this, 9001,
            Intent(this, AlarmPlaybackService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val builder = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, channelId)
            else @Suppress("DEPRECATION") Notification.Builder(this)
        return builder.setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("WakeVoice alarm").setContentText(message.take(100))
            .setCategory(Notification.CATEGORY_ALARM).setOngoing(true)
            .addAction(android.R.drawable.ic_media_pause, "Stop", stopIntent).build()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(NotificationChannel(channelId, "Alarm playback",
                NotificationManager.IMPORTANCE_HIGH).apply { description = "Active spoken WakeVoice alarms"; setSound(null, null) })
        }
    }

    private fun stopPlayback() {
        tts?.stop(); tts?.shutdown(); tts = null
        stopForeground(STOP_FOREGROUND_REMOVE); stopSelf()
    }

    override fun onDestroy() { tts?.stop(); tts?.shutdown(); tts = null; super.onDestroy() }
    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val EXTRA_MESSAGE = "spoken_message"
        const val ACTION_STOP = "com.paulwebsdev.wakevoice.STOP_ALARM"
        private const val NOTIFICATION_ID = 4102
        fun start(context: Context, message: String) {
            val intent = Intent(context, AlarmPlaybackService::class.java).putExtra(EXTRA_MESSAGE, message)
            if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(intent) else context.startService(intent)
        }
    }
}