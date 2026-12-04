package com.example.ember.ui.screens.entries

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ember.audio.transcription.TranscriptionWorker
import com.example.ember.data.model.JournalEntry
import com.example.ember.data.model.TranscriptionStatus
import com.example.ember.data.repository.IntentionRepository
import com.example.ember.data.repository.JournalRepository
import com.example.ember.ui.SnackbarManager
import androidx.compose.material3.SnackbarDuration
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.ExperimentalCoroutinesApi
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject

enum class EntryFilter { All, Voice, Gratitude, Goals }

data class EntriesUiState(
    val activeFilter: EntryFilter = EntryFilter.All,
    val searchQuery: String = "",
    val onThisDayEntry: JournalEntry? = null,
    val groupedEntries: Map<String, List<JournalEntry>> = emptyMap(),
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class EntriesViewModel @Inject constructor(
    private val repository: JournalRepository,
    private val intentionRepository: IntentionRepository,
    private val snackbarManager: SnackbarManager,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _activeFilter = MutableStateFlow(EntryFilter.All)
    private val _searchQuery = MutableStateFlow("")

    val uiState: StateFlow<EntriesUiState> = combine(
        _activeFilter,
        _searchQuery.flatMapLatest { query ->
            repository.searchEntries(query)
        },
        intentionRepository.getAllIntentions()
    ) { filter, allEntries, intentions ->
        val filtered = when (filter) {
            EntryFilter.All -> allEntries
            EntryFilter.Voice -> allEntries.filter { it.audioPath != null }
            EntryFilter.Gratitude -> allEntries.filter { it.isGratitude }
            EntryFilter.Goals -> {
                val intentionKeywords = intentions.flatMap { it.title.lowercase().split("\\s+".toRegex()) }.toSet()
                allEntries.filter { it.tags.any { tag -> tag.lowercase() in intentionKeywords } }
            }
        }

        val groups = filtered.groupBy { entry ->
            val date = entry.createdAt.atZone(ZoneId.systemDefault()).toLocalDate()
            val now = LocalDate.now()
            when {
                date == now -> "Today"
                date.isAfter(now.minusWeeks(1)) -> "This week"
                date.month == now.month && date.year == now.year -> "Earlier in ${date.format(DateTimeFormatter.ofPattern("MMMM", Locale.US))}"
                else -> date.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US))
            }
        }

        val onThisDay = allEntries.find { 
            val date = it.createdAt.atZone(ZoneId.systemDefault()).toLocalDate()
            date.isBefore(LocalDate.now().minusDays(10)) // Simple logic for MVP
        }

        EntriesUiState(
            activeFilter = filter,
            searchQuery = _searchQuery.value,
            onThisDayEntry = onThisDay,
            groupedEntries = groups
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = EntriesUiState()
    )

    fun setFilter(filter: EntryFilter) {
        _activeFilter.update { filter }
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    fun deleteEntry(entryId: String) {
        viewModelScope.launch {
            repository.softDeleteEntry(entryId)
            snackbarManager.showSnackbar(
                message = "Entry deleted",
                actionLabel = "Undo",
                duration = SnackbarDuration.Long,
                onAction = {
                    repository.restoreEntry(entryId)
                }
            )
        }
    }

    fun retryTranscription(entry: JournalEntry) {
        viewModelScope.launch {
            repository.setTranscriptionStatus(entry.id, TranscriptionStatus.PENDING)
            TranscriptionWorker.enqueue(context, entry.id)
        }
    }
}
