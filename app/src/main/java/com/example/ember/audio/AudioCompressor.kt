package com.example.ember.audio

import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.DataInputStream
import java.io.File

/**
 * Shrinks a recording once it has been transcribed: 16 kHz .wav (~1.9 MB/min) → AAC .m4a
 * (~0.25 MB/min). Speech stays perfectly clear, and an hour of journaling fits in ~15 MB.
 */
object AudioCompressor {

    private const val TAG = "AudioCompressor"
    private const val BIT_RATE = 32_000
    private const val TIMEOUT_US = 10_000L

    /** Writes `<name>.m4a` next to [wav] and returns it, or null if compressing failed (the .wav is kept). */
    suspend fun wavToM4a(wav: File): File? = withContext(Dispatchers.IO) {
        val m4a = File(wav.parentFile, wav.nameWithoutExtension + ".m4a")
        try {
            encode(wav, m4a)
            m4a
        } catch (e: Exception) {
            Log.w(TAG, "Couldn't compress ${wav.name}", e)
            m4a.delete()
            null
        }
    }

    private fun encode(wav: File, m4a: File) {
        val format = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, AudioRecorder.SAMPLE_RATE, 1).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, BIT_RATE)
        }
        val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
        val muxer = MediaMuxer(m4a.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var muxerStarted = false
        try {
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            codec.start()

            val input = DataInputStream(wav.inputStream().buffered())
            input.readFully(ByteArray(AudioRecorder.WAV_HEADER_SIZE))
            var bytesLeft = wav.length() - AudioRecorder.WAV_HEADER_SIZE
            var bytesRead = 0L
            var track = -1
            var inputDone = false
            val info = MediaCodec.BufferInfo()

            input.use {
                while (true) {
                    // Feed raw PCM in…
                    if (!inputDone) {
                        val inIndex = codec.dequeueInputBuffer(TIMEOUT_US)
                        if (inIndex >= 0) {
                            val buffer = codec.getInputBuffer(inIndex)!!
                            val count = minOf(buffer.capacity().toLong(), bytesLeft).toInt() and 1.inv()  // whole samples
                            val presentationUs = bytesRead / 2 * 1_000_000L / AudioRecorder.SAMPLE_RATE
                            if (count <= 0) {
                                codec.queueInputBuffer(inIndex, 0, 0, presentationUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                val chunk = ByteArray(count)
                                input.readFully(chunk)
                                buffer.clear()
                                buffer.put(chunk)
                                codec.queueInputBuffer(inIndex, 0, count, presentationUs, 0)
                                bytesLeft -= count
                                bytesRead += count
                            }
                        }
                    }

                    // …and take AAC out.
                    val outIndex = codec.dequeueOutputBuffer(info, TIMEOUT_US)
                    if (outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        track = muxer.addTrack(codec.outputFormat)
                        muxer.start()
                        muxerStarted = true
                    } else if (outIndex >= 0) {
                        val isConfig = info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0
                        if (info.size > 0 && !isConfig && muxerStarted) {
                            muxer.writeSampleData(track, codec.getOutputBuffer(outIndex)!!, info)
                        }
                        codec.releaseOutputBuffer(outIndex, false)
                        if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break
                    }
                }
            }
        } finally {
            runCatching { codec.stop() }
            codec.release()
            if (muxerStarted) runCatching { muxer.stop() }
            muxer.release()
        }
        check(muxerStarted && m4a.length() > 0) { "Encoder produced no audio" }
    }
}
