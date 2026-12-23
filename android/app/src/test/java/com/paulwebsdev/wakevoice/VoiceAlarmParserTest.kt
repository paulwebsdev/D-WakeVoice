package com.paulwebsdev.wakevoice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Calendar

class VoiceAlarmParserTest {
    @Test fun parsesAfternoonTimeAndTomorrow() {
        val draft = VoiceAlarmParser.parse("Set an alarm for 6:30 PM tomorrow")!!
        assertEquals(18, draft.hour)
        assertEquals(30, draft.minute)
        assertEquals(true, draft.tomorrow)
    }

    @Test fun parsesMidnightAndWeekdayRepeat() {
        val draft = VoiceAlarmParser.parse("Wake me at 12:05 AM every Monday")!!
        assertEquals(0, draft.hour)
        assertEquals(5, draft.minute)
        assertEquals(listOf(Calendar.MONDAY), draft.repeatDays)
        assertEquals("Morning alarm", draft.label)
    }

    @Test fun parsesExplicit24HourTime() {
        val draft = VoiceAlarmParser.parse("Set an alarm for 18:30")!!
        assertEquals(18, draft.hour)
        assertEquals(30, draft.minute)
    }

    @Test fun parsesEarlyMorning24HourTime() {
        val draft = VoiceAlarmParser.parse("Set an alarm at 06:05")!!
        assertEquals(6, draft.hour)
        assertEquals(5, draft.minute)
    }

    @Test fun rejectsInvalidTimesAndMissingTime() {
        assertNull(VoiceAlarmParser.parse("Set an alarm for 18:90"))
        assertNull(VoiceAlarmParser.parse("Wake me up tomorrow"))
    }
}
