package com.example.ember.ui.screens.typing

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ember.ai.EntryAgentWorker
import com.example.ember.data.local.SettingsDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import com.example.ember.data.model.JournalEntry
import com.example.ember.data.repository.JournalRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.util.UUID
import javax.inject.Inject

data class TypingEntryUiState(
    val text: String = "",
    val wordCount: Int = 0,
    val canSave: Boolean = false,
    val showDiscardDialog: Boolean = false
)

sealed class TypingEntryEvent {
    object Close : TypingEntryEvent()
    object Saved : TypingEntryEvent()
    object SwitchToVoice : TypingEntryEvent()
}

@HiltViewModel
class TypingEntryViewModel @Inject constructor(
    private val repository: JournalRepository,
    private val settingsDataStore: SettingsDataStore,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow(TypingEntryUiState())
    val uiState: StateFlow<TypingEntryUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<TypingEntryEvent>()
    val events: SharedFlow<TypingEntryEvent> = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            val draft = settingsDataStore.typingDraft.first()
            if (draft.isNotEmpty()) {
                updateTextState(draft)
            }
        }
    }

    fun onTextChanged(newText: String) {
        updateTextState(newText)
        viewModelScope.launch {
            settingsDataStore.setTypingDraft(newText)
        }
    }

    private fun updateTextState(text: String) {
        val wordCount = if (text.isBlank()) 0 else text.trim().split("\\s+".toRegex()).size
        _uiState.update { it.copy(
            text = text,
            wordCount = wordCount,
            canSave = text.trim().length >= 3
        ) }
    }

    fun onSaveClicked() {
        val currentText = _uiState.value.text
        if (currentText.trim().length < 3) return

        viewModelScope.launch {
            val entry = JournalEntry(
                id = UUID.randomUUID().toString(),
                createdAt = Instant.now(),
                transcript = currentText,
                audioPath = null,
                durationSeconds = 0,
                tags = emptyList(),
                isGratitude = false,
                isEdited = false,
                transcriptionStatus = "DONE"
            )
            repository.saveEntry(entry)
            EntryAgentWorker.enqueue(context, entry.id)   // let Gemma find tasks & reminders
            settingsDataStore.setTypingDraft("")
            _events.emit(TypingEntryEvent.Saved)
        }
    }

    fun onCloseClicked() {
        if (_uiState.value.text.isNotBlank()) {
            _uiState.update { it.copy(showDiscardDialog = true) }
        } else {
            viewModelScope.launch {
                _events.emit(TypingEntryEvent.Close)
            }
        }
    }

    fun onDiscardConfirmed() {
        viewModelScope.launch {
            settingsDataStore.setTypingDraft("")
            _events.emit(TypingEntryEvent.Close)
        }
    }

    fun onDiscardCanceled() {
        _uiState.update { it.copy(showDiscardDialog = false) }
    }

    fun onSwitchToVoice() {
        viewModelScope.launch {
            settingsDataStore.setTypingDraft("")
            _events.emit(TypingEntryEvent.SwitchToVoice)
        }
    }
}
