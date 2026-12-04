package com.example.ember.ui.screens.recording

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ember.audio.AudioRecorder
import com.example.ember.audio.MicUnavailableException
import com.example.ember.audio.RecordingService
import com.example.ember.audio.transcription.TranscriptionWorker
import com.example.ember.data.model.JournalEntry
import com.example.ember.data.model.TranscriptionStatus
import com.example.ember.data.repository.JournalRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.time.Instant
import java.util.UUID
import javax.inject.Inject

data class RecordingUiState(
    val timerSeconds: Int = 0,
    val isPaused: Boolean = false,
    val currentAmplitude: Float = 0f,
    /** Set when the mic couldn't be used; the screen shows it instead of the controls. */
    val error: String? = null,
    /** True from the moment Stop is tapped (so a second tap does nothing). */
    val isSaving: Boolean = false,
    /** True once the entry is in the database — the screen then moves on. */
    val isSaved: Boolean = false
)

@HiltViewModel
class RecordingViewModel @Inject constructor(
    private val audioRecorder: AudioRecorder,
    private val repository: JournalRepository,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow(RecordingUiState())
    val uiState: StateFlow<RecordingUiState> = _uiState.asStateFlow()

    private val entryId = UUID.randomUUID().toString()
    private var started = false

    /** Called by the screen once it has checked the microphone permission. */
    fun start() {
        if (started) return
        started = true

        val wavFile = File(File(context.filesDir, "recordings").apply { mkdirs() }, "$entryId.wav")
        // Keeps the mic working when the screen locks (see RecordingService).
        RecordingService.start(context)

        viewModelScope.launch {
            try {
                audioRecorder.record(wavFile).collect { state ->
                    _uiState.update { it.copy(timerSeconds = state.durationSeconds, currentAmplitude = state.amplitude) }
                }
                // The loop ended on its own → the time limit was reached. Save what we have.
                stop()
            } catch (e: MicUnavailableException) {
                RecordingService.stop(context)
                _uiState.update {
                    it.copy(error = "Ember couldn't use the microphone. Another app (or a call) may be using it.")
                }
            }
        }
    }

    fun togglePause() {
        if (_uiState.value.isPaused) audioRecorder.resume() else audioRecorder.pause()
        _uiState.update { it.copy(isPaused = !it.isPaused) }
    }

    /** Stops, saves the entry and starts transcription. Safe to call more than once. */
    fun stop() {
        if (_uiState.value.isSaving) return
        _uiState.update { it.copy(isSaving = true) }

        viewModelScope.launch {
            val file = audioRecorder.stop()
            RecordingService.stop(context)
            if (file == null) {
                _uiState.update { it.copy(isSaving = false, error = "Nothing was recorded.") }
                return@launch
            }
            repository.saveEntry(
                JournalEntry(
                    id = entryId,
                    createdAt = Instant.now(),
                    transcript = "",
                    audioPath = file.absolutePath,
                    durationSeconds = _uiState.value.timerSeconds,
                    tags = listOf("Voice"),
                    isGratitude = false,
                    isEdited = false,
                    transcriptionStatus = TranscriptionStatus.PENDING
                )
            )
            TranscriptionWorker.enqueue(context, entryId)
            _uiState.update { it.copy(isSaved = true) }
        }
    }

    /** Throws the recording away. */
    fun discard(onDone: () -> Unit) {
        if (!started) return onDone()
        viewModelScope.launch {
            audioRecorder.cancel()
            RecordingService.stop(context)
            onDone()
        }
    }

    override fun onCleared() {
        super.onCleared()
        // Left without Stop or Discard (e.g. the app was closed): viewModelScope is already
        // cancelled, which ends the recording loop. Throw the half-finished file away.
        RecordingService.stop(context)
        if (!_uiState.value.isSaved) File(File(context.filesDir, "recordings"), "$entryId.wav").delete()
    }
}
