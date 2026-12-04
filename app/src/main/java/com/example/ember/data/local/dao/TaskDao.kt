package com.example.ember.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.ember.data.local.entity.TaskEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    /** Open tasks first (soonest due first), then finished ones. */
    @Query("SELECT * FROM tasks ORDER BY isDone ASC, dueAt IS NULL, dueAt ASC, createdAt DESC")
    fun observeAll(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE isDone = 0 ORDER BY dueAt IS NULL, dueAt ASC LIMIT :limit")
    suspend fun getOpen(limit: Int): List<TaskEntity>

    @Query("SELECT COUNT(*) FROM tasks WHERE isDone = 0 AND LOWER(title) = LOWER(:title)")
    suspend fun countOpenWithTitle(title: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(task: TaskEntity)

    @Query("UPDATE tasks SET isDone = :done WHERE id = :id")
    suspend fun setDone(id: String, done: Boolean)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun delete(id: String)

    @Query("SELECT * FROM tasks WHERE dueAt >= :from AND dueAt < :to ORDER BY dueAt")
    suspend fun getDueBetween(from: java.time.Instant, to: java.time.Instant): List<TaskEntity>

    // --- Calendar sync ---

    @Query("SELECT * FROM tasks WHERE calendarKey IS NOT NULL")
    suspend fun getCalendarTasks(): List<TaskEntity>

    /** A task from the old one-off import (no key yet) that matches an event — adopt it instead of duplicating. */
    @Query("SELECT * FROM tasks WHERE calendarKey IS NULL AND title = :title AND dueAt = :dueAt LIMIT 1")
    suspend fun findUnlinked(title: String, dueAt: java.time.Instant): TaskEntity?

    // --- Export / delete everything ---

    @Query("SELECT * FROM tasks")
    suspend fun getAllOnce(): List<TaskEntity>

    @Query("DELETE FROM tasks")
    suspend fun deleteAll()
}
