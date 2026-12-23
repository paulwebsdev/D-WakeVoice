package com.paulwebsdev.wakevoice

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

object SpeechController {
    fun speak(context: Context, message: String, onReady: (() -> Unit)? = null) {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context.applicationContext) { status ->
            val tts = engine ?: return@TextToSpeech
            if (status == TextToSpeech.SUCCESS) {
                tts.language = Locale.getDefault()
                tts.setSpeechRate(0.95f)
                tts.speak(message, TextToSpeech.QUEUE_FLUSH, null, "wakevoice-${System.currentTimeMillis()}")
                onReady?.invoke()
            } else {
                tts.shutdown()
            }
        }
    }
}
