package com.example.ember.ui.screens.entrydetail

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ember.audio.AudioPlayer
import com.example.ember.audio.PlaybackState
import com.example.ember.audio.transcription.TranscriptionWorker
import com.example.ember.data.model.JournalEntry
import com.example.ember.data.model.TranscriptionStatus
import com.example.ember.data.repository.JournalRepository
import com.example.ember.data.repository.TagRepository
import com.example.ember.ui.SnackbarManager
import androidx.compose.material3.SnackbarDuration
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.ExperimentalCoroutinesApi
import java.io.File
import javax.inject.Inject

data class EntryDetailUiState(
    val entry: JournalEntry? = null,
    val isEditing: Boolean = false,
    val isTagEditMode: Boolean = false,
    val editedText: String = "",
    val playbackState: PlaybackState = PlaybackState.Idle
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class EntryDetailViewModel @Inject constructor(
    private val repository: JournalRepository,
    private val tagRepository: TagRepository,
    private val snackbarManager: SnackbarManager,
    private val audioPlayer: AudioPlayer,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _entryId = MutableStateFlow<String?>(null)
    private val _isEditing = MutableStateFlow(false)
    private val _isTagEditMode = MutableStateFlow(false)
    private val _editedText = MutableStateFlow("")

    val uiState: StateFlow<EntryDetailUiState> = combine(
        _entryId.flatMapLatest { id ->
            if (id != null) repository.getEntryById(id) else kotlinx.coroutines.flow.flowOf(null)
        },
        _isEditing,
        _isTagEditMode,
        _editedText,
        audioPlayer.state
    ) { entry, isEditing, isTagEditMode, editedText, playbackState ->
        EntryDetailUiState(
            entry = entry,
            isEditing = isEditing,
            isTagEditMode = isTagEditMode,
            editedText = editedText,
            playbackState = playbackState
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = EntryDetailUiState()
    )

    fun loadEntry(entryId: String) {
        _entryId.value = entryId
    }

    fun enterEditMode() {
        val currentEntry = uiState.value.entry ?: return
        _isEditing.value = true
        _editedText.value = currentEntry.transcript
    }

    fun onEditedTextChanged(newText: String) {
        _editedText.value = newText
    }

    fun saveEdit() {
        val currentState = uiState.value
        val currentEntry = currentState.entry ?: return
        
        viewModelScope.launch {
            val updatedEntry = currentEntry.copy(
                transcript = currentState.editedText,
                isEdited = true
            )
            repository.updateEntry(updatedEntry)
            _isEditing.value = false
        }
    }

    fun cancelEdit() {
        _isEditing.value = false
    }

    fun togglePlayback() {
        val entry = uiState.value.entry ?: return
        val audioPath = entry.audioPath ?: return
        val file = File(audioPath)

        when (audioPlayer.state.value) {
            is PlaybackState.Idle -> if (!file.exists() || !audioPlayer.play(file)) {
                viewModelScope.launch { snackbarManager.showSnackbar("This recording can't be played") }
            }
            is PlaybackState.Playing -> audioPlayer.pause()
            is PlaybackState.Paused -> audioPlayer.resume()
        }
    }

    fun deleteEntry() {
        val id = _entryId.value ?: return
        viewModelScope.launch {
            repository.softDeleteEntry(id)
            snackbarManager.showSnackbar(
                message = "Entry deleted",
                actionLabel = "Undo",
                duration = SnackbarDuration.Long,
                onAction = {
                    repository.restoreEntry(id)
                }
            )
        }
    }

    fun retryTranscription() {
        val id = _entryId.value ?: return
        viewModelScope.launch {
            repository.setTranscriptionStatus(id, TranscriptionStatus.PENDING)
            TranscriptionWorker.enqueue(context, id)
        }
    }

    fun toggleGratitude() {
        val currentEntry = uiState.value.entry ?: return
        viewModelScope.launch {
            repository.updateEntry(currentEntry.copy(isGratitude = !currentEntry.isGratitude))
        }
    }

    fun setTagEditMode(active: Boolean) {
        _isTagEditMode.value = active
    }

    fun addTag(tag: String) {
        val id = _entryId.value ?: return
        viewModelScope.launch {
            tagRepository.addTagToEntry(id, tag)
        }
    }

    fun removeTag(tag: String) {
        val id = _entryId.value ?: return
        viewModelScope.launch {
            tagRepository.removeTagFromEntry(id, tag)
        }
    }

    fun getTopTags() = tagRepository.getAllTags().map { tags ->
        tags.take(10).map { it.name }
    }

    override fun onCleared() {
        super.onCleared()
        audioPlayer.stop()
    }
}
