package com.paulwebsdev.wakevoice

data class AlarmItem(
    val id: Int, val hour: Int, val minute: Int, val label: String, val message: String,
    val enabled: Boolean = true, val repeatDays: List<Int> = emptyList(),
    val messageVariants: List<String> = emptyList(), val category: String = "General",
    val speakingStyle: String = "Calm", val soundEnabled: Boolean = true,
    val ringtoneUri: String? = null, val snoozeMinutes: Int = 5,
    val recordingPath: String? = null, val vibrationEnabled: Boolean = true,
    val vibrationPattern: String = "Standard",
    val gradualVolumeEnabled: Boolean = false,
    val flashlightEnabled: Boolean = false,
    val scheduledAtMillis: Long? = null
) {
    fun timeText(): String = "%02d:%02d".format(hour, minute)
    fun nextMessage(): String = (listOf(message) + messageVariants).filter { it.isNotBlank() }.randomOrNull() ?: "Wake up!"
    fun repeats(): Boolean = repeatDays.isNotEmpty()
}