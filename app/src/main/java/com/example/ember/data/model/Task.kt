package com.example.ember.data.model

import java.time.Instant
import java.util.UUID

/**
 * A to-do or reminder the agent pulled out of a journal entry (or the user asked for).
 * A reminder is just a task with a time and a notification.
 */
data class Task(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val dueAt: Instant? = null,
    val isReminder: Boolean = false,
    val isDone: Boolean = false,
    val sourceEntryId: String? = null,
    val createdAt: Instant = Instant.now(),
    /** Set for tasks that mirror a phone-calendar event ("eventId@startMillis"); null for everything else. */
    val calendarKey: String? = null
)
