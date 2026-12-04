package com.example.ember.data.repository

import com.example.ember.data.local.dao.JournalEntryDao
import com.example.ember.data.local.entity.JournalEntryEntity
import com.example.ember.data.model.JournalEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class JournalRepository @Inject constructor(
    private val dao: JournalEntryDao
) {
    fun getAllEntries(): Flow<List<JournalEntry>> = dao.getAllEntries().map { entities ->
        entities.map { it.toDomain() }
    }

    fun getEntryById(id: String): Flow<JournalEntry?> = dao.getEntryById(id).map { it?.toDomain() }

    fun getEntriesForToday(): Flow<List<JournalEntry>> {
        val today = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant()
        val tomorrow = LocalDate.now().plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant()
        return getEntriesBetween(today, tomorrow)
    }

    /** Entries with start <= createdAt < end, newest first. */
    fun getEntriesBetween(start: Instant, end: Instant): Flow<List<JournalEntry>> =
        dao.getEntriesForRange(start, end).map { entities -> entities.map { it.toDomain() } }

    suspend fun saveEntry(entry: JournalEntry) {
        dao.insertEntry(entry.toEntity())
    }

    /** For user edits from the UI. Background workers use the targeted updates below instead. */
    suspend fun updateEntry(entry: JournalEntry) {
        dao.updateEntry(entry.toEntity())
    }

    /** Writes only the transcript + status, and only if the entry wasn't deleted meanwhile. */
    suspend fun saveTranscript(entryId: String, transcript: String, status: String) {
        dao.updateTranscript(entryId, transcript, status)
    }

    suspend fun setTranscriptionStatus(entryId: String, status: String) {
        dao.setTranscriptionStatus(entryId, status)
    }

    suspend fun setAudioPath(entryId: String, audioPath: String?) {
        dao.setAudioPath(entryId, audioPath)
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

    /** Entries matching ANY word of [query]. Simple keyword search — no embeddings needed. */
    suspend fun searchOnce(query: String, limit: Int = 3): List<JournalEntry> {
        val words = query.lowercase().split(Regex("\\W+")).filter { it.length > 2 }.ifEmpty { listOf(query) }
        return words
            .flatMap { dao.searchOnce("%$it%", limit) }
            .groupingBy { it.id }.eachCount()            // entries matching more words rank higher
            .entries.sortedByDescending { it.value }
            .take(limit)
            .mapNotNull { dao.getEntryByIdOnce(it.key)?.toDomain() }
    }

    suspend fun getRecentOnce(days: Long, limit: Int = 5): List<JournalEntry> =
        dao.getSinceOnce(Instant.now().minusSeconds(days * 86_400), limit).map { it.toDomain() }

    suspend fun getEntryOnce(id: String): JournalEntry? = dao.getEntryByIdOnce(id)?.toDomain()

    /** Every non-deleted entry, oldest first (for Export). */
    suspend fun getAllOnce(): List<JournalEntry> = dao.getAllOnce().map { it.toDomain() }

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
