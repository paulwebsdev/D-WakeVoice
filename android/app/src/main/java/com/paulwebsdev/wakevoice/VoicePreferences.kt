package com.paulwebsdev.wakevoice

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.util.Locale

object VoicePreferences {
    private const val PREFS = "wakevoice_voice_settings"
    private const val KEY_VOICE = "voice_name"
    private const val KEY_RATE = "speech_rate"

    fun voiceName(context: Context): String? = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_VOICE, null)
    fun rate(context: Context): Float = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getFloat(KEY_RATE, 0.95f)
    fun save(context: Context, voiceName: String?, rate: Float) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_VOICE, voiceName).putFloat(KEY_RATE, rate.coerceIn(0.6f, 1.5f)).apply()
    }
    fun apply(context: Context, engine: TextToSpeech) {
        voiceName(context)?.let { name -> engine.voices?.firstOrNull { it.name == name }?.let { engine.voice = it } }
        engine.setSpeechRate(rate(context))
    }
}

@Composable
fun VoiceSettingsDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    var available by remember { mutableStateOf<List<Voice>>(emptyList()) }
    var selected by remember { mutableStateOf(VoicePreferences.voiceName(context) ?: "") }
    var rate by remember { mutableFloatStateOf(VoicePreferences.rate(context)) }
    var engine by remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(context) {
        val holder = arrayOfNulls<TextToSpeech>(1)
        val instance = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val all = holder[0]?.voices?.toList().orEmpty()
                val sameLanguage = all.filter { it.locale.language == Locale.getDefault().language }
                available = (sameLanguage.ifEmpty { all }).sortedBy { it.name }
            }
        }
        holder[0] = instance
        engine = instance
        onDispose { instance.stop(); instance.shutdown(); engine = null }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Voice studio") },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 440.dp).verticalScroll(rememberScrollState())) {
                Text("Choose an installed phone voice. Available voices depend on your device's speech engine.",
                    style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(12.dp))
                if (available.isEmpty()) Text("Loading installed voices…", style = MaterialTheme.typography.bodyMedium)
                available.forEach { voice ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f).padding(vertical = 6.dp)) {
                            Text(voice.name, style = MaterialTheme.typography.bodyMedium)
                            Text(voice.locale.toLanguageTag() + if (voice.isNetworkConnectionRequired) " · Online" else " · Device",
                                style = MaterialTheme.typography.labelSmall)
                        }
                        RadioButton(selected == voice.name, onClick = { selected = voice.name })
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("Speaking speed: ${"%.1f".format(rate)}×")
                Slider(value = rate, onValueChange = { rate = it }, valueRange = 0.6f..1.5f)
                OutlinedButton(onClick = {
                    val tts = engine ?: return@OutlinedButton
                    tts.stop()
                    available.firstOrNull { it.name == selected }?.let { tts.voice = it }
                    tts.setSpeechRate(rate)
                    tts.speak("Hello! This is your WakeVoice voice preview.", TextToSpeech.QUEUE_FLUSH, null, "wakevoice-voice-preview")
                }, modifier = Modifier.fillMaxWidth(), enabled = engine != null) { Text("▶ Preview selected voice") }
            }
        },
        confirmButton = {
            Button(onClick = { VoicePreferences.save(context, selected.ifBlank { null }, rate); onDismiss() }) { Text("Save voice") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
