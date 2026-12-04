package com.example.ember.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.Instant

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey val id: String,
    val title: String,
    val dueAt: Instant?,
    val isReminder: Boolean,
    val isDone: Boolean,
    val sourceEntryId: String?,
    val createdAt: Instant,
    val calendarKey: String? = null
)
