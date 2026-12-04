package com.example.ember.audio.transcription

import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.util.Log
import com.example.ember.audio.AudioLimits
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.DataInputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Turns an audio file into what Whisper wants: 16 kHz mono floats between -1 and 1.
 *
 *  - Ember's own recordings (.wav, already 16 kHz mono) are read directly, in chunks.
 *  - Anything else (an imported m4a, mp3, ogg, a 44.1 kHz stereo wav…) goes through
 *    Android's MediaCodec decoder, then is mixed to mono and resampled.
 *
 * Audio longer than [AudioLimits.MAX_MINUTES] is cut off there, so a long file can't run the
 * phone out of memory.
 */
object AudioDecoder {

    private const val TAG = "AudioDecoder"
    private const val TARGET_SAMPLE_RATE = 16_000
    private const val MAX_SAMPLES = AudioLimits.MAX_SECONDS * TARGET_SAMPLE_RATE
    private const val TIMEOUT_US = 10_000L

    /** Null if the file can't be decoded. */
    suspend fun decode(file: File): FloatArray? = withContext(Dispatchers.IO) {
        try {
            when {
                // Recordings from older versions of Ember: raw 16 kHz samples with no header.
                file.extension.equals("pcm", ignoreCase = true) -> readPcm16(file, headerBytes = 0)
                hasEmberWavHeader(file) -> readPcm16(file, headerBytes = 44)
                else -> decodeWithMediaCodec(file)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Couldn't decode ${file.name}", e)
            null
        }
    }

    private fun hasEmberWavHeader(file: File): Boolean {
        if (file.length() < 44) return false
        val header = ByteArray(44)
        DataInputStream(file.inputStream()).use { it.readFully(header) }
        return isEmberWavHeader(header)
    }

    /** Reads little-endian 16-bit samples straight from the file, 64 KB at a time. */
    private fun readPcm16(file: File, headerBytes: Int): FloatArray {
        val sampleCount = ((file.length() - headerBytes) / 2).coerceIn(0, MAX_SAMPLES.toLong()).toInt()
        val samples = FloatArray(sampleCount)
        DataInputStream(file.inputStream().buffered()).use { input ->
            input.readFully(ByteArray(headerBytes))
            val chunk = ByteArray(64 * 1024)
            var i = 0
            while (i < sampleCount) {
                val bytes = minOf(chunk.size, (sampleCount - i) * 2)
                input.readFully(chunk, 0, bytes)
                for (b in 0 until bytes step 2) {
                    val s = (chunk[b].toInt() and 0xFF) or (chunk[b + 1].toInt() shl 8)
                    samples[i++] = s.toShort() / 32768f
                }
            }
        }
        return samples
    }

    private fun decodeWithMediaCodec(file: File): FloatArray? {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            extractor.setDataSource(file.absolutePath)
            val track = (0 until extractor.trackCount).firstOrNull {
                extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
            } ?: return null
            extractor.selectTrack(track)
            val format = extractor.getTrackFormat(track)

            codec = MediaCodec.createDecoderByType(format.getString(MediaFormat.KEY_MIME)!!)
            codec.configure(format, null, null, 0)
            codec.start()

            // The decoder tells us its real output format via INFO_OUTPUT_FORMAT_CHANGED;
            // until then, assume what the file says.
            var channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            var isFloat = false
            var resampler = Resampler(format.getInteger(MediaFormat.KEY_SAMPLE_RATE), TARGET_SAMPLE_RATE)

            // Size the buffer from the file's duration when known, to avoid regrowing it.
            val durationUs = if (format.containsKey(MediaFormat.KEY_DURATION)) format.getLong(MediaFormat.KEY_DURATION) else 0L
            val expected = (durationUs / 1_000_000.0 * TARGET_SAMPLE_RATE).toLong().coerceIn(TARGET_SAMPLE_RATE.toLong(), MAX_SAMPLES.toLong())
            val out = FloatList(initialCapacity = expected.toInt() + TARGET_SAMPLE_RATE, maxCapacity = MAX_SAMPLES)

            val info = MediaCodec.BufferInfo()
            var inputDone = false
            while (!out.isFull) {
                if (!inputDone) {
                    val inIndex = codec.dequeueInputBuffer(TIMEOUT_US)
                    if (inIndex >= 0) {
                        val inBuffer = codec.getInputBuffer(inIndex)!!
                        val size = extractor.readSampleData(inBuffer, 0)
                        if (size < 0) {
                            codec.queueInputBuffer(inIndex, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            codec.queueInputBuffer(inIndex, 0, size, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }

                val outIndex = codec.dequeueOutputBuffer(info, TIMEOUT_US)
                if (outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    val real = codec.outputFormat
                    channels = real.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                    isFloat = real.containsKey(MediaFormat.KEY_PCM_ENCODING) &&
                        real.getInteger(MediaFormat.KEY_PCM_ENCODING) == AudioFormat.ENCODING_PCM_FLOAT
                    resampler = Resampler(real.getInteger(MediaFormat.KEY_SAMPLE_RATE), TARGET_SAMPLE_RATE)
                } else if (outIndex >= 0) {
                    val outBuffer = codec.getOutputBuffer(outIndex)
                    if (outBuffer != null && info.size > 0) {
                        outBuffer.position(info.offset)
                        outBuffer.limit(info.offset + info.size)
                        addAsMono(outBuffer.order(ByteOrder.LITTLE_ENDIAN), channels, isFloat, resampler, out)
                    }
                    codec.releaseOutputBuffer(outIndex, false)
                    if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break
                }
            }
            return out.toFloatArray()
        } finally {
            runCatching { codec?.stop() }
            codec?.release()
            extractor.release()
        }
    }

    /** Averages each frame's channels into one sample and feeds it through the resampler. */
    private fun addAsMono(buffer: ByteBuffer, channels: Int, isFloat: Boolean, resampler: Resampler, out: FloatList) {
        val bytesPerFrame = channels * (if (isFloat) 4 else 2)
        while (buffer.remaining() >= bytesPerFrame && !out.isFull) {
            var sum = 0f
            repeat(channels) {
                sum += if (isFloat) buffer.float else buffer.short / 32768f
            }
            resampler.push(sum / channels, out)
        }
    }
}
