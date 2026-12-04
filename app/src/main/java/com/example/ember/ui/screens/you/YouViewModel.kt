package com.example.ember.ui.screens.you

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ember.ai.GemmaEngine
import com.example.ember.ai.ModelManager
import com.example.ember.ai.ModelState
import com.example.ember.data.DataWiper
import com.example.ember.data.backup.JournalBackup
import com.example.ember.data.local.SettingsDataStore
import com.example.ember.data.local.ThemeMode
import com.example.ember.notifications.NudgeWorker
import com.example.ember.security.AppLock
import com.example.ember.ui.SnackbarManager
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class YouUiState(
    val userName: String = "",
    val appLockEnabled: Boolean = false,
    val gratitudeNudgeEnabled: Boolean = false,
    val gratitudeNudgeTime: String = "21:00",
    val weeklyReviewEnabled: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val keepOriginalAudio: Boolean = true,
    val showPerfOverlay: Boolean = false,
    /** Size of the downloaded AI model on disk, 0 if none. */
    val modelBytes: Long = 0
)

@HiltViewModel
class YouViewModel @Inject constructor(
    private val settings: SettingsDataStore,
    private val appLock: AppLock,
    private val backup: JournalBackup,
    private val wiper: DataWiper,
    private val modelManager: ModelManager,
    private val gemmaEngine: GemmaEngine,
    private val snackbar: SnackbarManager,
    @ApplicationContext private val context: Context
) : ViewModel() {

    val uiState: StateFlow<YouUiState> = combine<Any, YouUiState>(
        settings.userName,
        settings.appLockEnabled,
        settings.gratitudeNudgeEnabled,
        settings.gratitudeNudgeTime,
        settings.weeklyReviewEnabled,
        settings.themeMode,
        settings.keepOriginalAudio,
        settings.showPerfOverlay,
        modelManager.state          // re-read the model size whenever it is downloaded or removed
    ) { args ->
        YouUiState(
            userName = args[0] as String,
            appLockEnabled = args[1] as Boolean,
            gratitudeNudgeEnabled = args[2] as Boolean,
            gratitudeNudgeTime = args[3] as String,
            weeklyReviewEnabled = args[4] as Boolean,
            themeMode = args[5] as ThemeMode,
            keepOriginalAudio = args[6] as Boolean,
            showPerfOverlay = args[7] as Boolean,
            modelBytes = if (args[8] == ModelState.Ready) modelManager.downloadedBytes() else 0L
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = YouUiState()
    )

    fun setUserName(name: String) = viewModelScope.launch { settings.setUserName(name) }

    /** Call only after the user has just passed the fingerprint/PIN check. */
    fun setAppLock(enabled: Boolean) = viewModelScope.launch {
        if (enabled) appLock.markUnlocked()
        settings.setAppLockEnabled(enabled)
    }

    fun setGratitudeNudge(enabled: Boolean) = viewModelScope.launch {
        settings.setGratitudeNudgeEnabled(enabled)
        NudgeWorker.scheduleGratitude(context, enabled, settings.gratitudeNudgeTime.first())
    }

    fun setGratitudeNudgeTime(time: String) = viewModelScope.launch {
        settings.setGratitudeNudgeTime(time)
        NudgeWorker.scheduleGratitude(context, settings.gratitudeNudgeEnabled.first(), time)
    }

    fun setWeeklyReview(enabled: Boolean) = viewModelScope.launch {
        settings.setWeeklyReviewEnabled(enabled)
        NudgeWorker.scheduleWeeklyReview(context, enabled)
    }

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { settings.setThemeMode(mode) }

    fun toggleKeepOriginalAudio() = viewModelScope.launch {
        settings.setKeepOriginalAudio(!uiState.value.keepOriginalAudio)
    }

    fun togglePerfOverlay() = viewModelScope.launch {
        settings.setShowPerfOverlay(!uiState.value.showPerfOverlay)
    }

    // --- Your data ---

    fun exportTo(uri: Uri) = viewModelScope.launch {
        runCatching { backup.export(uri) }
            .onSuccess { snackbar.showSnackbar("Exported ${it} entries") }
            .onFailure { snackbar.showSnackbar("Export failed: ${it.message}") }
    }

    fun importFrom(uri: Uri) = viewModelScope.launch {
        runCatching { backup.import(uri) }
            .onSuccess { snackbar.showSnackbar(if (it == 0) "Nothing new to import" else "Imported $it entries") }
            .onFailure { snackbar.showSnackbar("Import failed: ${it.message}") }
    }

    fun deleteAllData() = viewModelScope.launch {
        wiper.deleteEverything()
        snackbar.showSnackbar("All entries, recordings and tasks were deleted")
    }

    fun removeModel() = viewModelScope.launch {
        gemmaEngine.release()
        modelManager.deleteDownloaded()
        snackbar.showSnackbar("AI model removed. You can download it again from Ask.")
    }
}
