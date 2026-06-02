package com.example.ember.audio

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.sqrt

data class RecordingState(
    val durationSeconds: Int,
    val amplitude: Float
)

data class RecordingResult(
    val file: File,
    val durationSeconds: Int,
    val averageAmplitude: Float
)

@Singleton
class AudioRecorder @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private var audioRecord: AudioRecord? = null
    private var isRecording = false
    private var isPaused = false
    private var currentFile: File? = null
    
    private val sampleRate = 16000
    private val channelConfig = AudioFormat.CHANNEL_IN_MONO
    private val audioFormat = AudioFormat.ENCODING_PCM_16BIT
    private val bufferSize = AudioRecord.getMinBufferSize(sampleRate, channelConfig, audioFormat)

    @SuppressLint("MissingPermission")
    fun startRecording(outputFile: File): Flow<RecordingState> = flow {
        currentFile = outputFile
        audioRecord = AudioRecord(
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            sampleRate,
            channelConfig,
            audioFormat,
            bufferSize
        )

        val buffer = ShortArray(bufferSize / 2)
        audioRecord?.startRecording()
        isRecording = true
        isPaused = false

        var totalSamplesRead = 0L
        var sumAmplitude = 0f
        var amplitudeCount = 0

        val outputStream = FileOutputStream(outputFile)

        while (isRecording && currentCoroutineContext().isActive) {
            if (!isPaused) {
                val read = audioRecord?.read(buffer, 0, buffer.size) ?: 0
                if (read > 0) {
                    // Write raw PCM
                    val byteBuffer = ByteBuffer.allocate(read * 2)
                    byteBuffer.order(ByteOrder.LITTLE_ENDIAN)
                    for (i in 0 until read) {
                        byteBuffer.putShort(buffer[i])
                    }
                    outputStream.write(byteBuffer.array())

                    // Calculate RMS amplitude
                    var sum = 0.0
                    for (i in 0 until read) {
                        sum += buffer[i] * buffer[i]
                    }
                    val rms = sqrt(sum / read).toFloat()
                    val normalizedAmplitude = (rms / 32768f).coerceIn(0f, 1f)
                    
                    sumAmplitude += normalizedAmplitude
                    amplitudeCount++
                    totalSamplesRead += read
                    
                    val durationSeconds = (totalSamplesRead / sampleRate).toInt()
                    emit(RecordingState(durationSeconds, normalizedAmplitude))
                }
            } else {
                delay(100) // Sleep while paused
            }
        }
        outputStream.close()
    }.flowOn(Dispatchers.IO)

    fun pauseRecording() {
        isPaused = true
    }

    fun resumeRecording() {
        isPaused = false
    }

    suspend fun stopRecording(): RecordingResult = withContext(Dispatchers.IO) {
        isRecording = false
        audioRecord?.stop()
        audioRecord?.release()
        audioRecord = null
        
        val pcmFile = currentFile ?: throw IllegalStateException("No recording in progress")
        
        // Wrap in WAV for playback
        val wavFile = File(pcmFile.parent, pcmFile.nameWithoutExtension + ".wav")
        copyPcmToWav(pcmFile, wavFile)
        
        // Return the WAV file for playback compatibility
        RecordingResult(wavFile, 0, 0f) // Simplified stats for now
    }

    fun cancelRecording() {
        isRecording = false
        audioRecord?.stop()
        audioRecord?.release()
        audioRecord = null
        currentFile?.delete()
        currentFile = null
    }

    private fun copyPcmToWav(pcmFile: File, wavFile: File) {
        val pcmData = pcmFile.readBytes()
        FileOutputStream(wavFile).use { out ->
            writeWavHeader(out, 1, sampleRate, 16, pcmData.size.toLong())
            out.write(pcmData)
        }
    }

    private fun writeWavHeader(
        out: FileOutputStream,
        channels: Int,
        sampleRate: Int,
        bitsPerSample: Int,
        dataLength: Long
    ) {
        val byteRate = (sampleRate * channels * bitsPerSample / 8).toLong()
        val totalLength = dataLength + 36

        val header = ByteBuffer.allocate(44).apply {
            order(ByteOrder.LITTLE_ENDIAN)
            put("RIFF".toByteArray())
            putInt(totalLength.toInt())
            put("WAVE".toByteArray())
            put("fmt ".toByteArray())
            putInt(16) // Subchunk1Size
            putShort(1.toShort()) // AudioFormat (PCM)
            putShort(channels.toShort())
            putInt(sampleRate)
            putInt(byteRate.toInt())
            putShort((channels * bitsPerSample / 8).toShort()) // BlockAlign
            putShort(bitsPerSample.toShort())
            put("data".toByteArray())
            putInt(dataLength.toInt())
        }
        out.write(header.array())
    }
}
