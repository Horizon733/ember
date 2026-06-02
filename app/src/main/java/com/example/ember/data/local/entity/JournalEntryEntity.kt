package com.example.ember.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.Instant

@Entity(tableName = "journal_entries")
data class JournalEntryEntity(
    @PrimaryKey val id: String,           // UUID string
    val createdAt: Instant,               // when the entry was created
    val title: String?,                   // optional, often null
    val transcript: String,               // empty string until Stage 3 wires whisper.cpp
    val audioPath: String?,               // absolute path to the audio file on disk
    val durationSeconds: Int,             // length of the audio in seconds
    val tags: List<String>,               // simple string tags for MVP
    val isGratitude: Boolean,
    val isEdited: Boolean,
    val transcriptionStatus: String = "PENDING",  // "PENDING" | "DONE" | "FAILED"
    val isDeleted: Boolean = false,
    val deletedAt: Instant? = null
)
