package com.example.ember.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime

/** "Now" is fixed: Friday 2026-12-04, 14:00. */
class WhenParserTest {
    private val now = LocalDateTime.of(2026, 12, 4, 14, 0)
    private fun p(text: String) = WhenParser.parse(text, now)

    @Test fun laterToday() = assertEquals(LocalDateTime.of(2026, 12, 4, 18, 0), p("6pm"))
    @Test fun alreadyPassedMeansTomorrow() = assertEquals(LocalDateTime.of(2026, 12, 5, 9, 0), p("9am"))
    @Test fun tomorrow() = assertEquals(LocalDateTime.of(2026, 12, 5, 9, 0), p("tomorrow 9am"))
    @Test fun twentyFourHour() = assertEquals(LocalDateTime.of(2026, 12, 4, 18, 30), p("18:30"))
    @Test fun bareHourIsEvening() = assertEquals(LocalDateTime.of(2026, 12, 4, 18, 0), p("at 6"))
    @Test fun weekday() = assertEquals(LocalDateTime.of(2026, 12, 7, 10, 0), p("monday 10am"))
    @Test fun sameWeekdayPassedIsNextWeek() = assertEquals(LocalDateTime.of(2026, 12, 11, 9, 0), p("friday 9am"))
    @Test fun exactFormat() = assertEquals(LocalDateTime.of(2026, 12, 20, 8, 15), p("2026-12-20 08:15"))
    @Test fun dateWithAmPm() = assertEquals(LocalDateTime.of(2026, 12, 20, 19, 0), p("2026-12-20 7pm"))
    @Test fun wordTime() = assertEquals(LocalDateTime.of(2026, 12, 5, 9, 0), p("tomorrow morning"))
    @Test fun noTimeIsRejected() = assertNull(p("tomorrow"))
    @Test fun numberInTitleIsIgnored() = assertEquals(LocalDateTime.of(2026, 12, 4, 17, 0), p("remind me to buy 2 eggs at 5pm"))
    @Test fun fullSentence() = assertEquals(LocalDateTime.of(2026, 12, 4, 20, 0), p("Remind me to call mom at 8pm"))
    @Test fun numberWithoutTimeIsRejected() = assertNull(p("buy 2 eggs"))

    // --- Which day is a question about? ---
    private fun d(text: String) = WhenParser.parseDay(text, now)
    @Test fun dayMonth() = assertEquals(java.time.LocalDate.of(2026, 12, 14), d("what is happening on 14th dec?"))
    @Test fun monthDay() = assertEquals(java.time.LocalDate.of(2026, 12, 14), d("anything on December 14"))
    @Test fun nextYear() = assertEquals(java.time.LocalDate.of(2027, 1, 5), d("plans for 5th jan"))
    @Test fun tomorrowDay() = assertEquals(java.time.LocalDate.of(2026, 12, 5), d("what's on tomorrow"))
    @Test fun weekdayDay() = assertEquals(java.time.LocalDate.of(2026, 12, 7), d("what do I have monday"))
    @Test fun noDay() = assertNull(d("how was my week?"))
}
