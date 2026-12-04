package com.example.ember.audio.transcription

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TranscriptionService @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private var whisperContext: WhisperContext? = null
    private val mutex = Mutex()   // held for the whole transcription so release() can't free it mid-use

    /** Throws if the audio can't be read, so the entry is marked as failed (and can be retried). */
    suspend fun transcribe(audioFile: File): String {
        val samples = AudioDecoder.decode(audioFile) ?: error("Couldn't read the audio file")
        if (samples.isEmpty()) return ""

        val raw = mutex.withLock {
            val ctx = whisperContext ?: WhisperContext.createFromAsset(
                context, "models/whisper-base.bin"
            ).also { whisperContext = it }
            ctx.transcribe(samples, LANGUAGE)
        }
        return TranscriptCleaner.clean(raw)
    }

    companion object {
        /** The bundled model (whisper base.en) is English-only. A multilingual model would need a different file. */
        const val LANGUAGE = "en"
    }

    /** Frees Whisper's memory. Skipped if a transcription is running right now. */
    fun release() {
        if (!mutex.tryLock()) return
        try {
            whisperContext?.close()
            whisperContext = null
        } finally {
            mutex.unlock()
        }
    }
}
