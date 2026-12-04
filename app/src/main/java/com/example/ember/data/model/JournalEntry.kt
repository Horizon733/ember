package com.example.ember.data.model

import java.time.Instant
import java.util.UUID

data class JournalEntry(
    val id: String = UUID.randomUUID().toString(),
    val createdAt: Instant,
    val title: String? = null,
    val transcript: String,
    val audioPath: String? = null,
    val durationSeconds: Int = 0,
    val tags: List<String> = emptyList(),
    val isGratitude: Boolean = false,
    val isEdited: Boolean = false,
    val transcriptionStatus: String = "DONE", // Default to DONE for existing entries/fakes
    val isDeleted: Boolean = false,
    val deletedAt: Instant? = null
)

object TranscriptionStatus {
    const val PENDING = "PENDING"
    const val DONE = "DONE"
    const val FAILED = "FAILED"
}
