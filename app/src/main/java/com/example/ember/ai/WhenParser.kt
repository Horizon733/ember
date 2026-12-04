package com.example.ember.ai

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/**
 * Turns what the user *said* ("tomorrow 9am", "6pm", "friday 18:30") into an exact date-time.
 *
 * Why this exists: small models are bad at date arithmetic — Qwen3 0.6B happily picks yesterday.
 * So the model only copies the user's words into the tool call, and plain Kotlin does the maths.
 * Rule of thumb for on-device agents: let the model *understand*, let code *calculate*.
 */
object WhenParser {

    private val EXACT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
    private val DATE = Regex("""\b(\d{4}-\d{2}-\d{2})\b""")
    private val CLOCK = Regex("""\b(\d{1,2})(?:[:.](\d{2}))?\s*(am|pm|a\.m\.|p\.m\.)?(?![\w-])""")
    private val WORD_TIMES = mapOf(
        "noon" to LocalTime.of(12, 0), "midnight" to LocalTime.of(0, 0),
        "morning" to LocalTime.of(9, 0), "afternoon" to LocalTime.of(15, 0),
        "evening" to LocalTime.of(19, 0), "tonight" to LocalTime.of(21, 0), "night" to LocalTime.of(21, 0)
    )

    private val MONTHS = listOf("jan", "feb", "mar", "apr", "may", "jun", "jul", "aug", "sep", "oct", "nov", "dec")
    private val DAY_MONTH = Regex("""\b(\d{1,2})(?:st|nd|rd|th)?\s+(?:of\s+)?(jan|feb|mar|apr|may|jun|jul|aug|sep|oct|nov|dec)[a-z]*\b""")
    private val MONTH_DAY = Regex("""\b(jan|feb|mar|apr|may|jun|jul|aug|sep|oct|nov|dec)[a-z]*\s+(\d{1,2})(?:st|nd|rd|th)?\b""")

    /**
     * Which DAY a question is about ("what's on 14th dec?", "tomorrow", "friday"), or null.
     * Used to fetch exactly that day's agenda before asking the model.
     */
    fun parseDay(text: String, now: LocalDateTime = LocalDateTime.now()): LocalDate? {
        val t = text.lowercase()
        val today = now.toLocalDate()
        DATE.find(t)?.let { return LocalDate.parse(it.value) }
        val dm = DAY_MONTH.find(t)?.let { it.groupValues[1].toInt() to it.groupValues[2] }
            ?: MONTH_DAY.find(t)?.let { it.groupValues[2].toInt() to it.groupValues[1] }
        if (dm != null) {
            val (day, month) = dm
            val date = runCatching { LocalDate.of(today.year, MONTHS.indexOf(month) + 1, day) }.getOrNull() ?: return null
            return if (date.isBefore(today.minusMonths(1))) date.plusYears(1) else date   // "5th jan" in December → next year
        }
        if ("tomorrow" in t || "tmrw" in t) return today.plusDays(1)
        if ("today" in t || "tonight" in t) return today
        DayOfWeek.entries.firstOrNull { t.contains(it.name.lowercase()) }?.let { wd ->
            return today.plusDays(((wd.value - today.dayOfWeek.value + 7) % 7).toLong())
        }
        return null
    }

    /** Returns null if no time of day can be found (we never guess the time). */
    fun parse(text: String, now: LocalDateTime = LocalDateTime.now()): LocalDateTime? {
        val t = text.lowercase().trim()
        runCatching { return LocalDateTime.parse(t, EXACT) }   // already exact? done.

        // 1) Which day?
        val explicitDate = DATE.find(t)?.value?.let { LocalDate.parse(it) }
        val weekday = DayOfWeek.entries.firstOrNull { t.contains(it.name.lowercase()) }
        val day: LocalDate? = when {
            explicitDate != null -> explicitDate
            "tomorrow" in t || "tmrw" in t -> now.toLocalDate().plusDays(1)
            "today" in t || "tonight" in t -> now.toLocalDate()
            weekday != null -> now.toLocalDate().plusDays(((weekday.value - now.dayOfWeek.value + 7) % 7).toLong())
            else -> null   // no day said → today, or tomorrow if that time already passed
        }

        // 2) What time? (date digits removed first so "2026-12-05" isn't read as 20:26)
        val rest = DATE.replace(t, " ")
        // In a sentence ("buy 2 eggs at 5pm") pick the number that looks like a time:
        // has am/pm or hh:mm, else follows "at", else the text is just the number ("8").
        val candidates = CLOCK.findAll(rest).toList()
        val clock = candidates.firstOrNull { it.groupValues[3].isNotEmpty() || it.groupValues[2].isNotEmpty() }
            ?: candidates.firstOrNull { rest.substring(0, it.range.first).trimEnd().endsWith(" at") || rest.substring(0, it.range.first).trimEnd() == "at" }
            ?: candidates.singleOrNull()?.takeIf { rest.trim() == it.value.trim() }
        val time = clock?.let { m ->
            var hour = m.groupValues[1].toInt()
            val minute = m.groupValues[2].ifEmpty { "0" }.toInt()
            val suffix = m.groupValues[3]
            when {
                suffix.startsWith("p") && hour < 12 -> hour += 12
                suffix.startsWith("a") && hour == 12 -> hour = 0
                suffix.isEmpty() && hour in 1..7 -> hour += 12   // "at 6" for a reminder means 6 pm
            }
            if (hour > 23 || minute > 59) null else LocalTime.of(hour, minute)
        } ?: WORD_TIMES.entries.firstOrNull { it.key in t }?.value
        ?: return null

        // 3) Put them together. No day given and it's already past? Then they mean tomorrow.
        var result = LocalDateTime.of(day ?: now.toLocalDate(), time)
        if (!result.isAfter(now) && (day == null || (weekday != null && explicitDate == null && "today" !in t))) {
            result = result.plusDays(if (weekday != null && day != null) 7 else 1)
        }
        return result
    }
}
