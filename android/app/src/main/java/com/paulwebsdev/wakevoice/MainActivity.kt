package com.paulwebsdev.wakevoice

import android.app.TimePickerDialog
import android.os.Bundle
import android.os.Build
import android.Manifest
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.content.pm.PackageManager
import android.provider.Settings
import android.app.AlarmManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 7001)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = getSystemService(ALARM_SERVICE) as AlarmManager
            if (!manager.canScheduleExactAlarms()) {
                runCatching { startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)) }
            }
        }
        setContent { MaterialTheme { WakeVoiceApp() } }
    }
}

@Composable
private fun WakeVoiceApp() {
    val context = LocalContext.current
    val store = remember { AlarmStore(context) }
    val scheduler = remember { AlarmScheduler(context) }
    var alarms by remember { mutableStateOf(store.getAll()) }
    var showCreate by remember { mutableStateOf(false) }
    var showVoiceSettings by remember { mutableStateOf(false) }
    var showEdit by remember { mutableStateOf(false) }
    var editingAlarm by remember { mutableStateOf<AlarmItem?>(null) }
    val date = remember { SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date()) }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().padding(20.dp)) {
            Text("WakeVoice", style = MaterialTheme.typography.headlineLarge)
            Text("Your reminders, spoken your way.", style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(20.dp))
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(Modifier.padding(20.dp)) {
                    Text(date, style = MaterialTheme.typography.titleMedium)
                    Text(SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date()), style = MaterialTheme.typography.displayMedium)
                    Text(if (alarms.any { it.enabled }) "You have ${alarms.count { it.enabled }} active alarm(s)." else "No active alarms yet.")
                }
            }
            Spacer(Modifier.height(22.dp))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text("Your alarms", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                TextButton(onClick = { showVoiceSettings = true }) { Text("Voice studio") }
                TextButton(onClick = { SpeechController.speak(context, "Hello! This is WakeVoice. Your voice reminder is working.") }) { Text("Test voice") }
            }
            if (alarms.isEmpty()) {
                Spacer(Modifier.height(20.dp))
                Text("No alarms saved. Create one and let WakeVoice speak your reminder.")
                Spacer(Modifier.weight(1f))
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                    items(alarms, key = { it.id }) { alarm ->
                        Card(Modifier.fillMaxWidth()) {
                            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(alarm.timeText(), style = MaterialTheme.typography.headlineMedium)
                                    Text(alarm.label, style = MaterialTheme.typography.titleMedium)
                                    Text(alarm.message, style = MaterialTheme.typography.bodyMedium)
                                    Text(alarm.category + " • " + alarm.speakingStyle +
                                        (if (alarm.repeats()) " • Repeats weekly" else " • One time") +
                                        (if (alarm.recordingPath != null) " • My voice" else "") +
                                        " • Snooze " + alarm.snoozeMinutes + "m",
                                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                }
                                Switch(checked = alarm.enabled, onCheckedChange = { enabled ->
                                    val changed = alarm.copy(enabled = enabled)
                                    if (enabled) scheduler.schedule(changed) else scheduler.cancel(alarm)
                                    alarms = alarms.map { if (it.id == alarm.id) changed else it }
                                    store.save(alarms)
                                })
                                TextButton(onClick = { editingAlarm = alarm; showEdit = true }) { Text("Edit") }
                                TextButton(onClick = {
                                    scheduler.cancel(alarm)
                                    alarm.recordingPath?.let { VoiceNoteRecorder.delete(it) }
                                    alarms = alarms.filterNot { it.id == alarm.id }
                                    store.save(alarms)
                                }) { Text("Delete") }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Button(onClick = { showCreate = true }, modifier = Modifier.fillMaxWidth()) { Text("+  Create an alarm") }
        }
    }
    if (showVoiceSettings) VoiceSettingsDialog(onDismiss = { showVoiceSettings = false })
    if (showEdit && editingAlarm != null) EditAlarmDialog(alarm = editingAlarm!!, onDismiss = { showEdit = false; editingAlarm = null }, onSave = { changed ->
        val old = editingAlarm!!; scheduler.cancel(old); store.save(alarms.map { if (it.id == changed.id) changed else it }); scheduler.schedule(changed)
        alarms = alarms.map { if (it.id == changed.id) changed else it }; showEdit = false; editingAlarm = null
    })
    if (showCreate) {
        CreateAlarmDialog(onDismiss = { showCreate = false }, onSave = { hour, minute, label, message, variants, days, category, style, sound, ringtoneUri, snoozeMinutes, recordingPath ->
            val alarm = AlarmItem((System.currentTimeMillis() % Int.MAX_VALUE).toInt(), hour, minute,
                label.ifBlank { "Alarm" }, message.ifBlank { "Wake up!" }, repeatDays = days,
                messageVariants = variants, category = category, speakingStyle = style, soundEnabled = sound, ringtoneUri = ringtoneUri, snoozeMinutes = snoozeMinutes, recordingPath = recordingPath)
            val updated = (alarms + alarm).sortedBy { it.hour * 60 + it.minute }
            store.save(updated); scheduler.schedule(alarm); alarms = updated; showCreate = false
        })
    }
}

@Composable
private fun CreateAlarmDialog(
    onDismiss: () -> Unit,
    onSave: (Int, Int, String, String, List<String>, List<Int>, String, String, Boolean, String?, Int, String?) -> Unit
) {
    val context = LocalContext.current
    var hour by remember { mutableIntStateOf(7) }
    var minute by remember { mutableIntStateOf(0) }
    var label by remember { mutableStateOf("Morning reminder") }
    var message by remember { mutableStateOf("Wake up! It's time to start your day.") }
    var variantsText by remember { mutableStateOf("") }
    var repeatText by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("General") }
    var style by remember { mutableStateOf("Calm") }
    var sound by remember { mutableStateOf(true) }
    var ringtoneUri by remember { mutableStateOf<String?>(null) }
    var snoozeText by remember { mutableStateOf("5") }
    var recordingPath by remember { mutableStateOf<String?>(null) }
    var isRecording by remember { mutableStateOf(false) }
    var recordingStatus by remember { mutableStateOf("Optional: record your own spoken message") }
    val recorder = remember { VoiceNoteRecorder(context) }
    val recordingId = remember { (System.currentTimeMillis() % Int.MAX_VALUE).toInt() }
    val audioPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) runCatching { recorder.start(recordingId); isRecording = true; recordingStatus = "Recording… speak clearly, then tap Stop" }
            .onFailure { recordingStatus = "Could not start recording. Check microphone permission." }
        else recordingStatus = "Microphone permission is required to record your voice."
    }
    val ringtonePicker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) ringtoneUri = result.data?.getParcelableExtra<Uri>(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)?.toString()
    }

    AlertDialog(
        onDismissRequest = { if (isRecording) recorder.stopAndDiscard(); recordingPath?.let { VoiceNoteRecorder.delete(it) }; VoiceNoteRecorder.stopPreview(); onDismiss() },
        title = { Text("Create alarm") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState())) {
                OutlinedButton(onClick = {
                    TimePickerDialog(context, { _, h, m -> hour = h; minute = m }, hour, minute, false).show()
                }, modifier = Modifier.fillMaxWidth()) { Text("Alarm time: %02d:%02d".format(hour, minute)) }
                OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Alarm name") }, singleLine = true)
                OutlinedTextField(value = message, onValueChange = { message = it }, label = { Text("What should WakeVoice say?") })
                OutlinedTextField(value = variantsText, onValueChange = { variantsText = it },
                    label = { Text("Other messages (separate with |)") })
                OutlinedTextField(value = repeatText, onValueChange = { repeatText = it },
                    label = { Text("Repeat days: Mon, Tue, Wed... (blank = once)") })
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true)
                OutlinedTextField(value = style, onValueChange = { style = it },
                    label = { Text("Style: Calm, Energetic, Commanding, Playful, Motivational") }, singleLine = true)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Play default alarm sound", modifier = Modifier.weight(1f))
                    Switch(checked = sound, onCheckedChange = { sound = it })
                }
                OutlinedButton(onClick = {
                    val pick = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                        putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                        putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Choose WakeVoice alarm ringtone")
                        putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, ringtoneUri?.let { Uri.parse(it) })
                    }
                    ringtonePicker.launch(pick)
                }, modifier = Modifier.fillMaxWidth()) { Text(if (ringtoneUri == null) "Choose ringtone · Default" else "Ringtone selected · Change") }
                OutlinedTextField(value = snoozeText, onValueChange = { snoozeText = it.filter { ch -> ch.isDigit() }.take(2) },
                    label = { Text("Snooze duration (1–30 minutes)") }, singleLine = true)
                Text("YOUR OWN VOICE", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Text(recordingStatus, style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(onClick = {
                        if (isRecording) {
                            recordingPath = recorder.stop()
                            isRecording = false
                            recordingStatus = if (recordingPath != null) "Your recording is saved on this phone." else "Recording was too short. Please try again."
                        } else if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                            runCatching { recorder.start(recordingId); isRecording = true; recordingStatus = "Recording… speak clearly, then tap Stop" }
                                .onFailure { recordingStatus = "Could not start recording. Please try again." }
                        } else audioPermission.launch(Manifest.permission.RECORD_AUDIO)
                    }, modifier = Modifier.weight(1f)) { Text(if (isRecording) "Stop recording" else "Record my voice") }
                    if (recordingPath != null) {
                        OutlinedButton(onClick = { VoiceNoteRecorder.preview(recordingPath!!) }, modifier = Modifier.weight(1f)) { Text("Preview") }
                        TextButton(onClick = { VoiceNoteRecorder.stopPreview(); recordingPath = null; recordingStatus = "Recording removed. Text-to-speech will be used." }) { Text("Clear") }
                    }
                }
                Text("When a recording is attached, WakeVoice plays it instead of its synthetic voice. Recordings stay on this phone.",
                    style = MaterialTheme.typography.bodySmall)
                Text("Repeat-day abbreviations: Mon Tue Wed Thu Fri Sat Sun. Voice quality depends on your phone's installed speech engine.",
                    style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(enabled = !isRecording, onClick = {
                val dayMap = mapOf("sun" to Calendar.SUNDAY, "mon" to Calendar.MONDAY, "tue" to Calendar.TUESDAY,
                    "wed" to Calendar.WEDNESDAY, "thu" to Calendar.THURSDAY, "fri" to Calendar.FRIDAY, "sat" to Calendar.SATURDAY)
                val days = repeatText.split(",", " ").mapNotNull { dayMap[it.trim().lowercase().take(3)] }.distinct()
                val variants = variantsText.split("|").map { it.trim() }.filter { it.isNotBlank() }
                onSave(hour, minute, label, message, variants, days, category, style, sound, ringtoneUri, (snoozeText.toIntOrNull() ?: 5).coerceIn(1, 30), recordingPath)
            }) { Text("Save alarm") }
        },
        dismissButton = { TextButton(onClick = { if (isRecording) recorder.stopAndDiscard(); recordingPath?.let { VoiceNoteRecorder.delete(it) }; VoiceNoteRecorder.stopPreview(); onDismiss() }) { Text("Cancel") } }
    )
}

@Composable
private fun EditAlarmDialog(alarm: AlarmItem, onDismiss: () -> Unit, onSave: (AlarmItem) -> Unit) {
    val context = LocalContext.current
    var hour by remember(alarm.id) { mutableIntStateOf(alarm.hour) }
    var minute by remember(alarm.id) { mutableIntStateOf(alarm.minute) }
    var label by remember(alarm.id) { mutableStateOf(alarm.label) }
    var message by remember(alarm.id) { mutableStateOf(alarm.message) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit alarm") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = { TimePickerDialog(context, { _, h, m -> hour = h; minute = m }, hour, minute, false).show() },
                    modifier = Modifier.fillMaxWidth()) { Text("Time: %02d:%02d".format(hour, minute)) }
                OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Alarm name") }, singleLine = true)
                OutlinedTextField(value = message, onValueChange = { message = it }, label = { Text("Spoken message") })
            }
        },
        confirmButton = {
            Button(onClick = { onSave(alarm.copy(hour = hour, minute = minute, label = label.ifBlank { "Alarm" }, message = message.ifBlank { "Wake up!" })) }) {
                Text("Save changes")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
