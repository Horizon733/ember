package com.example.ember.ui.screens.summary

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ember.data.model.Intention
import com.example.ember.data.model.JournalEntry
import com.example.ember.data.repository.IntentionRepository
import com.example.ember.data.repository.JournalRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import javax.inject.Inject

data class IntentionSummary(
    val title: String,
    val caption: String
)

data class ThemeChip(
    val label: String,
    val isGratitude: Boolean = false
)

data class WeeklySummaryUiState(
    val dateRangeLabel: String = "",
    val reflectionText: String = "",
    val daysWithEntries: Set<DayOfWeek> = emptySet(),
    val intentions: List<IntentionSummary> = emptyList(),
    val themes: List<ThemeChip> = emptyList()
)

/**
 * This week (Monday → Sunday), computed from the user's own entries.
 * Plain counting — no AI — so every sentence on this screen is true.
 */
@HiltViewModel
class WeeklySummaryViewModel @Inject constructor(
    journal: JournalRepository,
    intentions: IntentionRepository
) : ViewModel() {

    private val zone = ZoneId.systemDefault()
    private val monday = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    private val nextMonday = monday.plusWeeks(1)

    val uiState: StateFlow<WeeklySummaryUiState> = combine(
        journal.getEntriesBetween(monday.atStartOfDay(zone).toInstant(), nextMonday.atStartOfDay(zone).toInstant()),
        intentions.getAllIntentions()
    ) { entries, goals -> summarise(entries, goals) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WeeklySummaryUiState())

    private fun summarise(entries: List<JournalEntry>, goals: List<Intention>): WeeklySummaryUiState {
        val days = entries.map { it.createdAt.atZone(zone).dayOfWeek }.toSet()

        // Most-used tags this week. "Voice"/"imported" say how an entry was made, not what it's about.
        val topTags = entries.flatMap { it.tags }
            .filter { it.lowercase() !in setOf("voice", "imported") }
            .groupingBy { it.lowercase() }.eachCount()
            .entries.sortedByDescending { it.value }
            .take(5).map { it.key }
        val gratitudeCount = entries.count { it.isGratitude }

        val reflection = if (entries.isEmpty()) {
            "Nothing written this week yet. Even one sentence counts."
        } else buildString {
            append("${plural(entries.size, "entry", "entries")} across ${plural(days.size, "day", "days")}.")
            if (topTags.isNotEmpty()) append(" Mostly about ${topTags.take(2).joinToString(" and ")}.")
            if (gratitudeCount > 0) append(" You noted gratitude ${plural(gratitudeCount, "time", "times")}.")
        }

        // An intention "came up" if an entry mentions one of its meaningful words.
        val intentionSummaries = goals.map { goal ->
            val words = goal.title.lowercase().split(Regex("\\W+")).filter { it.length > 3 }
            val mentions = entries.count { e -> words.any { it in e.transcript.lowercase() } }
            IntentionSummary(
                title = goal.title,
                caption = if (mentions == 0) "Not mentioned this week." else "Came up in ${plural(mentions, "entry", "entries")} this week."
            )
        }

        val themes = topTags.map { ThemeChip(it) } +
            if (gratitudeCount > 0) listOf(ThemeChip("gratitude", isGratitude = true)) else emptyList()

        val format = DateTimeFormatter.ofPattern("d MMM")
        return WeeklySummaryUiState(
            dateRangeLabel = "${monday.format(format)} – ${nextMonday.minusDays(1).format(format)}",
            reflectionText = reflection,
            daysWithEntries = days,
            intentions = intentionSummaries,
            themes = themes
        )
    }

    private fun plural(n: Int, one: String, many: String) = "$n ${if (n == 1) one else many}"
}
