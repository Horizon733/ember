package com.example.ember.ui.screens.home

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ember.audio.AudioLimits
import com.example.ember.audio.transcription.TranscriptionWorker
import com.example.ember.data.local.SettingsDataStore
import com.example.ember.data.model.JournalEntry
import com.example.ember.data.model.TranscriptionStatus
import com.example.ember.data.repository.JournalRepository
import com.example.ember.ui.SnackbarManager
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.UUID
import javax.inject.Inject

data class HomeUiState(
    val greeting: String = "",
    val dateLabel: String = "",
    val todaysEntries: List<JournalEntry> = emptyList(),
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: JournalRepository,
    private val snackbarManager: SnackbarManager,
    settings: SettingsDataStore,
    @ApplicationContext private val context: Context
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = combine(
        settings.userName,
        repository.getEntriesForToday()
    ) { name, entries ->
        HomeUiState(
            greeting = greeting(name),
            dateLabel = dateLabel(),
            todaysEntries = entries
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState()
    )

    /** "Good evening" — plus ", Asha" only if the user told us their name in Settings. */
    private fun greeting(name: String): String {
        val now = LocalTime.now()
        val greeting = when {
            now.isBefore(LocalTime.NOON) -> "Good morning"
            now.isBefore(LocalTime.of(17, 0)) -> "Good afternoon"
            else -> "Good evening"
        }
        return if (name.isBlank()) greeting else "$greeting, $name"
    }

    // Phone's own language for the weekday/month names.
    private fun dateLabel(): String =
        LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM")).uppercase()

    fun retryTranscription(entry: JournalEntry) {
        viewModelScope.launch {
            repository.setTranscriptionStatus(entry.id, TranscriptionStatus.PENDING)
            TranscriptionWorker.enqueue(context, entry.id)
        }
    }

    fun onAudioFileSelected(uri: Uri) {
        viewModelScope.launch {
            val copiedFile = copyImportedAudio(context, uri) ?: run {
                snackbarManager.showSnackbar("Couldn't read that audio file")
                return@launch
            }
            val durationSeconds = getAudioDurationSeconds(copiedFile)
            // Whisper holds the whole recording in memory, so very long files would crash it.
            if (durationSeconds > AudioLimits.MAX_SECONDS) {
                copiedFile.delete()
                snackbarManager.showSnackbar("That recording is longer than ${AudioLimits.MAX_MINUTES} minutes — please trim it first.")
                return@launch
            }
            val entry = JournalEntry(
                id = UUID.randomUUID().toString(),
                createdAt = Instant.now(),
                transcript = "",
                audioPath = copiedFile.absolutePath,
                durationSeconds = durationSeconds,
                tags = listOf("imported"),
                isGratitude = false,
                isEdited = false,
                transcriptionStatus = TranscriptionStatus.PENDING
            )
            repository.saveEntry(entry)
            TranscriptionWorker.enqueue(context, entry.id)
            snackbarManager.showSnackbar("Imported — transcribing in the background")
        }
    }

    private suspend fun copyImportedAudio(context: Context, sourceUri: Uri): File? = withContext(Dispatchers.IO) {
        // The extension only helps humans; the decoder looks at the file's contents, not its name.
        val extension = when (context.contentResolver.getType(sourceUri)) {
            "audio/mpeg" -> "mp3"
            "audio/wav", "audio/x-wav", "audio/wave" -> "wav"
            "audio/ogg" -> "ogg"
            "audio/3gpp" -> "3gp"
            else -> "m4a"
        }
        val destFile = File(context.filesDir, "imports/${UUID.randomUUID()}.$extension")
        destFile.parentFile?.mkdirs()
        try {
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                destFile.outputStream().use { output -> input.copyTo(output) }
            } ?: return@withContext null
            destFile
        } catch (e: Exception) {
            destFile.delete()
            null
        }
    }

    private fun getAudioDurationSeconds(file: File): Int {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(file.absolutePath)
            val time = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
            time?.toLong()?.div(1000)?.toInt() ?: 0
        } catch (e: Exception) {
            0
        } finally {
            retriever.release()
        }
    }
}
