package com.example.ember.data.repository

import android.content.Context
import com.example.ember.data.local.dao.JournalEntryDao
import com.example.ember.data.local.entity.JournalEntryEntity
import com.example.ember.data.model.JournalEntry
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class JournalRepository @Inject constructor(
    private val dao: JournalEntryDao,
    @ApplicationContext private val context: Context
) {
    fun getAllEntries(): Flow<List<JournalEntry>> = dao.getAllEntries().map { entities ->
        entities.map { it.toDomain() }
    }

    fun getEntryById(id: String): Flow<JournalEntry?> = dao.getEntryById(id).map { it?.toDomain() }

    fun getEntriesForToday(): Flow<List<JournalEntry>> {
        val today = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant()
        val tomorrow = LocalDate.now().plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant()
        return dao.getEntriesForRange(today, tomorrow).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    suspend fun saveEntry(entry: JournalEntry) {
        dao.insertEntry(entry.toEntity())
    }

    suspend fun updateEntry(entry: JournalEntry) {
        dao.updateEntry(entry.toEntity())
    }

    suspend fun softDeleteEntry(entryId: String) {
        val now = Instant.now()
        dao.softDeleteEntry(entryId, now)
    }

    suspend fun restoreEntry(entryId: String) {
        dao.restoreEntry(entryId)
    }

    suspend fun hardDeleteEntry(entryId: String) {
        val entry = dao.getEntryByIdOnce(entryId) ?: return
        // Delete audio file from disk if present
        entry.audioPath?.let { 
            val file = File(it)
            if (file.exists()) {
                file.delete()
            }
        }
        dao.hardDeleteEntry(entryId)
    }

    suspend fun cleanupOldSoftDeletedEntries(thresholdSecondsAgo: Long = 30) {
        val threshold = Instant.now().minusSeconds(thresholdSecondsAgo)
        val toDelete = dao.getSoftDeletedEntriesOlderThan(threshold)
        toDelete.forEach { hardDeleteEntry(it.id) }
    }

    fun searchEntries(query: String): Flow<List<JournalEntry>> {
        if (query.isBlank()) return getAllEntries()
        // Naive substring match for MVP. Stage 4 will add semantic search.
        return dao.searchByTranscript("%${query.trim()}%").map { entities ->
            entities.map { it.toDomain() }
        }
    }

    suspend fun seedIfEmpty() {
        val entries = dao.getAllEntries().first()
        if (entries.isEmpty()) {
            com.example.ember.data.fake.FakeJournalData.sampleEntries.forEach { 
                dao.insertEntry(it.toEntity())
            }
        }
    }

    private fun JournalEntryEntity.toDomain() = JournalEntry(
        id = id,
        createdAt = createdAt,
        title = title,
        transcript = transcript,
        audioPath = audioPath,
        durationSeconds = durationSeconds,
        tags = tags,
        isGratitude = isGratitude,
        isEdited = isEdited,
        transcriptionStatus = transcriptionStatus,
        isDeleted = isDeleted,
        deletedAt = deletedAt
    )

    private fun JournalEntry.toEntity() = JournalEntryEntity(
        id = id,
        createdAt = createdAt,
        title = title,
        transcript = transcript,
        audioPath = audioPath,
        durationSeconds = durationSeconds,
        tags = tags,
        isGratitude = isGratitude,
        isEdited = isEdited,
        transcriptionStatus = transcriptionStatus,
        isDeleted = isDeleted,
        deletedAt = deletedAt
    )
}
