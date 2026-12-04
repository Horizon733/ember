package com.example.ember.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ember.data.local.SettingsDataStore
import com.example.ember.data.local.ThemeMode
import com.example.ember.data.preferences.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Everything the app needs to know before drawing its first screen. */
data class AppStartState(
    val onboardingCompleted: Boolean,
    val appLockEnabled: Boolean,
    val themeMode: ThemeMode,
    val showPerfOverlay: Boolean
)

@HiltViewModel
class MainViewModel @Inject constructor(
    private val userPreferencesRepository: UserPreferencesRepository,
    settingsDataStore: SettingsDataStore
) : ViewModel() {

    /**
     * Null until the settings have been read from disk. While it's null the splash screen stays up,
     * so a returning user never sees a flash of the onboarding screen.
     */
    val startState: StateFlow<AppStartState?> = combine(
        userPreferencesRepository.onboardingCompleted,
        settingsDataStore.appLockEnabled,
        settingsDataStore.themeMode,
        settingsDataStore.showPerfOverlay
    ) { onboarded, lock, theme, perf -> AppStartState(onboarded, lock, theme, perf) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun completeOnboarding() {
        viewModelScope.launch {
            userPreferencesRepository.setOnboardingCompleted(true)
        }
    }
}
