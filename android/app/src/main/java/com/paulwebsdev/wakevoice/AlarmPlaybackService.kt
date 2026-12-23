package com.paulwebsdev.wakevoice

import android.app.*
import android.hardware.camera2.CameraManager
import android.content.Context
import android.content.Intent
import android.media.Ringtone
import android.media.RingtoneManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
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
    private var vibrator: Vibrator? = null
    private var gradualVolumeEnabled: Boolean = false
    private var playbackVolume: Float = 1f
    private var flashlightEnabled: Boolean = false
    private var flashlightOn: Boolean = false
    private var flashCameraId: String? = null
    private val volumeHandler = Handler(Looper.getMainLooper())
    private var volumeRampStartedAt = 0L
    private val flashlightHandler = Handler(Looper.getMainLooper())
    private val flashlightBlink = object : Runnable {
        override fun run() {
            if (!flashlightEnabled) return
            toggleFlashlight()
            flashlightHandler.postDelayed(this, 850L)
        }
    }
    private val volumeRamp = object : Runnable {
        override fun run() {
            if (!gradualVolumeEnabled) return
            if (volumeRampStartedAt == 0L) volumeRampStartedAt = System.currentTimeMillis()
            val fraction = ((System.currentTimeMillis() - volumeRampStartedAt).toFloat() / 30_000f).coerceIn(0f, 1f)
            playbackVolume = 0.15f + 0.85f * fraction
            applyPlaybackVolume()
            if (fraction < 1f) volumeHandler.postDelayed(this, 1_000L)
        }
    }
    private val channelId = "wakevoice_alarm_playback"

    override fun onCreate() { super.onCreate(); createChannel() }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                recordHistory("DISMISSED")
                stopPlayback(); return START_NOT_STICKY
            }
            ACTION_SNOOZE -> {
                recordHistory("SNOOZED")
                scheduleSnooze(intent); stopPlayback(); return START_NOT_STICKY
            }
        }
        volumeHandler.removeCallbacks(volumeRamp)
        ringtone?.stop(); ringtone = null
        volumeHandler.removeCallbacks(volumeRamp)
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
        flashlightEnabled = intent?.getBooleanExtra(EXTRA_FLASHLIGHT_ENABLED, false) ?: false
        gradualVolumeEnabled = intent?.getBooleanExtra(EXTRA_GRADUAL_VOLUME, false) ?: false
        playbackVolume = if (gradualVolumeEnabled) 0.15f else 1f
        snoozeMinutes = (intent?.getIntExtra(EXTRA_SNOOZE_MINUTES, 5) ?: 5).coerceIn(1, 30)
        startForeground(NOTIFICATION_ID, buildNotification())
        acquireWakeLock()
        showAlarmScreen()
        if (vibrationEnabled) startVibration()
        startFlashlight()
        if (recordingPath != null && File(recordingPath!!).exists()) playRecordedVoice() else speak()
        if (soundEnabled) startRingtone()
        startVolumeRamp()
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
            .apply {
                val challengeEnabled = getSharedPreferences("wakevoice_preferences", MODE_PRIVATE)
                    .getBoolean("math_challenge_enabled", false)
                if (!challengeEnabled) addAction(android.R.drawable.ic_menu_close_clear_cancel, "Dismiss", stop)
            }.build()
    }

    private fun showAlarmScreen() {
        runCatching { startActivity(Intent(this, RingingActivity::class.java).putExtra(EXTRA_MESSAGE, message)
            .putExtra(EXTRA_SNOOZE_MINUTES, snoozeMinutes)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)) }
    }

    private fun startFlashlight() {
        flashlightHandler.removeCallbacks(flashlightBlink)
        flashlightOn = false
        flashCameraId = null
        if (!flashlightEnabled || checkSelfPermission(android.Manifest.permission.CAMERA) != android.content.pm.PackageManager.PERMISSION_GRANTED) return
        runCatching {
            val manager = getSystemService(Context.CAMERA_SERVICE) as CameraManager
            flashCameraId = manager.cameraIdList.firstOrNull { id -> manager.getCameraCharacteristics(id)
                .get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE) == true }
            if (flashCameraId != null) flashlightHandler.post(flashlightBlink)
        }
    }

    private fun toggleFlashlight() {
        val id = flashCameraId ?: return
        runCatching {
            val manager = getSystemService(Context.CAMERA_SERVICE) as CameraManager
            flashlightOn = !flashlightOn
            manager.setTorchMode(id, flashlightOn)
        }.onFailure { flashlightEnabled = false; flashlightHandler.removeCallbacks(flashlightBlink) }
    }

    private fun stopFlashlight() {
        flashlightHandler.removeCallbacks(flashlightBlink)
        val id = flashCameraId
        if (id != null && flashlightOn) runCatching {
            (getSystemService(Context.CAMERA_SERVICE) as CameraManager).setTorchMode(id, false)
        }
        flashlightOn = false
        flashCameraId = null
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

    private fun startVolumeRamp() {
        volumeHandler.removeCallbacks(volumeRamp)
        volumeRampStartedAt = 0L
        if (gradualVolumeEnabled) {
            playbackVolume = 0.15f
            applyPlaybackVolume()
            volumeHandler.post(volumeRamp)
        } else {
            playbackVolume = 1f
            applyPlaybackVolume()
        }
    }

    private fun applyPlaybackVolume() {
        if (Build.VERSION.SDK_INT >= 28) runCatching { ringtone?.volume = playbackVolume }
        runCatching { recordedPlayer?.setVolume(playbackVolume, playbackVolume) }
    }

    private fun speechParameters(): Bundle = Bundle().apply {
        putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, playbackVolume)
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
                        if (tts === engine) engine.speak(message, TextToSpeech.QUEUE_ADD, speechParameters(), "wakevoice-again")
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) { }
                    override fun onError(utteranceId: String?, errorCode: Int) { }
                })
                engine.speak(message, TextToSpeech.QUEUE_FLUSH, speechParameters(), "wakevoice-first")
            } else stopPlayback()
        }
    }

    private fun scheduleSnooze(actionIntent: Intent? = null) {
        val next = Intent(this, AlarmPlaybackService::class.java).apply {
            action = ACTION_START
            putExtra(EXTRA_MESSAGE, message)
            putExtra(EXTRA_ALARM_ID, alarmId)
            putExtra(EXTRA_SOUND_ENABLED, soundEnabled)
            putExtra(EXTRA_RINGTONE_URI, ringtoneUri)
            putExtra(EXTRA_SNOOZE_MINUTES, snoozeMinutes)
            putExtra(EXTRA_RECORDING_PATH, recordingPath)
            putExtra(EXTRA_VIBRATION_ENABLED, vibrationEnabled)
            putExtra(EXTRA_VIBRATION_PATTERN, vibrationPattern)
            putExtra(EXTRA_GRADUAL_VOLUME, gradualVolumeEnabled)
            putExtra(EXTRA_FLASHLIGHT_ENABLED, flashlightEnabled)
            }
        val overrideMinutes = actionIntent?.getIntExtra(EXTRA_SNOOZE_OVERRIDE, -1) ?: -1
        val delayMinutes = if (overrideMinutes in 1..30) overrideMinutes else snoozeMinutes
        val pending = PendingIntent.getForegroundService(this, 9010, next,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val manager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val triggerAt = System.currentTimeMillis() + delayMinutes * 60 * 1000L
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

    private fun recordHistory(event: String) {
        val alarm = AlarmStore(this).find(alarmId)
        AlarmHistoryStore(this).add(alarmId, alarm?.label ?: message.take(80), event)
    }

    private fun stopPlayback() {
        volumeHandler.removeCallbacks(volumeRamp)
        volumeRampStartedAt = 0L
        stopFlashlight()
        ringtone?.stop(); ringtone = null
        stopVibration()
        runCatching { recordedPlayer?.stop() }; runCatching { recordedPlayer?.release() }; recordedPlayer = null
        tts?.stop(); tts?.shutdown(); tts = null
        releaseWakeLock()
        getSystemService(NotificationManager::class.java).cancel(NOTIFICATION_ID)
        stopForeground(STOP_FOREGROUND_REMOVE); stopSelf()
    }

    override fun onDestroy() { volumeHandler.removeCallbacks(volumeRamp); stopFlashlight(); ringtone?.stop(); stopVibration(); runCatching { recordedPlayer?.stop() }; runCatching { recordedPlayer?.release() }; recordedPlayer = null; tts?.stop(); tts?.shutdown(); tts = null; releaseWakeLock(); super.onDestroy() }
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
        const val EXTRA_GRADUAL_VOLUME = "gradual_volume_enabled"
        const val EXTRA_FLASHLIGHT_ENABLED = "flashlight_enabled"
        const val EXTRA_SNOOZE_OVERRIDE = "snooze_override"
        const val ACTION_START = "com.paulwebsdev.wakevoice.START_ALARM"
        const val ACTION_STOP = "com.paulwebsdev.wakevoice.STOP_ALARM"
        const val ACTION_SNOOZE = "com.paulwebsdev.wakevoice.SNOOZE_ALARM"
        private const val NOTIFICATION_ID = 4102
        fun start(context: Context, message: String, alarmId: Int = -1, soundEnabled: Boolean = true,
                  ringtoneUri: String? = null, snoozeMinutes: Int = 5, recordingPath: String? = null,
                  vibrationEnabled: Boolean = true, vibrationPattern: String = "Standard",
                  gradualVolumeEnabled: Boolean = false, flashlightEnabled: Boolean = false) {
            val intent = Intent(context, AlarmPlaybackService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_MESSAGE, message); putExtra(EXTRA_ALARM_ID, alarmId)
                putExtra(EXTRA_SOUND_ENABLED, soundEnabled); putExtra(EXTRA_RINGTONE_URI, ringtoneUri)
                putExtra(EXTRA_SNOOZE_MINUTES, snoozeMinutes); putExtra(EXTRA_RECORDING_PATH, recordingPath)
                putExtra(EXTRA_VIBRATION_ENABLED, vibrationEnabled)
                putExtra(EXTRA_VIBRATION_PATTERN, vibrationPattern)
                putExtra(EXTRA_GRADUAL_VOLUME, gradualVolumeEnabled)
                putExtra(EXTRA_FLASHLIGHT_ENABLED, flashlightEnabled)
            }
            if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(intent) else context.startService(intent)
        }
        fun stop(context: Context) {
            context.startService(Intent(context, AlarmPlaybackService::class.java).setAction(ACTION_STOP))
        }
        fun snooze(context: Context, minutes: Int? = null) {
            val intent = Intent(context, AlarmPlaybackService::class.java).setAction(ACTION_SNOOZE)
            if (minutes != null) intent.putExtra(EXTRA_SNOOZE_OVERRIDE, minutes.coerceIn(1, 30))
            context.startService(intent)
        }
    }
}