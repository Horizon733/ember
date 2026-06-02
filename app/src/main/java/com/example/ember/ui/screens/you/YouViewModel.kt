package com.example.ember.ui.screens.you

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ember.data.local.SettingsDataStore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class YouUiState(
    val userName: String = "Dishant",
    val userInitial: String = "D",
    val faceIdEnabled: Boolean = false,
    val gratitudeNudgeEnabled: Boolean = true,
    val gratitudeNudgeTime: String = "21:00",
    val weeklyReviewEnabled: Boolean = false,
    val themeName: String = "Quiet Earth",
    val nightModeEnabled: Boolean = false,
    val transcriptionLanguage: String = "en",
    val replayAudioEnabled: Boolean = true
)

@HiltViewModel
class YouViewModel @Inject constructor(
    private val settingsDataStore: SettingsDataStore
) : ViewModel() {

    val uiState: StateFlow<YouUiState> = combine(
        settingsDataStore.faceIdLockEnabled,
        settingsDataStore.gratitudeNudgeEnabled,
        settingsDataStore.gratitudeNudgeTime,
        settingsDataStore.weeklyReviewEnabled,
        settingsDataStore.nightModeEnabled,
        settingsDataStore.transcriptionLanguage,
        settingsDataStore.replayAudioEnabled
    ) { args ->
        YouUiState(
            faceIdEnabled = args[0] as Boolean,
            gratitudeNudgeEnabled = args[1] as Boolean,
            gratitudeNudgeTime = args[2] as String,
            weeklyReviewEnabled = args[3] as Boolean,
            nightModeEnabled = args[4] as Boolean,
            transcriptionLanguage = args[5] as String,
            replayAudioEnabled = args[6] as Boolean
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = YouUiState()
    )

    fun toggleFaceId() {
        viewModelScope.launch {
            settingsDataStore.setFaceIdLockEnabled(!uiState.value.faceIdEnabled)
        }
    }

    fun toggleGratitudeNudge() {
        viewModelScope.launch {
            settingsDataStore.setGratitudeNudgeEnabled(!uiState.value.gratitudeNudgeEnabled)
        }
    }

    fun toggleWeeklyReview() {
        viewModelScope.launch {
            settingsDataStore.setWeeklyReviewEnabled(!uiState.value.weeklyReviewEnabled)
        }
    }

    fun toggleNightMode() {
        viewModelScope.launch {
            settingsDataStore.setNightModeEnabled(!uiState.value.nightModeEnabled)
        }
    }

    fun toggleReplayAudio() {
        viewModelScope.launch {
            settingsDataStore.setReplayAudioEnabled(!uiState.value.replayAudioEnabled)
        }
    }
}
