package com.paulwebsdev.wakevoice

data class AlarmItem(
    val id: Int,
    val hour: Int,
    val minute: Int,
    val label: String,
    val message: String,
    val enabled: Boolean = true
) {
    fun timeText(): String = "%02d:%02d".format(hour, minute)
}
