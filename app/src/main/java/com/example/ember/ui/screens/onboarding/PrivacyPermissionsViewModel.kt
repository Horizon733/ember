package com.example.ember.ui.screens.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ember.data.local.SettingsDataStore
import com.example.ember.security.AppLock
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Only App lock is Ember's own setting. Microphone, notifications and calendar are Android
 * permissions — the screen reads them live from the system, so the switches never lie.
 */
@HiltViewModel
class PrivacyPermissionsViewModel @Inject constructor(
    private val settings: SettingsDataStore,
    private val appLock: AppLock
) : ViewModel() {

    val appLockEnabled: StateFlow<Boolean> = settings.appLockEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    /** Call only after the user has just passed the fingerprint/PIN check. */
    fun setAppLock(enabled: Boolean) {
        viewModelScope.launch {
            if (enabled) appLock.markUnlocked()   // they just proved it's them — don't lock them out now
            settings.setAppLockEnabled(enabled)
        }
    }
}
