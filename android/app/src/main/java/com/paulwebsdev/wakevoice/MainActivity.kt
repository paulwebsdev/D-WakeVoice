package com.paulwebsdev.wakevoice

import android.app.TimePickerDialog
import android.os.Bundle
import android.os.Build
import android.Manifest
import android.content.Intent
import android.speech.RecognizerIntent
import android.media.RingtoneManager
import android.net.Uri
import android.content.pm.PackageManager
import android.provider.Settings
import android.app.AlarmManager
import android.app.NotificationManager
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
import kotlinx.coroutines.delay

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
        val appearance = getSharedPreferences("wakevoice_preferences", MODE_PRIVATE)
        setContent {
            var darkMode by remember { mutableStateOf(appearance.getBoolean("dark_mode", false)) }
            MaterialTheme(colorScheme = if (darkMode) darkColorScheme() else lightColorScheme()) {
                WakeVoiceApp(darkMode = darkMode, onToggleDarkMode = {
                    darkMode = !darkMode
                    appearance.edit().putBoolean("dark_mode", darkMode).apply()
                })
            }
        }
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun WakeVoiceApp(darkMode: Boolean, onToggleDarkMode: () -> Unit) {
    val context = LocalContext.current
    val store = remember { AlarmStore(context) }
    val scheduler = remember { AlarmScheduler(context) }
    var alarms by remember { mutableStateOf(store.getAll()) }
    var showCreate by remember { mutableStateOf(false) }
    var showWelcome by remember { mutableStateOf(!context.getSharedPreferences("wakevoice_preferences", android.content.Context.MODE_PRIVATE).getBoolean("onboarding_complete", false)) }
    var showClearDataDialog by remember { mutableStateOf(false) }
    var showVoiceSettings by remember { mutableStateOf(false) }
    var editingAlarm by remember { mutableStateOf<AlarmItem?>(null) }
    var nowMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    var voiceDraft by remember { mutableStateOf<VoiceAlarmDraft?>(null) }
    var voiceError by remember { mutableStateOf<String?>(null) }
    var showWeatherDialog by remember { mutableStateOf(false) }
    var showHistoryDialog by remember { mutableStateOf(false) }
    var showRoutineDialog by remember { mutableStateOf(false) }
    var historyEntries by remember { mutableStateOf(AlarmHistoryStore(context).getAll()) }
    var weatherCity by remember { mutableStateOf(context.getSharedPreferences("wakevoice_preferences", android.content.Context.MODE_PRIVATE).getString("weather_city", "") ?: "") }
    var weatherStatus by remember { mutableStateOf("") }
    var weatherBusy by remember { mutableStateOf(false) }
    fun addRoutine(type: String, hour: Int, minute: Int) {
        val plan = when (type) {
            "Study" -> listOf(
                "Start studying" to "Begin your study session. Put distractions away and focus on one topic.",
                "Take a short break" to "Time for a short break. Stretch, drink water, and rest your eyes.",
                "Return to study" to "Break time is over. Return to your study plan and keep making progress."
            )
            "Workout" -> listOf(
                "Get ready to exercise" to "It's time to prepare for your workout. Get your water and exercise gear.",
                "Start your workout" to "Your workout starts now. Warm up and give it your best effort.",
                "Cool down" to "Time to cool down, stretch gently, and recover."
            )
            else -> listOf(
                "Wake up" to "Good morning. Get up, open the curtains, and start your day.",
                "Get ready" to "Time to get ready. Prepare what you need for the day.",
                "Leave or begin work" to "It's time to begin your main task or leave for the day."
            )
        }
        val repeatDays = listOf(Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY,
            Calendar.THURSDAY, Calendar.FRIDAY, Calendar.SATURDAY, Calendar.SUNDAY)
        val created = plan.mapIndexed { index, pair ->
            val totalMinutes = hour * 60 + minute + index * 30
            AlarmItem(
                id = ((System.currentTimeMillis() + index * 17L) % Int.MAX_VALUE).toInt(),
                hour = (totalMinutes / 60) % 24, minute = totalMinutes % 60,
                label = type + " routine · " + pair.first, message = pair.second,
                category = "Routine", speakingStyle = if (type == "Workout") "Energetic" else "Calm",
                repeatDays = repeatDays
            )
        }
        val updated = alarms + created
        store.save(updated)
        created.forEach { scheduler.schedule(it) }
        alarms = updated.sortedBy { it.hour * 60 + it.minute }
        android.widget.Toast.makeText(context, type + " routine created with 3 daily alarms.", android.widget.Toast.LENGTH_LONG).show()
    }
    val exportBackupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { output ->
                    output.write(store.exportJson().toByteArray(Charsets.UTF_8))
                } ?: error("Could not open the selected file.")
            }.onSuccess {
                android.widget.Toast.makeText(context, "Alarm backup exported.", android.widget.Toast.LENGTH_LONG).show()
            }.onFailure {
                android.widget.Toast.makeText(context, "Backup export failed.", android.widget.Toast.LENGTH_LONG).show()
            }
        }
    }
    val importBackupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("Could not read the selected backup.")
                if (!store.importJson(raw)) error("This file is not a valid WakeVoice alarm backup.")
                alarms.forEach { scheduler.cancel(it) }
                val restored = store.getAll()
                restored.filter { it.enabled }.forEach { scheduler.schedule(it) }
                alarms = restored
            }.onSuccess {
                android.widget.Toast.makeText(context, "Alarm backup restored.", android.widget.Toast.LENGTH_LONG).show()
            }.onFailure { error ->
                android.widget.Toast.makeText(context, error.message ?: "Backup import failed.", android.widget.Toast.LENGTH_LONG).show()
            }
        }
    }
    val voiceAlarmLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (result.resultCode == android.app.Activity.RESULT_OK && !spoken.isNullOrBlank()) {
            voiceDraft = VoiceAlarmParser.parse(spoken)
            if (voiceDraft == null) voiceError = "I couldn't understand the time. Try: Set an alarm for 6:30 AM tomorrow."
        } else if (result.resultCode == android.app.Activity.RESULT_OK) {
            voiceError = "I didn't hear a command. Please try again."
        }
    }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(30_000)
        }
    }
    val date = remember(nowMillis) { SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date(nowMillis)) }
    val nextAlarm = remember(alarms, nowMillis) {
        alarms.filter { it.enabled }.mapNotNull { alarm ->
            nextAlarmTime(alarm, nowMillis)?.let { alarm to it }
        }.minByOrNull { it.second.timeInMillis }
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("WakeVoice", style = MaterialTheme.typography.headlineLarge)
                    Text("Your reminders, spoken your way.", style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TextButton(onClick = onToggleDarkMode) { Text(if (darkMode) "Light mode" else "Dark mode") }
            }
            Spacer(Modifier.height(20.dp))
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(Modifier.padding(20.dp)) {
                    Text(date, style = MaterialTheme.typography.titleMedium)
                    Text(SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(nowMillis)), style = MaterialTheme.typography.displayMedium)
                    Text(if (alarms.any { it.enabled }) "You have ${alarms.count { it.enabled }} active alarm(s)." else "No active alarms yet.")
                    Spacer(Modifier.height(8.dp))
                    if (nextAlarm != null) {
                        val remaining = (nextAlarm.second.timeInMillis - nowMillis).coerceAtLeast(0L)
                        val hours = remaining / 3_600_000
                        val minutes = (remaining % 3_600_000) / 60_000
                        val whenText = if (hours > 0) "${hours}h ${minutes}m" else "${minutes}m"
                        Text("NEXT: ${nextAlarm.first.label} at ${SimpleDateFormat("EEE, hh:mm a", Locale.getDefault()).format(nextAlarm.second.time)} · in $whenText",
                            style = MaterialTheme.typography.bodyMedium)
                    } else {
                        Text("No upcoming alarms. Create one when you're ready.", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            DeviceReadinessCard()
            Spacer(Modifier.height(10.dp))
            AppUpdateCard()
            Spacer(Modifier.height(22.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                Text("Your alarms", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(end = 8.dp))
                TextButton(onClick = { showVoiceSettings = true }) { Text("Voice studio") }
                TextButton(onClick = { historyEntries = AlarmHistoryStore(context).getAll(); showHistoryDialog = true }) { Text("Alarm history") }
                TextButton(onClick = { showRoutineDialog = true }) { Text("Smart routines") }
                TextButton(onClick = { exportBackupLauncher.launch("wakevoice-backup.json") }) { Text("Export backup") }
                TextButton(onClick = { showClearDataDialog = true }) { Text("Clear local data") }
                TextButton(onClick = { importBackupLauncher.launch(arrayOf("application/json", "text/json", "text/plain")) }) { Text("Import backup") }
                TextButton(onClick = {
                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        putExtra(RecognizerIntent.EXTRA_PROMPT, "Say: Set an alarm for 6:30 AM tomorrow")
                    }
                    runCatching { voiceAlarmLauncher.launch(intent) }
                        .onFailure { voiceError = "Speech recognition is not available on this device." }
                }) { Text("Create by voice") }
                TextButton(onClick = {
                    val messages = listOf(
                        "You do not have to do everything today. Just take the next step.",
                        "Your future is built by the small actions you take today.",
                        "Get up, take a breath, and give today your best effort.",
                        "Progress is progress, no matter how small. Keep moving."
                    )
                    SpeechController.speak(context, messages.random())
                }) { Text("Motivate me") }
                TextButton(onClick = {
                    val now = Calendar.getInstance()
                    android.app.TimePickerDialog(context, { _, hour, minute ->
                        val messages = listOf(
                            "A new day is a new opportunity. Get up, focus, and take one meaningful step.",
                            "You are capable of making progress today. Start small and keep going.",
                            "Your goals deserve your effort. Wake up and give today your best.",
                            "Do not wait for perfect conditions. Begin where you are and make today count."
                        )
                        val motivation = AlarmItem(
                            id = (System.currentTimeMillis() % Int.MAX_VALUE).toInt(),
                            hour = hour, minute = minute, label = "Daily motivation",
                            message = messages.first(), messageVariants = messages.drop(1),
                            category = "Motivation", speakingStyle = "Motivational",
                            repeatDays = listOf(Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY,
                                Calendar.THURSDAY, Calendar.FRIDAY, Calendar.SATURDAY, Calendar.SUNDAY)
                        )
                        val updated = alarms.filterNot { it.label == "Daily motivation" && it.category == "Motivation" } + motivation
                        store.save(updated)
                        updated.filter { it.label == "Daily motivation" && it.category == "Motivation" && it.id != motivation.id }
                            .forEach { scheduler.cancel(it) }
                        scheduler.schedule(motivation)
                        alarms = updated.sortedBy { it.hour * 60 + it.minute }
                    }, now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE), false).show()
                }) { Text("Schedule motivation") }
                TextButton(onClick = {
                    val now = Calendar.getInstance()
                    android.app.DatePickerDialog(context, { _, year, month, day ->
                        android.app.TimePickerDialog(context, { _, hour, minute ->
                            val selected = Calendar.getInstance().apply {
                                set(year, month, day, hour, minute, 0)
                                set(Calendar.MILLISECOND, 0)
                            }
                            if (selected.timeInMillis <= System.currentTimeMillis()) {
                                android.widget.Toast.makeText(context, "Choose a future date and time.", android.widget.Toast.LENGTH_LONG).show()
                            } else {
                                val input = android.widget.EditText(context).apply { hint = "e.g. Submit assignment" }
                                android.app.AlertDialog.Builder(context)
                                    .setTitle("What should WakeVoice remind you about?")
                                    .setMessage("Scheduled for " + SimpleDateFormat("EEE, d MMM · hh:mm a", Locale.getDefault()).format(selected.time))
                                    .setView(input)
                                    .setPositiveButton("Save reminder") { _, _ ->
                                        val title = input.text.toString().trim().ifBlank { "Personal reminder" }
                                        val reminder = AlarmItem(
                                            id = (System.currentTimeMillis() % Int.MAX_VALUE).toInt(),
                                            hour = hour, minute = minute, label = title,
                                            message = "Reminder: $title.",
                                            category = "Reminder", speakingStyle = "Calm",
                                            repeatDays = emptyList(), scheduledAtMillis = selected.timeInMillis
                                        )
                                        val saved = alarms + reminder
                                        store.save(saved)
                                        scheduler.schedule(reminder)
                                        alarms = saved.sortedBy { it.hour * 60 + it.minute }
                                        android.widget.Toast.makeText(context, "Date-specific reminder saved.", android.widget.Toast.LENGTH_SHORT).show()
                                    }.setNegativeButton("Cancel", null).show()
                            }
                        }, now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE), false).show()
                    }, now.get(Calendar.YEAR), now.get(Calendar.MONTH), now.get(Calendar.DAY_OF_MONTH)).show()
                }) { Text("Create reminder") }
                TextButton(onClick = { showWeatherDialog = true; weatherStatus = "" }) { Text("Weather briefing") }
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
                                    if (alarm.scheduledAtMillis != null) Text("Scheduled: " + SimpleDateFormat("EEE, d MMM yyyy · hh:mm a", Locale.getDefault()).format(Date(alarm.scheduledAtMillis)), style = MaterialTheme.typography.bodySmall)
                                    Text(alarm.category + " • " + alarm.speakingStyle +
                                        (if (alarm.repeats()) " • Repeats weekly" else " • One time") +
                                        (if (alarm.recordingPath != null) " • My voice" else "") +
                                        (if (alarm.vibrationEnabled) " • " + alarm.vibrationPattern + " vibration" else "") +
                                        (if (alarm.gradualVolumeEnabled) " • Gradual volume" else "") +
                                        (if (alarm.flashlightEnabled) " • Flashlight" else "") +
                                        " • Snooze " + alarm.snoozeMinutes + "m",
                                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                }
                                Switch(checked = alarm.enabled, onCheckedChange = { enabled ->
                                    val changed = alarm.copy(enabled = enabled)
                                    if (enabled) scheduler.schedule(changed) else scheduler.cancel(alarm)
                                    alarms = alarms.map { if (it.id == alarm.id) changed else it }
                                    store.save(alarms)
                                })
                                TextButton(onClick = { editingAlarm = alarm; showCreate = true }) { Text("Edit") }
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
            Button(onClick = { editingAlarm = null; showCreate = true }, modifier = Modifier.fillMaxWidth()) { Text("+  Create an alarm") }
        }
    }
    if (showClearDataDialog) {
        AlertDialog(
            onDismissRequest = { showClearDataDialog = false },
            title = { Text("Clear WakeVoice data?") },
            text = { Text("This permanently deletes saved alarms, personal voice recordings, alarm history and WakeVoice preferences from this phone. Export an alarm backup first if you want to keep your alarm settings. This cannot be undone.") },
            confirmButton = {
                Button(onClick = {
                    alarms.forEach { scheduler.cancel(it) }
                    context.stopService(Intent(context, AlarmPlaybackService::class.java))
                    store.save(emptyList())
                    AlarmHistoryStore(context).clear()
                    VoiceNoteRecorder.stopPreview()
                    java.io.File(context.filesDir, "voice_notes").listFiles()?.forEach { it.delete() }
                    listOf("wakevoice_preferences", "wakevoice_voice_settings", "wakevoice_history")
                        .forEach { name -> context.getSharedPreferences(name, android.content.Context.MODE_PRIVATE).edit().clear().apply() }
                    alarms = emptyList()
                    showClearDataDialog = false
                    android.widget.Toast.makeText(context, "Local WakeVoice data cleared.", android.widget.Toast.LENGTH_LONG).show()
                }) { Text("Delete all local data") }
            },
            dismissButton = { TextButton(onClick = { showClearDataDialog = false }) { Text("Cancel") } }
        )
    }
    if (showWelcome) {
        AlertDialog(
            onDismissRequest = {
                showWelcome = false
                context.getSharedPreferences("wakevoice_preferences", android.content.Context.MODE_PRIVATE)
                    .edit().putBoolean("onboarding_complete", true).apply()
            },
            title = { Text("Welcome to WakeVoice") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Make your reminders personal and hear what matters when it's time to act.")
                    Text("• Create spoken alarms and personal reminders")
                    Text("• Choose installed voices, speed and pitch")
                    Text("• Record your own voice and choose alarm sounds")
                    Text("• Add smart routines and review alarm history")
                    Text("• Export a backup to keep a copy of your alarms")
                    Text("For dependable alarms, allow notifications and exact alarms when Android asks. Battery restrictions may affect delivery on some phones.",
                        style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(onClick = {
                    showWelcome = false
                    context.getSharedPreferences("wakevoice_preferences", android.content.Context.MODE_PRIVATE)
                        .edit().putBoolean("onboarding_complete", true).apply()
                }) { Text("Get started") }
            }
        )
    }
    if (showRoutineDialog) {
        AlertDialog(
            onDismissRequest = { showRoutineDialog = false },
            title = { Text("Create a smart routine") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Choose a routine. WakeVoice will create three repeating alarms, spaced 30 minutes apart, starting at the time you choose.")
                    listOf("Morning", "Study", "Workout").forEach { type ->
                        OutlinedButton(onClick = {
                            showRoutineDialog = false
                            android.app.TimePickerDialog(context, { _, hour, minute ->
                                addRoutine(type, hour, minute)
                            }, if (type == "Study") 17 else 6,
                                if (type == "Study") 0 else 30, false).show()
                        }, modifier = Modifier.fillMaxWidth()) { Text(type + " routine") }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showRoutineDialog = false }) { Text("Cancel") } }
        )
    }
    if (showHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showHistoryDialog = false },
            title = { Text("Alarm history") },
            text = {
                Column(Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text("Recent alarm activity is stored locally on this phone. Up to 100 events are kept.",
                        style = MaterialTheme.typography.bodySmall)
                    if (historyEntries.isEmpty()) {
                        Text("No alarm activity recorded yet.")
                    } else {
                        historyEntries.take(30).forEach { entry ->
                            Column {
                                Text(entry.label, style = MaterialTheme.typography.titleSmall)
                                Text(entry.event.lowercase().replaceFirstChar { it.uppercase() } +
                                    " · " + SimpleDateFormat("EEE, d MMM · hh:mm a", Locale.getDefault()).format(Date(entry.timestamp)),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            HorizontalDivider()
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    AlarmHistoryStore(context).clear()
                    historyEntries = emptyList()
                }) { Text("Clear history") }
            },
            dismissButton = { TextButton(onClick = { showHistoryDialog = false }) { Text("Close") } }
        )
    }
    if (showWeatherDialog) {
        AlertDialog(
            onDismissRequest = { if (!weatherBusy) showWeatherDialog = false },
            title = { Text("Spoken weather briefing") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Enter a city to hear its current weather. WakeVoice uses an online weather service only when you request a briefing; alarms work offline.")
                    OutlinedTextField(value = weatherCity, onValueChange = { weatherCity = it },
                        label = { Text("City (for example, Lagos)") }, singleLine = true)
                    if (weatherStatus.isNotBlank()) Text(weatherStatus, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(enabled = !weatherBusy && weatherCity.isNotBlank(), onClick = {
                    weatherBusy = true
                    weatherStatus = "Getting current weather…"
                    WeatherAssistant.fetch(weatherCity) { result ->
                        weatherBusy = false
                        result.onSuccess { briefing ->
                            weatherStatus = briefing
                            context.getSharedPreferences("wakevoice_preferences", android.content.Context.MODE_PRIVATE)
                                .edit().putString("weather_city", weatherCity.trim()).apply()
                            SpeechController.speak(context, briefing)
                        }.onFailure { error ->
                            weatherStatus = error.message ?: "Weather is unavailable. Check your connection and try again."
                        }
                    }
                }) { Text(if (weatherBusy) "Loading…" else "Speak weather") }
            },
            dismissButton = {
                TextButton(enabled = !weatherBusy, onClick = { showWeatherDialog = false }) { Text("Close") }
            }
        )
    }
    if (voiceError != null) {
        AlertDialog(onDismissRequest = { voiceError = null }, title = { Text("Voice command") },
            text = { Text(voiceError!!) }, confirmButton = { TextButton(onClick = { voiceError = null }) { Text("OK") } })
    }
    voiceDraft?.let { draft ->
        AlertDialog(onDismissRequest = { voiceDraft = null },
            title = { Text("Confirm voice alarm") },
            text = { Text("Create an alarm for %02d:%02d?".format(draft.hour, draft.minute) +
                if (draft.repeatDays.isNotEmpty()) "\nRepeats: " + draft.repeatDays.joinToString()
                else if (draft.tomorrow) "\nScheduled for tomorrow" else "\nScheduled for the next occurrence") },
            confirmButton = { Button(onClick = {
                val scheduledAt = if (draft.tomorrow && draft.repeatDays.isEmpty()) {
                    java.util.Calendar.getInstance().apply {
                        add(java.util.Calendar.DAY_OF_YEAR, 1)
                        set(java.util.Calendar.HOUR_OF_DAY, draft.hour)
                        set(java.util.Calendar.MINUTE, draft.minute)
                        set(java.util.Calendar.SECOND, 0)
                        set(java.util.Calendar.MILLISECOND, 0)
                    }.timeInMillis
                } else null
                val alarm = AlarmItem(id = (System.currentTimeMillis() % Int.MAX_VALUE).toInt(),
                    hour = draft.hour, minute = draft.minute, label = draft.label,
                    message = "It's time for your ${draft.label.lowercase()}.",
                    repeatDays = draft.repeatDays, scheduledAtMillis = scheduledAt)
                val saved = alarms + alarm
                store.save(saved); scheduler.schedule(alarm); alarms = saved.sortedBy { it.hour * 60 + it.minute }
                voiceDraft = null
            }) { Text("Confirm and save") } },
            dismissButton = { TextButton(onClick = { voiceDraft = null }) { Text("Cancel") } })
    }
    if (showVoiceSettings) VoiceSettingsDialog(onDismiss = { showVoiceSettings = false })
    if (showCreate) {
        CreateAlarmDialog(existing = editingAlarm, onDismiss = { showCreate = false; editingAlarm = null }, onSave = { alarm ->
            editingAlarm?.let { old ->
                scheduler.cancel(old)
                if (old.recordingPath != alarm.recordingPath) old.recordingPath?.let { VoiceNoteRecorder.delete(it) }
            }
            val updated = if (editingAlarm == null) alarms + alarm else alarms.map { if (it.id == alarm.id) alarm else it }
            store.save(updated)
            if (alarm.enabled) scheduler.schedule(alarm) else scheduler.cancel(alarm)
            alarms = updated.sortedBy { it.hour * 60 + it.minute }
            showCreate = false
            editingAlarm = null
        })
    }
}


@Composable
private fun DeviceReadinessCard() {
    val context = LocalContext.current
    val alarmManager = remember { context.getSystemService(android.content.Context.ALARM_SERVICE) as AlarmManager }
    val notificationsAllowed = Build.VERSION.SDK_INT < 33 ||
        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    val exactAlarmsAllowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
    val fullScreenAllowed = Build.VERSION.SDK_INT < 34 ||
        context.getSystemService(NotificationManager::class.java).canUseFullScreenIntent()
    val powerManager = remember { context.getSystemService(android.content.Context.POWER_SERVICE) as android.os.PowerManager }
    val batteryUnrestricted = Build.VERSION.SDK_INT < Build.VERSION_CODES.M ||
        powerManager.isIgnoringBatteryOptimizations(context.packageName)
    val allReady = notificationsAllowed && exactAlarmsAllowed
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text("Device readiness", style = MaterialTheme.typography.titleMedium)
            var mathChallenge by remember { mutableStateOf(context.getSharedPreferences("wakevoice_preferences", android.content.Context.MODE_PRIVATE).getBoolean("math_challenge_enabled", false)) }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    Text("Wake-up maths challenge", style = MaterialTheme.typography.bodyMedium)
                    Text("Require a correct answer before dismissing a ringing alarm.", style = MaterialTheme.typography.bodySmall)
                }
                Switch(checked = mathChallenge, onCheckedChange = {
                    mathChallenge = it
                    context.getSharedPreferences("wakevoice_preferences", android.content.Context.MODE_PRIVATE)
                        .edit().putBoolean("math_challenge_enabled", it).apply()
                })
            }
            Text(if (allReady) "Core alarm permissions look ready." else "Check these settings so alarms can alert correctly.",
                style = MaterialTheme.typography.bodySmall)
            ReadinessLine("Notifications", notificationsAllowed, if (notificationsAllowed) "Allowed" else "Not allowed")
            ReadinessLine("Exact alarms", exactAlarmsAllowed, if (exactAlarmsAllowed) "Available" else "Needs permission")
            ReadinessLine("Full-screen alerts", fullScreenAllowed,
                if (fullScreenAllowed) "Available" else "Needs access on Android 14+")
            ReadinessLine("Battery optimisation", batteryUnrestricted,
                if (batteryUnrestricted) "Unrestricted" else "May delay alarms on some phones")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = {
                    val action = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
                        Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM else Settings.ACTION_APPLICATION_DETAILS_SETTINGS
                    runCatching {
                        context.startActivity(Intent(action).apply {
                            if (action == Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                                data = Uri.parse("package:" + context.packageName)
                        })
                    }
                }, modifier = Modifier.weight(1f)) { Text("Alarm access") }
                OutlinedButton(onClick = {
                    runCatching { context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }
                }, modifier = Modifier.weight(1f)) { Text("Battery settings") }
            }
            if (Build.VERSION.SDK_INT >= 34 && !fullScreenAllowed) {
                OutlinedButton(onClick = {
                    runCatching {
                        context.startActivity(Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
                            data = Uri.parse("package:" + context.packageName)
                        })
                    }
                }, modifier = Modifier.fillMaxWidth()) { Text("Enable full-screen alarm alerts") }
            }
            Text("For best reliability, allow notifications, exact alarms and full-screen alerts. If your phone delays alarms, review its battery and background-app settings. WakeVoice cannot turn on a completely powered-off phone.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ReadinessLine(label: String, ready: Boolean, status: String) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Text(status, style = MaterialTheme.typography.labelMedium,
            color = if (ready) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
    }
}

@Composable
private fun CreateAlarmDialog(
    existing: AlarmItem?,
    onDismiss: () -> Unit,
    onSave: (AlarmItem) -> Unit
) {
    val context = LocalContext.current
    var hour by remember(existing?.id) { mutableIntStateOf(existing?.hour ?: 7) }
    var minute by remember(existing?.id) { mutableIntStateOf(existing?.minute ?: 0) }
    var label by remember(existing?.id) { mutableStateOf(existing?.label ?: "Morning reminder") }
    var message by remember(existing?.id) { mutableStateOf(existing?.message ?: "Wake up! It's time to start your day.") }
    var variantsText by remember(existing?.id) { mutableStateOf(existing?.messageVariants?.joinToString(" | ") ?: "") }
    var repeatText by remember(existing?.id) { mutableStateOf(existing?.repeatDays?.joinToString(",") { d ->
        when (d) { Calendar.MONDAY -> "Mon"; Calendar.TUESDAY -> "Tue"; Calendar.WEDNESDAY -> "Wed";
            Calendar.THURSDAY -> "Thu"; Calendar.FRIDAY -> "Fri"; Calendar.SATURDAY -> "Sat"; else -> "Sun" }
    } ?: "") }
    var category by remember(existing?.id) { mutableStateOf(existing?.category ?: "General") }
    var style by remember(existing?.id) { mutableStateOf(existing?.speakingStyle ?: "Calm") }
    var sound by remember(existing?.id) { mutableStateOf(existing?.soundEnabled ?: true) }
    var vibration by remember(existing?.id) { mutableStateOf(existing?.vibrationEnabled ?: true) }
    var vibrationPattern by remember(existing?.id) { mutableStateOf(existing?.vibrationPattern ?: "Standard") }
    var showVibrationPatterns by remember { mutableStateOf(false) }
    var gradualVolume by remember(existing?.id) { mutableStateOf(existing?.gradualVolumeEnabled ?: false) }
    var flashlight by remember(existing?.id) { mutableStateOf(existing?.flashlightEnabled ?: false) }
    var flashlightPermissionMessage by remember { mutableStateOf("") }
    val flashlightPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        flashlight = granted
        flashlightPermissionMessage = if (granted) "Flashlight alert enabled for this alarm." else "Camera permission was not granted; flashlight alert remains off."
    }
    var ringtoneUri by remember(existing?.id) { mutableStateOf(existing?.ringtoneUri) }
    var snoozeText by remember(existing?.id) { mutableStateOf((existing?.snoozeMinutes ?: 5).toString()) }
    var recordingPath by remember(existing?.id) { mutableStateOf(existing?.recordingPath) }
    var isRecording by remember { mutableStateOf(false) }
    var recordingStatus by remember { mutableStateOf(if (existing?.recordingPath != null) "A personal voice recording is attached." else "Optional: record your own spoken message") }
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
    fun discardDraft() {
        if (isRecording) recorder.stopAndDiscard()
        if (recordingPath != existing?.recordingPath) recordingPath?.let { VoiceNoteRecorder.delete(it) }
        VoiceNoteRecorder.stopPreview()
    }

    AlertDialog(
        onDismissRequest = { discardDraft(); onDismiss() },
        title = { Text(if (existing == null) "Create alarm" else "Edit alarm") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState())) {
                OutlinedButton(onClick = {
                    TimePickerDialog(context, { _, h, m -> hour = h; minute = m }, hour, minute, false).show()
                }, modifier = Modifier.fillMaxWidth()) { Text("Alarm time: %02d:%02d".format(hour, minute)) }
                OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Alarm name") }, singleLine = true)
                OutlinedTextField(value = message, onValueChange = { message = it }, label = { Text("What should WakeVoice say?") })
                OutlinedTextField(value = variantsText, onValueChange = { variantsText = it }, label = { Text("Other messages (separate with |)") })
                OutlinedTextField(value = repeatText, onValueChange = { repeatText = it }, label = { Text("Repeat days: Mon, Tue, Wed... (blank = once)") })
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true)
                OutlinedTextField(value = style, onValueChange = { style = it }, label = { Text("Style: Calm, Energetic, Commanding, Playful, Motivational") }, singleLine = true)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Play alarm sound", modifier = Modifier.weight(1f))
                    Switch(checked = sound, onCheckedChange = { sound = it })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Vibration alert")
                        Text("Repeating vibration while the alarm rings", style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(checked = vibration, onCheckedChange = { vibration = it })
                }
                if (vibration) {
                    Box {
                        OutlinedButton(onClick = { showVibrationPatterns = true }, modifier = Modifier.fillMaxWidth()) {
                            Text("Vibration pattern: $vibrationPattern")
                        }
                        DropdownMenu(expanded = showVibrationPatterns, onDismissRequest = { showVibrationPatterns = false }) {
                            listOf("Standard", "Pulse", "Heartbeat").forEach { pattern ->
                                DropdownMenuItem(text = { Text(pattern) }, onClick = {
                                    vibrationPattern = pattern
                                    showVibrationPatterns = false
                                })
                            }
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Gradual volume")
                        Text("Start softly and rise over about 30 seconds", style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(checked = gradualVolume, onCheckedChange = { gradualVolume = it })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Flashlight alert")
                        Text("Blink the phone flash while ringing (if available)", style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(checked = flashlight, onCheckedChange = { enabled ->
                        if (!enabled) flashlight = false
                        else if (context.checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) flashlight = true
                        else flashlightPermission.launch(Manifest.permission.CAMERA)
                    })
                }
                if (flashlightPermissionMessage.isNotBlank()) Text(flashlightPermissionMessage, style = MaterialTheme.typography.bodySmall)
                OutlinedButton(onClick = {
                    val pick = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                        putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                        putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Choose WakeVoice alarm ringtone")
                        putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, ringtoneUri?.let { Uri.parse(it) })
                    }
                    ringtonePicker.launch(pick)
                }, modifier = Modifier.fillMaxWidth()) { Text(if (ringtoneUri == null) "Choose ringtone · Default" else "Change selected ringtone") }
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
                        TextButton(onClick = {
                            if (recordingPath != existing?.recordingPath) recordingPath?.let { VoiceNoteRecorder.delete(it) }
                            VoiceNoteRecorder.stopPreview()
                            recordingPath = null
                            recordingStatus = "Recording removed. Text-to-speech will be used."
                        }) { Text("Clear") }
                    }
                }
                Text("When a recording is attached, WakeVoice plays it instead of its synthetic voice. Recordings stay on this phone.",
                    style = MaterialTheme.typography.bodySmall)
                Text("Repeat-day abbreviations: Mon Tue Wed Thu Fri Sat Sun.", style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(enabled = !isRecording, onClick = {
                val dayMap = mapOf("sun" to Calendar.SUNDAY, "mon" to Calendar.MONDAY, "tue" to Calendar.TUESDAY,
                    "wed" to Calendar.WEDNESDAY, "thu" to Calendar.THURSDAY, "fri" to Calendar.FRIDAY, "sat" to Calendar.SATURDAY)
                val days = repeatText.split(",", " ").mapNotNull { dayMap[it.trim().lowercase().take(3)] }.distinct()
                val variants = variantsText.split("|").map { it.trim() }.filter { it.isNotBlank() }
                val alarm = AlarmItem(
                    id = existing?.id ?: (System.currentTimeMillis() % Int.MAX_VALUE).toInt(),
                    hour = hour, minute = minute, label = label.ifBlank { "Alarm" },
                    message = message.ifBlank { "Wake up!" }, enabled = existing?.enabled ?: true,
                    repeatDays = days, messageVariants = variants, category = category,
                    speakingStyle = style, soundEnabled = sound, ringtoneUri = ringtoneUri,
                    snoozeMinutes = (snoozeText.toIntOrNull() ?: 5).coerceIn(1, 30),
                    recordingPath = recordingPath, vibrationEnabled = vibration, vibrationPattern = vibrationPattern,
                    gradualVolumeEnabled = gradualVolume, flashlightEnabled = flashlight,
                    scheduledAtMillis = existing?.scheduledAtMillis?.let { scheduled ->
                        Calendar.getInstance().apply {
                            timeInMillis = scheduled
                            set(Calendar.HOUR_OF_DAY, hour); set(Calendar.MINUTE, minute)
                            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                        }.timeInMillis
                    }
                )
                onSave(alarm)
            }) { Text(if (existing == null) "Save alarm" else "Save changes") }
        },
        dismissButton = { TextButton(onClick = { discardDraft(); onDismiss() }) { Text("Cancel") } }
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


internal fun nextAlarmTime(alarm: AlarmItem, nowMillis: Long): Calendar? {
    if (!alarm.enabled) return null
    alarm.scheduledAtMillis?.let { exact ->
        if (exact <= nowMillis) return null
        return Calendar.getInstance().apply { timeInMillis = exact }
    }
    val candidate = Calendar.getInstance().apply {
        timeInMillis = nowMillis
        set(Calendar.HOUR_OF_DAY, alarm.hour.coerceIn(0, 23))
        set(Calendar.MINUTE, alarm.minute.coerceIn(0, 59))
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    if (alarm.repeatDays.isEmpty()) {
        if (candidate.timeInMillis <= nowMillis) candidate.add(Calendar.DAY_OF_YEAR, 1)
        return candidate
    }
    for (offset in 0..7) {
        val day = Calendar.getInstance().apply {
            timeInMillis = candidate.timeInMillis
            add(Calendar.DAY_OF_YEAR, offset)
        }
        if (day.get(Calendar.DAY_OF_WEEK) in alarm.repeatDays && day.timeInMillis > nowMillis) return day
    }
    return null
}


@Composable
private fun AppUpdateCard() {
    val context = LocalContext.current
    var checking by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Check whether a newer WakeVoice version is available.") }
    var update by remember { mutableStateOf<WakeVoiceUpdate?>(null) }
    var checked by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        checking = true
        status = "Checking for updates…"
        AppUpdateManager.check(context) { result ->
            checking = false
            checked = true
            result.onSuccess { available ->
                update = available
                status = if (available == null) "You're using the latest available version." else
                    "WakeVoice ${available.versionName} is available. Your alarms and recordings stay on this device."
            }.onFailure { error ->
                status = error.message ?: "Couldn't check for updates. Please try again later."
            }
        }
    }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("App updates", style = MaterialTheme.typography.titleMedium)
            Text(status, style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(
                    enabled = !checking,
                    onClick = {
                        checking = true
                        status = "Checking for updates…"
                        AppUpdateManager.check(context) { result ->
                            checking = false
                            checked = true
                            result.onSuccess { available ->
                                update = available
                                status = if (available == null) "You're using the latest available version." else
                                    "WakeVoice ${available.versionName} is available. Your alarms and recordings stay on this device."
                            }.onFailure { error ->
                                status = error.message ?: "Couldn't check for updates. Please try again later."
                            }
                        }
                    }
                ) { Text(if (checking) "Checking…" else "Check for updates") }
                if (update != null) {
                    Button(onClick = {
                        runCatching { AppUpdateManager.download(context, update!!) }
                            .onSuccess {
                                status = "Update downloading. When it finishes, tap the download notification to install it."
                                update = null
                            }
                            .onFailure { status = it.message ?: "Download could not start." }
                    }) { Text("Download update") }
                }
            }
            if (checked && update == null) {
                Text("Updates are delivered as signed Android installers. Keep WakeVoice installed when applying an update.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
