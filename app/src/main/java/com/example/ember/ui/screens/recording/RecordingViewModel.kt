package com.example.ember.ui.screens.recording

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ember.audio.AudioRecorder
import com.example.ember.data.model.JournalEntry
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
    val entryId: String = UUID.randomUUID().toString()
)

@HiltViewModel
class RecordingViewModel @Inject constructor(
    private val audioRecorder: AudioRecorder,
    private val repository: JournalRepository,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow(RecordingUiState())
    val uiState: StateFlow<RecordingUiState> = _uiState.asStateFlow()

    init {
        startRecording()
    }

    private fun startRecording() {
        val recordingsDir = File(context.filesDir, "recordings")
        if (!recordingsDir.exists()) recordingsDir.mkdirs()
        
        val pcmFile = File(recordingsDir, "${_uiState.value.entryId}.pcm")
        
        viewModelScope.launch {
            audioRecorder.startRecording(pcmFile).collect { state ->
                _uiState.update { it.copy(
                    timerSeconds = state.durationSeconds,
                    currentAmplitude = state.amplitude
                ) }
            }
        }
    }

    fun togglePause() {
        if (_uiState.value.isPaused) {
            audioRecorder.resumeRecording()
        } else {
            audioRecorder.pauseRecording()
        }
        _uiState.update { it.copy(isPaused = !it.isPaused) }
    }

    fun stopRecording(onComplete: () -> Unit) {
        viewModelScope.launch {
            val result = audioRecorder.stopRecording()
            val entry = JournalEntry(
                id = _uiState.value.entryId,
                createdAt = Instant.now(),
                transcript = "", // Stage 3
                audioPath = result.file.absolutePath,
                durationSeconds = _uiState.value.timerSeconds,
                tags = listOf("Voice"),
                isGratitude = false,
                isEdited = false,
                transcriptionStatus = "PENDING"
            )
            repository.saveEntry(entry)
            onComplete()
        }
    }

    fun cancelRecording() {
        audioRecorder.cancelRecording()
    }

    override fun onCleared() {
        super.onCleared()
        audioRecorder.cancelRecording()
    }
}
