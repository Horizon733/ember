package com.example.ember.audio.transcription

/**
 * Whisper marks silence and noises with tags such as "[BLANK_AUDIO]", "(music)" or "[ Silence ]".
 * They aren't words the user said, so they're removed before the transcript is saved.
 */
object TranscriptCleaner {
    private val tags = Regex("""\[[^\]]*]|\((?:music|silence|applause|laughs?|noise|inaudible)[^)]*\)""", RegexOption.IGNORE_CASE)
    private val spaces = Regex("""\s+""")

    fun clean(raw: String): String = raw.replace(tags, " ").replace(spaces, " ").trim()
}
