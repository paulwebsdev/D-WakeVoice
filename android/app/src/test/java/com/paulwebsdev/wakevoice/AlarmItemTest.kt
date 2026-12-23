package com.paulwebsdev.wakevoice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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
}
