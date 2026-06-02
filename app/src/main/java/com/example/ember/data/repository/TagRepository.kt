package com.example.ember.data.repository

import com.example.ember.data.local.dao.JournalEntryDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TagRepository @Inject constructor(
    private val journalDao: JournalEntryDao
) {
    fun getAllTags(): Flow<List<TagSummary>> {
        return journalDao.getAllEntries().map { entries ->
            entries.flatMap { it.tags }
                .groupingBy { it }
                .eachCount()
                .map { (tag, count) -> TagSummary(tag, count) }
                .sortedByDescending { it.count }
        }
    }

    suspend fun renameTag(oldName: String, newName: String) {
        val trimmedNew = newName.trim()
        if (trimmedNew.isBlank() || trimmedNew == oldName) return
        
        // Use LIKE to find entries containing the tag in the comma-separated string
        val affected = journalDao.getEntriesContainingTag("%$oldName%")
        affected.forEach { entity ->
            // Filter to ensure it's the exact tag (since LIKE might be fuzzy if not careful)
            if (entity.tags.contains(oldName)) {
                val updatedTags = entity.tags.map { if (it == oldName) trimmedNew else it }.distinct()
                journalDao.updateEntry(entity.copy(tags = updatedTags))
            }
        }
    }

    suspend fun deleteTagGlobally(tagName: String) {
        val affected = journalDao.getEntriesContainingTag("%$tagName%")
        affected.forEach { entity ->
            if (entity.tags.contains(tagName)) {
                val updatedTags = entity.tags.filterNot { it == tagName }
                journalDao.updateEntry(entity.copy(tags = updatedTags))
            }
        }
    }

    suspend fun addTagToEntry(entryId: String, tag: String) {
        val entity = journalDao.getEntryByIdOnce(entryId) ?: return
        val normalized = tag.trim().lowercase()
        if (normalized.isBlank() || normalized in entity.tags) return
        journalDao.updateEntry(entity.copy(tags = entity.tags + normalized))
    }

    suspend fun removeTagFromEntry(entryId: String, tag: String) {
        val entity = journalDao.getEntryByIdOnce(entryId) ?: return
        journalDao.updateEntry(entity.copy(tags = entity.tags - tag))
    }
}

data class TagSummary(val name: String, val count: Int)
