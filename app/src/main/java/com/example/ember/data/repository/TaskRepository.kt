package com.example.ember.data.repository

import android.content.Context
import com.example.ember.data.calendar.CalendarEvent
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import com.example.ember.data.local.dao.TaskDao
import com.example.ember.data.local.entity.TaskEntity
import com.example.ember.data.model.Task
import com.example.ember.reminders.ReminderWorker
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/** Single source of truth for tasks. Also keeps reminder notifications in sync. */
@Singleton
class TaskRepository @Inject constructor(
    private val dao: TaskDao,
    @ApplicationContext private val context: Context
) {
    fun observeTasks(): Flow<List<Task>> = dao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun getOpenTasks(limit: Int = 10): List<Task> = dao.getOpen(limit).map { it.toDomain() }

    suspend fun getTasksOn(date: java.time.LocalDate): List<Task> {
        val zone = java.time.ZoneId.systemDefault()
        return dao.getDueBetween(date.atStartOfDay(zone).toInstant(), date.plusDays(1).atStartOfDay(zone).toInstant())
            .map { it.toDomain() }
    }

    /** Returns false if an identical open task already exists (small models like to repeat themselves). */
    suspend fun add(task: Task): Boolean {
        if (dao.countOpenWithTitle(task.title) > 0) return false
        dao.insert(task.toEntity())
        if (task.isReminder && task.dueAt != null && task.dueAt.isAfter(Instant.now())) {
            ReminderWorker.schedule(context, task)
        }
        return true
    }

    suspend fun setDone(task: Task, done: Boolean) {
        dao.setDone(task.id, done)
        if (done) ReminderWorker.cancel(context, task.id)
        else if (task.isReminder && task.dueAt?.isAfter(Instant.now()) == true) ReminderWorker.schedule(context, task)
    }

    suspend fun delete(task: Task) {
        dao.delete(task.id)
        ReminderWorker.cancel(context, task.id)
    }

    data class SyncResult(val added: Int, val updated: Int, val removed: Int)

    /**
     * Mirror the phone calendar into tasks. [events] is the full list for the sync window.
     *  - new event          → new reminder task
     *  - renamed event      → task title updated
     *  - event gone / moved → old task removed (a moved event comes back as a new occurrence key)
     * Tasks the user or the agent created (no calendarKey) are never touched.
     */
    suspend fun syncCalendar(events: List<CalendarEvent>): SyncResult = syncLock.withLock {
        val now = Instant.now()
        // Self-heal: if a task got linked to the same event twice, keep one.
        val (keep, extra) = dao.getCalendarTasks().groupBy { it.calendarKey }.values
            .let { groups -> groups.map { it.first() } to groups.flatMap { it.drop(1) } }
        extra.forEach { dao.delete(it.id); ReminderWorker.cancel(context, it.id) }
        val existing = keep.associateBy { it.calendarKey }.toMutableMap()
        var added = 0
        var updated = 0

        for (event in events) {
            val current = existing.remove(event.key)
            when {
                current == null -> {
                    // Adopt a matching task from the old one-off import, otherwise create a new one.
                    val task = dao.findUnlinked(event.title, event.start)?.toDomain()?.copy(calendarKey = event.key)
                        ?: Task(title = event.title, dueAt = event.start, isReminder = !event.allDay, calendarKey = event.key)
                    dao.insert(task.toEntity())
                    if (task.isReminder && !task.isDone && event.start.isAfter(now)) ReminderWorker.schedule(context, task)
                    added++
                }
                current.title != event.title -> {
                    val task = current.toDomain().copy(title = event.title)
                    dao.insert(task.toEntity())
                    if (task.isReminder && !task.isDone && event.start.isAfter(now)) ReminderWorker.schedule(context, task)
                    updated++
                }
            }
        }

        // Whatever is left wasn't in the calendar any more. Only remove future, unfinished ones —
        // past events simply drop out of the window and should stay as history.
        val gone = existing.values.filter { !it.isDone && it.dueAt?.isAfter(now) == true }
        gone.forEach { dao.delete(it.id); ReminderWorker.cancel(context, it.id) }

        SyncResult(added, updated, gone.size)
    }

    /** Several triggers (app start, hourly, calendar change) can fire together — run one sync at a time. */
    private val syncLock = Mutex()

    private fun TaskEntity.toDomain() = Task(id, title, dueAt, isReminder, isDone, sourceEntryId, createdAt, calendarKey)
    private fun Task.toEntity() = TaskEntity(id, title, dueAt, isReminder, isDone, sourceEntryId, createdAt, calendarKey)
}
