package com.paulwebsdev.wakevoice

import android.app.*
import android.content.Context
import android.content.Intent
import android.media.Ringtone
import android.media.RingtoneManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.Vibrator
import android.os.VibrationEffect
import android.speech.tts.TextToSpeech
import java.util.Locale
import java.io.File

class AlarmPlaybackService : Service() {
    private var tts: TextToSpeech? = null
    private var ringtone: Ringtone? = null
    private var recordedPlayer: MediaPlayer? = null
    private var recordingPath: String? = null
    private var message: String = "Wake up!"
    private var alarmId: Int = -1
    private var soundEnabled: Boolean = true
    private var ringtoneUri: String? = null
    private var snoozeMinutes: Int = 5
    private var wakeLock: PowerManager.WakeLock? = null
    private var vibrationEnabled: Boolean = true
    private var vibrationPattern: String = "Standard"
    private var vibrationPattern: String = "Standard"
    private var vibrator: Vibrator? = null
    private val channelId = "wakevoice_alarm_playback"

    override fun onCreate() { super.onCreate(); createChannel() }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> { stopPlayback(); return START_NOT_STICKY }
            ACTION_SNOOZE -> { scheduleSnooze(); stopPlayback(); return START_NOT_STICKY }
        }
        ringtone?.stop(); ringtone = null
        stopVibration()
        runCatching { recordedPlayer?.stop() }; runCatching { recordedPlayer?.release() }; recordedPlayer = null
        tts?.stop(); tts?.shutdown(); tts = null
        message = intent?.getStringExtra(EXTRA_MESSAGE) ?: message
        alarmId = intent?.getIntExtra(EXTRA_ALARM_ID, -1) ?: -1
        soundEnabled = intent?.getBooleanExtra(EXTRA_SOUND_ENABLED, true) ?: true
        ringtoneUri = intent?.getStringExtra(EXTRA_RINGTONE_URI)
        recordingPath = intent?.getStringExtra(EXTRA_RECORDING_PATH)
        vibrationEnabled = intent?.getBooleanExtra(EXTRA_VIBRATION_ENABLED, true) ?: true
        vibrationPattern = intent?.getStringExtra(EXTRA_VIBRATION_PATTERN) ?: "Standard"
        vibrationPattern = intent?.getStringExtra(EXTRA_VIBRATION_PATTERN) ?: "Standard"
        snoozeMinutes = (intent?.getIntExtra(EXTRA_SNOOZE_MINUTES, 5) ?: 5).coerceIn(1, 30)
        startForeground(NOTIFICATION_ID, buildNotification())
        acquireWakeLock()
        showAlarmScreen()
        if (vibrationEnabled) startVibration()
        if (recordingPath != null && File(recordingPath!!).exists()) playRecordedVoice() else speak()
        if (soundEnabled) startRingtone()
        return START_NOT_STICKY
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(NotificationChannel(channelId, "WakeVoice alarms", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Active voice alarms and controls"
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setSound(null, null)
            })
        }
    }

    private fun buildNotification(): Notification {
        val stop = PendingIntent.getBroadcast(this, 9001,
            Intent(this, AlarmActionReceiver::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val snooze = PendingIntent.getBroadcast(this, 9002,
            Intent(this, AlarmActionReceiver::class.java).setAction(ACTION_SNOOZE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val screen = PendingIntent.getActivity(this, 9003,
            Intent(this, RingingActivity::class.java).putExtra(EXTRA_MESSAGE, message)
                .putExtra(EXTRA_SNOOZE_MINUTES, snoozeMinutes)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val builder = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, channelId)
            else @Suppress("DEPRECATION") Notification.Builder(this)
        return builder.setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("WakeVoice alarm").setContentText(message.take(120))
            .setCategory(Notification.CATEGORY_ALARM).setOngoing(true)
            .setVisibility(Notification.VISIBILITY_PUBLIC).setFullScreenIntent(screen, true)
            .addAction(android.R.drawable.ic_media_pause, "Snooze $snoozeMinutes min", snooze)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Dismiss", stop).build()
    }

    private fun showAlarmScreen() {
        runCatching { startActivity(Intent(this, RingingActivity::class.java).putExtra(EXTRA_MESSAGE, message)
            .putExtra(EXTRA_SNOOZE_MINUTES, snoozeMinutes)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)) }
    }

    private fun startVibration() {
        runCatching {
            vibrator = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            if (vibrator?.hasVibrator() == true) {
                val waveform = when (vibrationPattern) {
                    "Pulse" -> longArrayOf(0, 180, 120, 180, 700)
                    "Heartbeat" -> longArrayOf(0, 120, 100, 260, 180, 120, 900)
                    else -> longArrayOf(0, 650, 280, 650, 500)
                }
                vibrator?.vibrate(VibrationEffect.createWaveform(waveform, 0))
            }
        }
    }

    private fun stopVibration() {
        runCatching { vibrator?.cancel() }
        vibrator = null
    }

    private fun startRingtone() {
        val uri = ringtoneUri?.let { runCatching { Uri.parse(it) }.getOrNull() }
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        runCatching {
            ringtone = RingtoneManager.getRingtone(applicationContext, uri)?.also {
                if (Build.VERSION.SDK_INT >= 28) it.isLooping = true
                it.play()
            }
        }
    }

    private fun playRecordedVoice() {
        val path = recordingPath ?: run { speak(); return }
        runCatching {
            recordedPlayer?.release()
            recordedPlayer = MediaPlayer().apply {
                setDataSource(path)
                isLooping = true
                setOnErrorListener { _, _, _ -> stopPlayback(); true }
                prepare()
                start()
            }
        }.onFailure { speak() }
    }

    private fun speak() {
        tts?.stop(); tts?.shutdown()
        tts = TextToSpeech(applicationContext) { status ->
            val engine = tts ?: return@TextToSpeech
            if (status == TextToSpeech.SUCCESS) {
                engine.language = Locale.getDefault()
                VoicePreferences.apply(this, engine)
                engine.setOnUtteranceProgressListener(object : android.speech.tts.UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) = Unit
                    override fun onDone(utteranceId: String?) {
                        if (tts === engine) engine.speak(message, TextToSpeech.QUEUE_ADD, null, "wakevoice-again")
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) { }
                    override fun onError(utteranceId: String?, errorCode: Int) { }
                })
                engine.speak(message, TextToSpeech.QUEUE_FLUSH, null, "wakevoice-first")
            } else stopPlayback()
        }
    }

    private fun scheduleSnooze() {
        val next = Intent(this, AlarmPlaybackService::class.java).apply {
            action = ACTION_START
            putExtra(EXTRA_MESSAGE, message)
            putExtra(EXTRA_ALARM_ID, alarmId)
            putExtra(EXTRA_SOUND_ENABLED, soundEnabled)
            putExtra(EXTRA_RINGTONE_URI, ringtoneUri)
            putExtra(EXTRA_SNOOZE_MINUTES, snoozeMinutes)
            putExtra(EXTRA_RECORDING_PATH, recordingPath)
            putExtra(EXTRA_VIBRATION_ENABLED, vibrationEnabled); putExtra(EXTRA_VIBRATION_PATTERN, vibrationPattern)
            putExtra(EXTRA_VIBRATION_PATTERN, vibrationPattern)
                putExtra(EXTRA_VIBRATION_PATTERN, vibrationPattern)
            putExtra(EXTRA_VIBRATION_PATTERN, vibrationPattern)
        }
        val pending = PendingIntent.getForegroundService(this, 9010, next,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val manager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val triggerAt = System.currentTimeMillis() + snoozeMinutes * 60 * 1000L
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !manager.canScheduleExactAlarms())
                manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            else manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
        }.onFailure {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
        }
    }

    private fun acquireWakeLock() {
        runCatching {
            if (wakeLock?.isHeld != true) {
                val power = getSystemService(Context.POWER_SERVICE) as PowerManager
                wakeLock = power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "WakeVoice:AlarmPlayback").apply {
                    setReferenceCounted(false); acquire(10 * 60 * 1000L)
                }
            }
        }
    }

    private fun releaseWakeLock() {
        runCatching { if (wakeLock?.isHeld == true) wakeLock?.release() }
        wakeLock = null
    }

    private fun stopPlayback() {
        ringtone?.stop(); ringtone = null
        stopVibration()
        runCatching { recordedPlayer?.stop() }; runCatching { recordedPlayer?.release() }; recordedPlayer = null
        tts?.stop(); tts?.shutdown(); tts = null
        releaseWakeLock()
        getSystemService(NotificationManager::class.java).cancel(NOTIFICATION_ID)
        stopForeground(STOP_FOREGROUND_REMOVE); stopSelf()
    }

    override fun onDestroy() { ringtone?.stop(); stopVibration(); runCatching { recordedPlayer?.stop() }; runCatching { recordedPlayer?.release() }; recordedPlayer = null; tts?.stop(); tts?.shutdown(); tts = null; releaseWakeLock(); super.onDestroy() }
    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val EXTRA_MESSAGE = "spoken_message"
        const val EXTRA_ALARM_ID = "alarm_id"
        const val EXTRA_SOUND_ENABLED = "sound_enabled"
        const val EXTRA_RINGTONE_URI = "ringtone_uri"
        const val EXTRA_SNOOZE_MINUTES = "snooze_minutes"
        const val EXTRA_RECORDING_PATH = "recording_path"
        const val EXTRA_VIBRATION_ENABLED = "vibration_enabled"
        const val EXTRA_VIBRATION_PATTERN = "vibration_pattern"
        const val EXTRA_VIBRATION_PATTERN = "vibration_pattern"
        const val ACTION_START = "com.paulwebsdev.wakevoice.START_ALARM"
        const val ACTION_STOP = "com.paulwebsdev.wakevoice.STOP_ALARM"
        const val ACTION_SNOOZE = "com.paulwebsdev.wakevoice.SNOOZE_ALARM"
        private const val NOTIFICATION_ID = 4102
        fun start(context: Context, message: String, alarmId: Int = -1, soundEnabled: Boolean = true,
                  ringtoneUri: String? = null, snoozeMinutes: Int = 5, recordingPath: String? = null,
                  vibrationEnabled: Boolean = true, vibrationPattern: String = "Standard") {
            val intent = Intent(context, AlarmPlaybackService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_MESSAGE, message); putExtra(EXTRA_ALARM_ID, alarmId)
                putExtra(EXTRA_SOUND_ENABLED, soundEnabled); putExtra(EXTRA_RINGTONE_URI, ringtoneUri)
                putExtra(EXTRA_SNOOZE_MINUTES, snoozeMinutes); putExtra(EXTRA_RECORDING_PATH, recordingPath)
                putExtra(EXTRA_VIBRATION_ENABLED, vibrationEnabled)
            }
            if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(intent) else context.startService(intent)
        }
        fun stop(context: Context) {
            context.startService(Intent(context, AlarmPlaybackService::class.java).setAction(ACTION_STOP))
        }
        fun snooze(context: Context) {
            context.startService(Intent(context, AlarmPlaybackService::class.java).setAction(ACTION_SNOOZE))
        }
    }
}