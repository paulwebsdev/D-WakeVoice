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
import java.io.File

object VoicePreferences {
    private const val PREFS = "wakevoice_voice_settings"
    private const val KEY_VOICE = "voice_name"
    private const val KEY_RATE = "speech_rate"
    private const val KEY_PITCH = "speech_pitch"

    fun voiceName(context: Context): String? = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_VOICE, null)
    fun rate(context: Context): Float = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getFloat(KEY_RATE, 0.95f)
    fun pitch(context: Context): Float = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getFloat(KEY_PITCH, 1.0f)
    fun save(context: Context, voiceName: String?, rate: Float, pitch: Float) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_VOICE, voiceName)
            .putFloat(KEY_RATE, rate.coerceIn(0.6f, 1.5f))
            .putFloat(KEY_PITCH, pitch.coerceIn(0.5f, 2.0f)).apply()
    }
    fun apply(context: Context, engine: TextToSpeech) {
        voiceName(context)?.let { name -> engine.voices?.firstOrNull { it.name == name }?.let { engine.voice = it } }
        engine.setSpeechRate(rate(context))
        engine.setPitch(pitch(context))
    }
}

@Composable
fun VoiceSettingsDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    var available by remember { mutableStateOf<List<Voice>>(emptyList()) }
    var selected by remember { mutableStateOf(VoicePreferences.voiceName(context) ?: "") }
    var rate by remember { mutableFloatStateOf(VoicePreferences.rate(context)) }
    var pitch by remember { mutableFloatStateOf(VoicePreferences.pitch(context)) }
    var engine by remember { mutableStateOf<TextToSpeech?>(null) }
    val recordings = remember { mutableStateListOf<File>() }
    var libraryMessage by remember { mutableStateOf("") }
    fun refreshRecordings() {
        recordings.clear()
        File(context.filesDir, "voice_notes").listFiles()
            ?.filter { it.isFile && it.extension.equals("m4a", ignoreCase = true) }
            ?.sortedByDescending { it.lastModified() }
            ?.let { recordings.addAll(it) }
    }
    LaunchedEffect(Unit) { refreshRecordings() }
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
        onDismissRequest = { VoiceNoteRecorder.stopPreview(); onDismiss() },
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
                Spacer(Modifier.height(8.dp))
                Text("Voice pitch: " + "%.1f".format(pitch) + "×")
                Slider(value = pitch, onValueChange = { pitch = it }, valueRange = 0.5f..2.0f)
                OutlinedButton(onClick = {
                    val tts = engine ?: return@OutlinedButton
                    tts.stop()
                    available.firstOrNull { it.name == selected }?.let { tts.voice = it }
                    tts.setSpeechRate(rate)
                    tts.setPitch(pitch)
                    tts.speak("Hello! This is your WakeVoice voice preview.", TextToSpeech.QUEUE_FLUSH, null, "wakevoice-voice-preview")
                }, modifier = Modifier.fillMaxWidth(), enabled = engine != null) { Text("▶ Preview selected voice") }
                Spacer(Modifier.height(18.dp))
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Text("MY RECORDINGS", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                    TextButton(onClick = { refreshRecordings(); libraryMessage = "" }) { Text("Refresh") }
                }
                Text("Recordings stay in private app storage. Recordings attached to alarms are protected from deletion here.",
                    style = MaterialTheme.typography.bodySmall)
                if (recordings.isEmpty()) {
                    Text("No voice recordings found on this phone.", style = MaterialTheme.typography.bodySmall)
                } else {
                    recordings.forEach { file ->
                        val allAlarms = AlarmStore(context).getAll()
                        val owner = allAlarms.firstOrNull { it.recordingPath == file.absolutePath }
                        var proposedName by remember(file.absolutePath) { mutableStateOf(file.nameWithoutExtension) }
                        Column(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                            Text(file.name, style = MaterialTheme.typography.bodySmall)
                            Text(owner?.let { "Used by: ${it.label}" } ?: "Not attached to an alarm",
                                style = MaterialTheme.typography.labelSmall)
                            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                OutlinedTextField(value = proposedName, onValueChange = { proposedName = it },
                                    modifier = Modifier.weight(1f), singleLine = true, label = { Text("Recording name") })
                                TextButton(onClick = {
                                    val safe = proposedName.trim().replace(Regex("[^A-Za-z0-9_-]"), "_").take(32)
                                    if (safe.isBlank()) {
                                        libraryMessage = "Enter a valid recording name."
                                    } else {
                                        val target = File(file.parentFile, "$safe.m4a")
                                        if (target.exists() && target.absolutePath != file.absolutePath) {
                                            libraryMessage = "A recording with that name already exists."
                                        } else if (target.absolutePath == file.absolutePath || file.renameTo(target)) {
                                            if (owner != null) {
                                                val updated = allAlarms.map { alarm ->
                                                    if (alarm.recordingPath == file.absolutePath) alarm.copy(recordingPath = target.absolutePath) else alarm
                                                }
                                                AlarmStore(context).save(updated)
                                            }
                                            refreshRecordings()
                                            libraryMessage = "Recording renamed."
                                        } else libraryMessage = "Could not rename this recording."
                                    }
                                }) { Text("Rename") }
                                TextButton(onClick = {
                                    runCatching { VoiceNoteRecorder.preview(file.absolutePath); libraryMessage = "Playing ${file.name}" }
                                        .onFailure { libraryMessage = "This recording could not be played." }
                                }) { Text("Play") }
                                TextButton(enabled = owner == null, onClick = {
                                    VoiceNoteRecorder.stopPreview()
                                    runCatching { file.delete() }
                                    refreshRecordings()
                                    libraryMessage = "Unassigned recording deleted."
                                }) { Text("Delete") }
                            }
                        }
                    }
                }
                if (libraryMessage.isNotBlank()) Text(libraryMessage, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary)
            }
        },
        confirmButton = {
            Button(onClick = { VoiceNoteRecorder.stopPreview(); VoicePreferences.save(context, selected.ifBlank { null }, rate, pitch); onDismiss() }) { Text("Save voice") }
        },
        dismissButton = { TextButton(onClick = { VoiceNoteRecorder.stopPreview(); onDismiss() }) { Text("Cancel") } }
    )
}
