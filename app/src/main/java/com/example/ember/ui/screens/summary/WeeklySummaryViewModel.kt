package com.example.ember.ui.screens.summary

import androidx.lifecycle.ViewModel
import com.example.ember.data.fake.FakeJournalData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.DayOfWeek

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

class WeeklySummaryViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(WeeklySummaryUiState())
    val uiState: StateFlow<WeeklySummaryUiState> = _uiState.asStateFlow()

    init {
        loadSummary()
    }

    private fun loadSummary() {
        // Mocking data for MVP based on prompt
        _uiState.value = WeeklySummaryUiState(
            dateRangeLabel = "26 May – 1 Jun",
            reflectionText = "A full week — six entries, mostly about work and a couple of quiet wins. You mentioned feeling tired midweek but ended on a calmer note.",
            daysWithEntries = setOf(
                DayOfWeek.MONDAY,
                DayOfWeek.TUESDAY,
                DayOfWeek.WEDNESDAY,
                DayOfWeek.FRIDAY,
                DayOfWeek.SATURDAY,
                DayOfWeek.SUNDAY
            ),
            intentions = listOf(
                IntentionSummary("Be more patient at work", "Came up in 2 entries this week.")
            ),
            themes = listOf(
                ThemeChip("work"),
                ThemeChip("family"),
                ThemeChip("rest"),
                ThemeChip("gratitude", isGratitude = true)
            )
        )
    }
}
