package com.example.ember.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ember.data.model.JournalEntry
import com.example.ember.data.repository.JournalRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject

data class HomeUiState(
    val greeting: String = "",
    val dateLabel: String = "",
    val todaysEntries: List<JournalEntry> = emptyList(),
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: JournalRepository
) : ViewModel() {

    private val _greetingState = MutableStateFlow(getGreeting())
    private val _dateLabelState = MutableStateFlow(getDateLabel())

    val uiState: StateFlow<HomeUiState> = combine(
        _greetingState,
        _dateLabelState,
        repository.getEntriesForToday()
    ) { greeting, dateLabel, entries ->
        HomeUiState(
            greeting = greeting,
            dateLabel = dateLabel,
            todaysEntries = entries
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState()
    )

    private fun getGreeting(): String {
        val now = LocalTime.now()
        val greeting = when {
            now.isBefore(LocalTime.NOON) -> "Good morning"
            now.isBefore(LocalTime.of(17, 0)) -> "Good afternoon"
            else -> "Good evening"
        }
        return "$greeting, Dishant"
    }

    private fun getDateLabel(): String {
        return LocalDate.now().format(
            DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.US)
        ).uppercase()
    }
}
