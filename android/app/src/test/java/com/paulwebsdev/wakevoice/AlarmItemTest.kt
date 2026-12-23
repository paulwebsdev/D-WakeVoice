package com.paulwebsdev.wakevoice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import java.util.Calendar
import org.junit.Test

class AlarmItemTest {
    @Test
    fun formatsTimeWithLeadingZeros() {
        val alarm = AlarmItem(1, 6, 5, "Wake", "Wake up")
        assertEquals("06:05", alarm.timeText())
    }

    @Test
    fun detectsWeeklyRepeat() {
        val oneTime = AlarmItem(1, 7, 0, "Once", "Hello")
        val weekly = AlarmItem(2, 7, 0, "Weekly", "Hello", repeatDays = listOf(2, 3, 4))
        assertTrue(!oneTime.repeats())
        assertTrue(weekly.repeats())
    }

    @Test
    fun randomMessageAlwaysComesFromConfiguredMessages() {
        val alarm = AlarmItem(1, 7, 0, "Wake", "Good morning",
            messageVariants = listOf("Time to rise", "Let's start"))
        repeat(30) {
            assertTrue(listOf("Good morning", "Time to rise", "Let's start").contains(alarm.nextMessage()))
        }
    }

    @Test
    fun storesOptionalPersonalRecordingReference() {
        val alarm = AlarmItem(9, 6, 30, "Breakfast", "Come and eat",
            recordingPath = "/data/user/0/com.paulwebsdev.wakevoice/files/voice_notes/alarm_9.m4a")
        assertEquals("/data/user/0/com.paulwebsdev.wakevoice/files/voice_notes/alarm_9.m4a", alarm.recordingPath)
    }

    @Test
    fun vibrationIsEnabledByDefaultAndCanBeDisabled() {
        val defaultAlarm = AlarmItem(11, 7, 0, "Wake", "Get up")
        val quietAlarm = AlarmItem(12, 7, 0, "Quiet", "Wake gently", vibrationEnabled = false)
        assertTrue(defaultAlarm.vibrationEnabled)
        assertTrue(!quietAlarm.vibrationEnabled)
    }

    @Test
    fun vibrationPatternDefaultsToStandardAndSupportsChoices() {
        val defaultAlarm = AlarmItem(13, 7, 0, "Wake", "Rise")
        val pulseAlarm = AlarmItem(14, 7, 0, "Pulse", "Rise", vibrationPattern = "Pulse")
        assertEquals("Standard", defaultAlarm.vibrationPattern)
        assertEquals("Pulse", pulseAlarm.vibrationPattern)
    }

    @Test
    fun supportsSelectableVibrationPatterns() {
        assertEquals("Standard", AlarmItem(20, 7, 0, "Default", "Wake").vibrationPattern)
        assertEquals("Heartbeat", AlarmItem(21, 7, 0, "Heart", "Wake", vibrationPattern = "Heartbeat").vibrationPattern)
    }

    @Test
    fun gradualVolumeIsOffByDefaultAndCanBeEnabled() {
        val standard = AlarmItem(30, 7, 0, "Standard", "Wake")
        val gradual = AlarmItem(31, 7, 0, "Gradual", "Wake", gradualVolumeEnabled = true)
        assertTrue(!standard.gradualVolumeEnabled)
        assertTrue(gradual.gradualVolumeEnabled)
    }

    @Test
    fun flashlightIsOffByDefaultAndCanBeEnabled() {
        val standard = AlarmItem(40, 7, 0, "Standard", "Wake")
        val flash = AlarmItem(41, 7, 0, "Flash", "Wake", flashlightEnabled = true)
        assertTrue(!standard.flashlightEnabled)
        assertTrue(flash.flashlightEnabled)
    }

    @Test
    fun supportsCustomSnoozeDuration() {
        val alarm = AlarmItem(10, 8, 0, "Class", "Time for class", snoozeMinutes = 12)
        assertEquals(12, alarm.snoozeMinutes)
    }
}


class AlarmTimeCalculationTest {
    @Test
    fun oneTimeAlarmUsesTodayWhenStillAhead() {
        val now = Calendar.getInstance().apply {
            clear()
            set(2025, Calendar.JANUARY, 6, 8, 0, 0)
        }
        val alarm = AlarmItem(101, 9, 15, "Morning", "Wake")
        val next = nextAlarmTime(alarm, now.timeInMillis)!!
        assertEquals(2025, next.get(Calendar.YEAR))
        assertEquals(Calendar.JANUARY, next.get(Calendar.MONTH))
        assertEquals(6, next.get(Calendar.DAY_OF_MONTH))
        assertEquals(9, next.get(Calendar.HOUR_OF_DAY))
        assertEquals(15, next.get(Calendar.MINUTE))
    }

    @Test
    fun oneTimeAlarmMovesToTomorrowWhenTimeHasPassed() {
        val now = Calendar.getInstance().apply {
            clear()
            set(2025, Calendar.JANUARY, 6, 10, 0, 0)
        }
        val alarm = AlarmItem(102, 9, 15, "Morning", "Wake")
        val next = nextAlarmTime(alarm, now.timeInMillis)!!
        assertEquals(7, next.get(Calendar.DAY_OF_MONTH))
        assertEquals(9, next.get(Calendar.HOUR_OF_DAY))
    }

    @Test
    fun dateSpecificReminderUsesItsExactTimestamp() {
        val selected = Calendar.getInstance().apply {
            clear()
            set(2025, Calendar.JANUARY, 9, 14, 45, 0)
        }
        val now = Calendar.getInstance().apply {
            clear()
            set(2025, Calendar.JANUARY, 6, 8, 0, 0)
        }
        val reminder = AlarmItem(104, 14, 45, "Assignment", "Submit assignment",
            scheduledAtMillis = selected.timeInMillis)
        val next = nextAlarmTime(reminder, now.timeInMillis)!!
        assertEquals(selected.timeInMillis, next.timeInMillis)
    }

    @Test
    fun pastDateSpecificReminderHasNoNextOccurrence() {
        val selected = Calendar.getInstance().apply {
            clear()
            set(2025, Calendar.JANUARY, 5, 14, 45, 0)
        }
        val now = Calendar.getInstance().apply {
            clear()
            set(2025, Calendar.JANUARY, 6, 8, 0, 0)
        }
        val reminder = AlarmItem(105, 14, 45, "Past", "Past reminder",
            scheduledAtMillis = selected.timeInMillis)
        assertEquals(null, nextAlarmTime(reminder, now.timeInMillis))
    }

    @Test
    fun repeatingAlarmFindsNextSelectedWeekday() {
        val now = Calendar.getInstance().apply {
            clear()
            set(2025, Calendar.JANUARY, 6, 8, 0, 0)
        }
        val alarm = AlarmItem(103, 7, 30, "Wednesday", "Wake",
            repeatDays = listOf(Calendar.WEDNESDAY))
        val next = nextAlarmTime(alarm, now.timeInMillis)!!
        assertEquals(Calendar.WEDNESDAY, next.get(Calendar.DAY_OF_WEEK))
        assertEquals(8, next.get(Calendar.DAY_OF_MONTH))
        assertEquals(7, next.get(Calendar.HOUR_OF_DAY))
        assertEquals(30, next.get(Calendar.MINUTE))
    }
}
