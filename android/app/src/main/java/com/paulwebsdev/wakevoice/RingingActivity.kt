package com.paulwebsdev.wakevoice

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class RingingActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true); setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val message = intent.getStringExtra(AlarmPlaybackService.EXTRA_MESSAGE) ?: "Wake up! It's time."
        val snoozeMinutes = intent.getIntExtra(AlarmPlaybackService.EXTRA_SNOOZE_MINUTES, 5).coerceIn(1, 30)
        val challengeEnabled = getSharedPreferences("wakevoice_preferences", MODE_PRIVATE).getBoolean("math_challenge_enabled", false)
        setContent {
            var selectedSnooze by remember { mutableIntStateOf(snoozeMinutes) }
            val first = remember { (2..12).random() }
            val second = remember { (2..12).random() }
            var answer by remember { mutableStateOf("") }
            var challengePassed by remember { mutableStateOf(!challengeEnabled) }
            var challengeError by remember { mutableStateOf(false) }
            MaterialTheme {
                Surface(Modifier.fillMaxSize(), color = Color(0xFF111321)) {
                    Column(Modifier.fillMaxSize().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center) {
                        Text("WAKEVOICE", color = Color(0xFFB9A5FF), fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                        Spacer(Modifier.height(24.dp))
                        Text("YOUR ALARM IS RINGING", color = Color(0xFFFFC46B), fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                        Spacer(Modifier.height(16.dp))
                        Text("Time to rise.", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(16.dp))
                        Text(message, color = Color(0xFFD5D4E3), fontSize = 20.sp, lineHeight = 29.sp)
                        Spacer(Modifier.height(34.dp))
                        Text("Snooze duration", color = Color(0xFFD5D4E3), fontSize = 14.sp)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                            OutlinedButton(onClick = { selectedSnooze = (selectedSnooze - 1).coerceAtLeast(1) },
                                modifier = Modifier.size(width = 64.dp, height = 52.dp), shape = RoundedCornerShape(14.dp)) { Text("− 1 min", fontSize = 16.sp) }
                            Text("$selectedSnooze min", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 22.dp))
                            OutlinedButton(onClick = { selectedSnooze = (selectedSnooze + 1).coerceAtMost(30) },
                                modifier = Modifier.size(width = 64.dp, height = 52.dp), shape = RoundedCornerShape(14.dp)) { Text("+ 1 min", fontSize = 16.sp) }
                        }
                        Spacer(Modifier.height(24.dp))
                        if (challengeEnabled && !challengePassed) {
                            Text("Solve this to dismiss: $first + $second = ?", color = Color(0xFFFFC46B),
                                fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            OutlinedTextField(value = answer, onValueChange = { answer = it.filter(Char::isDigit).take(3) },
                                label = { Text("Your answer") }, singleLine = true)
                            Button(onClick = {
                                challengePassed = answer.toIntOrNull() == first + second
                                challengeError = !challengePassed
                                if (challengePassed) { AlarmPlaybackService.stop(this@RingingActivity); finish() }
                            }, modifier = Modifier.fillMaxWidth().height(58.dp)) { Text("Check answer") }
                            if (challengeError) Text("Not quite. Try again.", color = Color(0xFFFF8A80))
                        } else {
                            Button(onClick = { AlarmPlaybackService.stop(this@RingingActivity); finish() },
                                modifier = Modifier.fillMaxWidth().height(68.dp), shape = RoundedCornerShape(18.dp)) {
                                Text("Dismiss alarm", fontSize = 18.sp)
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        OutlinedButton(onClick = { AlarmPlaybackService.snooze(this@RingingActivity, selectedSnooze); finish() },
                            modifier = Modifier.fillMaxWidth().height(64.dp), shape = RoundedCornerShape(18.dp)) {
                            Text("Snooze for $selectedSnooze minutes", color = Color.White, fontSize = 16.sp)
                        }
                    }
                }
            }
        }
    }
}