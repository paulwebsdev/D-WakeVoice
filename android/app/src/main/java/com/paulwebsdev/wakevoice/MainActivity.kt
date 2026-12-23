package com.paulwebsdev.wakevoice

import android.app.TimePickerDialog
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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
    val date = remember { SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date()) }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().padding(20.dp)) {
            Text("WakeVoice", style = MaterialTheme.typography.headlineLarge)
            Text("Your reminders, spoken your way.", style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(20.dp))
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(Modifier.padding(20.dp)) {
                    Text(date, style = MaterialTheme.typography.titleMedium)
                    Text(SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date()),
                        style = MaterialTheme.typography.displayMedium)
                    Text(if (alarms.any { it.enabled }) "You have ${alarms.count { it.enabled }} active alarm(s)." else "No active alarms yet.")
                }
            }
            Spacer(Modifier.height(22.dp))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text("Your alarms", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                TextButton(onClick = { SpeechController.speak(context, "Hello! This is WakeVoice. Your voice reminder is working.") }) {
                    Text("Test voice")
                }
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
                                    Text(alarm.message, style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(checked = alarm.enabled, onCheckedChange = { enabled ->
                                    if (enabled) scheduler.schedule(alarm.copy(enabled = true)) else scheduler.cancel(alarm)
                                    alarms = alarms.map { if (it.id == alarm.id) it.copy(enabled = enabled) else it }
                                    store.save(alarms)
                                })
                                TextButton(onClick = {
                                    scheduler.cancel(alarm)
                                    alarms = alarms.filterNot { it.id == alarm.id }
                                    store.save(alarms)
                                }) { Text("Delete") }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Button(onClick = { showCreate = true }, modifier = Modifier.fillMaxWidth()) {
                Text("+  Create an alarm")
            }
        }
    }

    if (showCreate) {
        CreateAlarmDialog(onDismiss = { showCreate = false }, onSave = { hour, minute, label, message ->
            val alarm = AlarmItem((System.currentTimeMillis() % Int.MAX_VALUE).toInt(), hour, minute,
                label.ifBlank { "Alarm" }, message.ifBlank { "Wake up!" })
            val updated = (alarms + alarm).sortedBy { it.hour * 60 + it.minute }
            store.save(updated)
            scheduler.schedule(alarm)
            alarms = updated
            showCreate = false
        })
    }
}

@Composable
private fun CreateAlarmDialog(onDismiss: () -> Unit, onSave: (Int, Int, String, String) -> Unit) {
    val context = LocalContext.current
    var hour by remember { mutableIntStateOf(7) }
    var minute by remember { mutableIntStateOf(0) }
    var label by remember { mutableStateOf("Morning reminder") }
    var message by remember { mutableStateOf("Wake up! It's time to start your day.") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create alarm") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = {
                    TimePickerDialog(context, { _, h, m -> hour = h; minute = m }, hour, minute, false).show()
                }, modifier = Modifier.fillMaxWidth()) { Text("Alarm time: %02d:%02d".format(hour, minute)) }
                OutlinedTextField(value = label, onValueChange = { label = it },
                    label = { Text("Alarm name") }, singleLine = true)
                OutlinedTextField(value = message, onValueChange = { message = it },
                    label = { Text("What should WakeVoice say?") })
                Text("Speech uses the voice and language installed on this Android device.",
                    style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = { Button(onClick = { onSave(hour, minute, label, message) }) { Text("Save alarm") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
