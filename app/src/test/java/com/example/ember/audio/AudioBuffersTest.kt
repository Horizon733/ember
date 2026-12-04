package com.example.ember.audio

import com.example.ember.audio.transcription.FloatList
import com.example.ember.audio.transcription.Resampler
import com.example.ember.audio.transcription.isEmberWavHeader
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioBuffersTest {

    @Test
    fun floatList_growsAndStopsAtItsLimit() {
        val list = FloatList(initialCapacity = 2, maxCapacity = 5)
        repeat(10) { list.add(it.toFloat()) }
        assertEquals(5, list.size)
        assertTrue(list.isFull)
        assertArrayEquals(floatArrayOf(0f, 1f, 2f, 3f, 4f), list.toFloatArray(), 0f)
    }

    @Test
    fun resampler_sameRate_passesSamplesThrough() {
        val out = FloatList(16, 16)
        val resampler = Resampler(16_000, 16_000)
        listOf(0.1f, 0.2f, 0.3f).forEach { resampler.push(it, out) }
        assertArrayEquals(floatArrayOf(0.1f, 0.2f, 0.3f), out.toFloatArray(), 0f)
    }

    @Test
    fun resampler_48kTo16k_keepsEveryThirdSample() {
        val out = FloatList(16, 100)
        val resampler = Resampler(48_000, 16_000)
        (0 until 9).forEach { resampler.push(it.toFloat(), out) }
        assertArrayEquals(floatArrayOf(0f, 3f, 6f), out.toFloatArray(), 1e-5f)
    }

    @Test
    fun resampler_8kTo16k_addsPointsHalfwayBetween() {
        val out = FloatList(16, 100)
        val resampler = Resampler(8_000, 16_000)
        listOf(0f, 1f, 2f).forEach { resampler.push(it, out) }
        assertArrayEquals(floatArrayOf(0f, 0.5f, 1f, 1.5f), out.toFloatArray(), 1e-5f)
    }

    @Test
    fun resampler_44100To16k_givesTheRightLength() {
        val out = FloatList(32_000, 32_000)
        val resampler = Resampler(44_100, 16_000)
        repeat(44_100) { resampler.push(0f, out) }   // one second in…
        assertEquals(16_000.0, out.size.toDouble(), 2.0)  // …one second out
    }

    @Test
    fun wavHeader_writtenByRecorder_isRecognised() {
        assertTrue(isEmberWavHeader(AudioRecorder.wavHeader(dataBytes = 32_000)))
    }

    @Test
    fun wavHeader_otherFormats_areNotRecognised() {
        val stereo = AudioRecorder.wavHeader(32_000).also { it[22] = 2 }
        val rate44k = AudioRecorder.wavHeader(32_000).also { it[24] = 0x44; it[25] = 0xAC.toByte(); it[26] = 0 }
        assertFalse(isEmberWavHeader(stereo))
        assertFalse(isEmberWavHeader(rate44k))
        assertFalse(isEmberWavHeader(ByteArray(10)))
        assertFalse(isEmberWavHeader("ID3 an mp3 file, not a wav at all.........".toByteArray()))
    }
}
