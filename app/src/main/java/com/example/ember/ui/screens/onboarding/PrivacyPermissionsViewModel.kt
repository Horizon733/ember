package com.example.ember.ui.screens.onboarding

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class PrivacyPermissionsUiState(
    val micGranted: Boolean = false,
    val biometricEnabled: Boolean = false,
    val notificationsGranted: Boolean = false,
)

class PrivacyPermissionsViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(PrivacyPermissionsUiState())
    val uiState: StateFlow<PrivacyPermissionsUiState> = _uiState.asStateFlow()

    fun toggleMic() {
        _uiState.update { it.copy(micGranted = !it.micGranted) }
    }

    fun toggleBiometric() {
        _uiState.update { it.copy(biometricEnabled = !it.biometricEnabled) }
    }

    fun toggleNotifications() {
        _uiState.update { it.copy(notificationsGranted = !it.notificationsGranted) }
    }
}
