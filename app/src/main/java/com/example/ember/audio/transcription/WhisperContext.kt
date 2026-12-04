package com.example.ember.audio.transcription

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class WhisperContext private constructor(private val ptr: Long) {

    suspend fun transcribe(audioSamples: FloatArray, language: String = "en"): String =
        withContext(Dispatchers.Default) {
            if (ptr == 0L) return@withContext ""
            // The native side hands back raw UTF-8 bytes (safe for every language and emoji).
            nativeTranscribe(ptr, audioSamples, language).decodeToString()
        }

    fun close() {
        if (ptr != 0L) {
            nativeFree(ptr)
        }
    }

    private external fun nativeTranscribe(ptr: Long, audio: FloatArray, language: String): ByteArray
    private external fun nativeFree(ptr: Long)

    companion object {
        init {
            System.loadLibrary("whisper-android")
        }

        private external fun nativeLoad(modelPath: String): Long

        suspend fun createFromAsset(context: Context, assetPath: String): WhisperContext =
            withContext(Dispatchers.IO) {
                val modelFile = File(context.filesDir, assetPath)
                if (!modelFile.exists()) {
                    // Copy to a temporary name first and rename at the end: if the app is killed
                    // half-way, we never leave a broken model behind that looks finished.
                    modelFile.parentFile?.mkdirs()
                    val partFile = File(modelFile.path + ".part")
                    context.assets.open(assetPath).use { input ->
                        partFile.outputStream().use { output -> input.copyTo(output) }
                    }
                    check(partFile.renameTo(modelFile)) { "Couldn't prepare the speech model" }
                }

                val ptr = nativeLoad(modelFile.absolutePath)
                if (ptr == 0L) {
                    // Probably a damaged copy; delete it so the next try copies it again.
                    modelFile.delete()
                    throw RuntimeException("Failed to load whisper model from ${modelFile.absolutePath}")
                }
                WhisperContext(ptr)
            }
    }
}
