package com.example.ember.audio

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.inject.Inject
import kotlin.math.sqrt

data class RecordingState(
    val durationSeconds: Int,
    val amplitude: Float
)

/** The microphone couldn't be opened (no permission, or another app — e.g. a call — is using it). */
class MicUnavailableException : Exception("The microphone is not available")

/**
 * Records 16 kHz mono 16-bit audio — exactly what Whisper wants — straight into a .wav file.
 *
 * One AudioRecorder = one recording. A single loop owns the microphone and the file from start to
 * finish. [stop] only *asks* the loop to end and then waits for it, so the file is always complete
 * and closed before anyone reads it.
 */
class AudioRecorder @Inject constructor() {

    // Written from the UI thread, read by the recording loop on an IO thread → @Volatile.
    @Volatile private var stopRequested = false
    @Volatile private var paused = false

    /** Completed when the loop has closed the file (or never managed to open the mic). */
    private val finished = CompletableDeferred<Unit>()
    private var file: File? = null

    /**
     * Records into [wavFile]. Emits the elapsed time and loudness while it runs, and completes when
     * [stop]/[cancel] is called or after [AudioLimits.MAX_MINUTES].
     * Throws [MicUnavailableException] if the microphone can't be opened.
     */
    @SuppressLint("MissingPermission")   // the screen checks RECORD_AUDIO before starting
    fun record(wavFile: File): Flow<RecordingState> = flow {
        file = wavFile
        val minBuffer = AudioRecord.getMinBufferSize(SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        val recorder = try {
            AudioRecord(
                MediaRecorder.AudioSource.VOICE_RECOGNITION, SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, minBuffer * 2
            ).takeIf { it.state == AudioRecord.STATE_INITIALIZED }
        } catch (e: Exception) {
            null
        }
        if (recorder == null || minBuffer <= 0) {
            recorder?.release()
            file = null
            finished.complete(Unit)
            throw MicUnavailableException()
        }

        val out = RandomAccessFile(wavFile, "rw")
        out.setLength(0)
        out.write(ByteArray(WAV_HEADER_SIZE))   // placeholder; the real header needs the final size
        var samples = 0L

        try {
            recorder.startRecording()
            if (recorder.recordingState != AudioRecord.RECORDSTATE_RECORDING) throw MicUnavailableException()

            val buffer = ShortArray(minBuffer / 2)
            val bytes = ByteArray(buffer.size * 2)
            while (!stopRequested && currentCoroutineContext().isActive && samples < MAX_SAMPLES) {
                val read = recorder.read(buffer, 0, buffer.size)
                if (read < 0) throw MicUnavailableException()   // the mic was taken away mid-recording
                // While paused keep reading (so old sound doesn't pile up) but throw it away.
                if (read == 0 || paused) continue

                var sumSquares = 0.0
                for (i in 0 until read) {
                    val s = buffer[i].toInt()
                    bytes[2 * i] = (s and 0xFF).toByte()             // little-endian, as WAV wants
                    bytes[2 * i + 1] = ((s shr 8) and 0xFF).toByte()
                    sumSquares += (s * s).toDouble()
                }
                out.write(bytes, 0, read * 2)
                samples += read

                val rms = sqrt(sumSquares / read).toFloat() / 32768f
                emit(RecordingState((samples / SAMPLE_RATE).toInt(), rms.coerceIn(0f, 1f)))
            }
        } finally {
            runCatching { recorder.stop() }
            recorder.release()
            runCatching {
                out.seek(0)
                out.write(wavHeader(dataBytes = samples * 2))
            }
            out.close()
            finished.complete(Unit)
        }
    }.flowOn(Dispatchers.IO)

    fun pause() { paused = true }

    fun resume() { paused = false }

    /** Ends the recording and waits until the .wav file is fully written. Null if nothing was recorded. */
    suspend fun stop(): File? {
        stopRequested = true
        finished.await()
        return file
    }

    /** Ends the recording and deletes the file. */
    suspend fun cancel() {
        stop()?.delete()
    }

    companion object {
        const val SAMPLE_RATE = 16_000
        const val WAV_HEADER_SIZE = 44
        private const val MAX_SAMPLES = AudioLimits.MAX_SECONDS.toLong() * SAMPLE_RATE

        /** Standard 44-byte header for 16 kHz, mono, 16-bit PCM. */
        fun wavHeader(dataBytes: Long): ByteArray {
            val header = ByteBuffer.allocate(WAV_HEADER_SIZE).order(ByteOrder.LITTLE_ENDIAN)
            header.put("RIFF".toByteArray())
            header.putInt((dataBytes + 36).toInt())
            header.put("WAVE".toByteArray())
            header.put("fmt ".toByteArray())
            header.putInt(16)                       // fmt chunk size
            header.putShort(1)                      // PCM
            header.putShort(1)                      // mono
            header.putInt(SAMPLE_RATE)
            header.putInt(SAMPLE_RATE * 2)          // bytes per second
            header.putShort(2)                      // bytes per sample frame
            header.putShort(16)                     // bits per sample
            header.put("data".toByteArray())
            header.putInt(dataBytes.toInt())
            return header.array()
        }
    }
}
