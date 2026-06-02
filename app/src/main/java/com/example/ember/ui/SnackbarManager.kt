package com.example.ember.ui

import androidx.compose.material3.SnackbarDuration
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SnackbarManager @Inject constructor() {
    private val _events = MutableSharedFlow<SnackbarEvent>(extraBufferCapacity = 1)
    val events: SharedFlow<SnackbarEvent> = _events.asSharedFlow()

    suspend fun showSnackbar(
        message: String,
        actionLabel: String? = null,
        duration: SnackbarDuration = SnackbarDuration.Short,
        onAction: (suspend () -> Unit)? = null
    ) {
        _events.emit(SnackbarEvent(message, actionLabel, duration, onAction))
    }
}

data class SnackbarEvent(
    val message: String,
    val actionLabel: String?,
    val duration: SnackbarDuration,
    val onAction: (suspend () -> Unit)?
)
