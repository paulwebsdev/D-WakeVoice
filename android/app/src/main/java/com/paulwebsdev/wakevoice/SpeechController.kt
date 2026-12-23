package com.paulwebsdev.wakevoice

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

object SpeechController {
    fun speak(context: Context, message: String, rate: Float? = null, pitch: Float = 1.0f) {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context.applicationContext) { status ->
            val tts = engine ?: return@TextToSpeech
            if (status == TextToSpeech.SUCCESS) {
                tts.language = Locale.getDefault()
                VoicePreferences.apply(context, tts)
                rate?.let { tts.setSpeechRate(it.coerceIn(0.5f, 2.0f)) }
                tts.setPitch(pitch.coerceIn(0.5f, 2.0f))
                tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) = Unit
                    override fun onDone(utteranceId: String?) { tts.shutdown() }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) { tts.shutdown() }
                    override fun onError(utteranceId: String?, errorCode: Int) { tts.shutdown() }
                })
                tts.speak(message, TextToSpeech.QUEUE_FLUSH, null, "wakevoice-" + System.currentTimeMillis())
            } else tts.shutdown()
        }
    }
}