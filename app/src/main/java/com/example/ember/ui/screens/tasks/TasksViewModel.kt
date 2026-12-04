package com.example.ember.ui.screens.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ember.data.calendar.CalendarRepository
import com.example.ember.data.calendar.CalendarSyncWorker
import com.example.ember.data.model.Task
import com.example.ember.data.repository.TaskRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import javax.inject.Inject

@HiltViewModel
class TasksViewModel @Inject constructor(
    private val repository: TaskRepository,
    private val calendar: CalendarRepository
) : ViewModel() {

    /** Room emits again on every change, so the list updates live when the agent adds a task. */
    val tasks: StateFlow<List<Task>> = repository.observeTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** One-line feedback, e.g. "Imported 3 events". */
    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun toggle(task: Task) = viewModelScope.launch { repository.setDone(task, !task.isDone) }

    fun delete(task: Task) = viewModelScope.launch { repository.delete(task) }

    /** Manual add. With a time it becomes a reminder (notification at that time). */
    fun add(title: String, dueAt: Instant?) = viewModelScope.launch {
        if (title.isBlank()) return@launch
        repository.add(Task(title = title.trim(), dueAt = dueAt, isReminder = dueAt != null))
    }

    /**
     * Sync right now and show what changed. After this, [CalendarSyncWorker] keeps it in sync
     * automatically (hourly + whenever the calendar changes).
     */
    fun syncCalendar() = viewModelScope.launch {
        val r = repository.syncCalendar(calendar.upcomingEvents(days = CalendarSyncWorker.SYNC_DAYS))
        _message.value = if (r.added + r.updated + r.removed == 0) "Calendar is up to date · syncing automatically"
        else "Synced: ${r.added} added, ${r.updated} updated, ${r.removed} removed · syncing automatically"
    }

    fun messageShown() { _message.value = null }
}
