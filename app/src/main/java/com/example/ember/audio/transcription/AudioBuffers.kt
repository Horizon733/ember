package com.example.ember.audio.transcription

// Small pure-Kotlin helpers for AudioDecoder. No Android classes here, so they are unit-tested
// on the JVM (see AudioBuffersTest).

/**
 * A FloatArray that grows as samples arrive — like ArrayList<Float> but without boxing every
 * sample into an object (an hour of audio as List<Float> would need ~1 GB).
 */
class FloatList(initialCapacity: Int, private val maxCapacity: Int) {
    private var data = FloatArray(initialCapacity.coerceIn(1, maxCapacity))
    var size = 0
        private set

    val isFull get() = size >= maxCapacity

    fun add(value: Float) {
        if (size == data.size) {
            if (size >= maxCapacity) return
            data = data.copyOf(minOf(data.size * 2, maxCapacity))
        }
        data[size++] = value
    }

    fun toFloatArray(): FloatArray = if (size == data.size) data else data.copyOf(size)
}

/**
 * Converts a stream of samples from one sample rate to another, one sample at a time, by drawing
 * a straight line between neighbouring samples (linear interpolation). Good enough for speech.
 */
class Resampler(private val fromRate: Int, private val toRate: Int) {
    private val step = fromRate.toDouble() / toRate   // input samples per output sample
    private var position = 0.0                        // next output point, between previous (0) and current (1)
    private var previous = 0f
    private var hasPrevious = false

    fun push(sample: Float, out: FloatList) {
        if (fromRate == toRate) {
            out.add(sample)
            return
        }
        if (!hasPrevious) {
            previous = sample
            hasPrevious = true
            return
        }
        while (position < 1.0) {
            out.add(previous + (sample - previous) * position.toFloat())
            position += step
        }
        position -= 1.0
        previous = sample
    }
}

/**
 * True if these first 44 bytes are the exact WAV header Ember's own recorder writes
 * (PCM, mono, 16 kHz, 16-bit, data right after the header). Those files can be read directly;
 * anything else goes through Android's decoder.
 */
fun isEmberWavHeader(header: ByteArray): Boolean {
    if (header.size < 44) return false
    fun text(at: Int) = String(header, at, 4, Charsets.US_ASCII)
    fun u16(at: Int) = (header[at].toInt() and 0xFF) or ((header[at + 1].toInt() and 0xFF) shl 8)
    fun u32(at: Int) = u16(at) or (u16(at + 2) shl 16)
    return text(0) == "RIFF" && text(8) == "WAVE" && text(12) == "fmt " &&
        u32(16) == 16 &&        // plain PCM fmt chunk
        u16(20) == 1 &&         // PCM
        u16(22) == 1 &&         // mono
        u32(24) == 16_000 &&
        u16(34) == 16 &&        // 16-bit
        text(36) == "data"
}
