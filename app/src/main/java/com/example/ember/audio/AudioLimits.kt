package com.example.ember.audio

/**
 * Whisper needs the whole recording in memory as 16 kHz floats (≈ 3.8 MB per minute).
 * An hour is ≈ 230 MB — about the most a mid-range phone can spare, so we stop there.
 */
object AudioLimits {
    const val MAX_MINUTES = 60
    const val MAX_SECONDS = MAX_MINUTES * 60
}
