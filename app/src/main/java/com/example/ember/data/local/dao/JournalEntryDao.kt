package com.example.ember.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.ember.data.local.entity.JournalEntryEntity
import kotlinx.coroutines.flow.Flow
import java.time.Instant

@Dao
interface JournalEntryDao {
    @Query("SELECT * FROM journal_entries WHERE isDeleted = 0 ORDER BY createdAt DESC")
    fun getAllEntries(): Flow<List<JournalEntryEntity>>

    @Query("SELECT * FROM journal_entries WHERE id = :id")
    fun getEntryById(id: String): Flow<JournalEntryEntity?>

    @Query("SELECT * FROM journal_entries WHERE id = :id")
    suspend fun getEntryByIdOnce(id: String): JournalEntryEntity?

    @Query("SELECT * FROM journal_entries WHERE isDeleted = 0 AND createdAt >= :start AND createdAt < :end ORDER BY createdAt DESC")
    fun getEntriesForRange(start: Instant, end: Instant): Flow<List<JournalEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntry(entry: JournalEntryEntity)

    @Update
    suspend fun updateEntry(entry: JournalEntryEntity)

    // --- Small targeted updates for background workers ---
    // A worker that runs for minutes must not write back a whole old copy of the entry:
    // that would undo edits (or a delete) the user made in the meantime. So each one
    // changes only its own columns.

    /** Ignored if the user deleted the entry while it was being transcribed. */
    @Query("UPDATE journal_entries SET transcript = :transcript, transcriptionStatus = :status WHERE id = :id AND isDeleted = 0")
    suspend fun updateTranscript(id: String, transcript: String, status: String)

    @Query("UPDATE journal_entries SET transcriptionStatus = :status WHERE id = :id")
    suspend fun setTranscriptionStatus(id: String, status: String)

    @Query("UPDATE journal_entries SET audioPath = :audioPath WHERE id = :id")
    suspend fun setAudioPath(id: String, audioPath: String?)

    @Query("UPDATE journal_entries SET isDeleted = 1, deletedAt = :deletedAt WHERE id = :id")
    suspend fun softDeleteEntry(id: String, deletedAt: Instant)

    @Query("UPDATE journal_entries SET isDeleted = 0, deletedAt = NULL WHERE id = :id")
    suspend fun restoreEntry(id: String)

    @Query("DELETE FROM journal_entries WHERE id = :id")
    suspend fun hardDeleteEntry(id: String)

    @Query("SELECT * FROM journal_entries WHERE isDeleted = 1 AND deletedAt <= :threshold")
    suspend fun getSoftDeletedEntriesOlderThan(threshold: Instant): List<JournalEntryEntity>

    @Query("SELECT * FROM journal_entries WHERE transcript LIKE :pattern AND isDeleted = 0 ORDER BY createdAt DESC")
    fun searchByTranscript(pattern: String): Flow<List<JournalEntryEntity>>

    @Query("SELECT * FROM journal_entries WHERE tags LIKE :tagPattern AND isDeleted = 0 ORDER BY createdAt DESC")
    suspend fun getEntriesContainingTag(tagPattern: String): List<JournalEntryEntity>

    // --- Export / delete everything ---

    @Query("SELECT * FROM journal_entries WHERE isDeleted = 0 ORDER BY createdAt ASC")
    suspend fun getAllOnce(): List<JournalEntryEntity>

    @Query("DELETE FROM journal_entries")
    suspend fun deleteAll()

    // --- One-shot reads used by the agent's tools ---

    @Query("SELECT * FROM journal_entries WHERE isDeleted = 0 AND transcript LIKE :pattern ORDER BY createdAt DESC LIMIT :limit")
    suspend fun searchOnce(pattern: String, limit: Int): List<JournalEntryEntity>

    @Query("SELECT * FROM journal_entries WHERE isDeleted = 0 AND createdAt >= :since ORDER BY createdAt DESC LIMIT :limit")
    suspend fun getSinceOnce(since: Instant, limit: Int): List<JournalEntryEntity>
}
