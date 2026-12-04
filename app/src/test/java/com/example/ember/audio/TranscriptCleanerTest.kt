package com.example.ember.audio

import com.example.ember.audio.transcription.TranscriptCleaner
import org.junit.Assert.assertEquals
import org.junit.Test

class TranscriptCleanerTest {

    @Test
    fun removesWhisperTags() {
        assertEquals("", TranscriptCleaner.clean(" [BLANK_AUDIO]"))
        assertEquals("Hello there.", TranscriptCleaner.clean("[ Silence ] Hello there. (music)"))
    }

    @Test
    fun collapsesSpacesAndKeepsWords() {
        assertEquals("I felt calm (mostly) today.", TranscriptCleaner.clean("  I felt   calm (mostly)\n today. "))
    }

    @Test
    fun keepsNonEnglishText() {
        assertEquals("आज मैं खुश हूँ 😊", TranscriptCleaner.clean(" आज मैं खुश हूँ 😊 [BLANK_AUDIO]"))
    }
}
