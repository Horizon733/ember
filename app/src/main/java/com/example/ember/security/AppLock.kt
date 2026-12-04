package com.example.ember.security

import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Remembers whether the journal is unlocked right now (only matters when App lock is on).
 *
 *  - Every fresh app start begins locked (this object is recreated with the process).
 *  - Leaving the app for more than [RELOCK_AFTER_MS] locks it again. The short grace period means
 *    a quick trip to the file picker or a rotation doesn't ask for your fingerprint again.
 */
@Singleton
class AppLock @Inject constructor() {

    private val _unlocked = MutableStateFlow(false)
    val unlocked: StateFlow<Boolean> = _unlocked.asStateFlow()

    private var backgroundedAt: Long? = null

    fun markUnlocked() {
        _unlocked.value = true
    }

    /** MainActivity.onStop */
    fun onAppBackgrounded() {
        backgroundedAt = SystemClock.elapsedRealtime()
    }

    /** MainActivity.onStart */
    fun onAppForegrounded() {
        val since = backgroundedAt ?: return
        if (SystemClock.elapsedRealtime() - since > RELOCK_AFTER_MS) _unlocked.value = false
    }

    companion object {
        private const val RELOCK_AFTER_MS = 30_000L
    }
}
