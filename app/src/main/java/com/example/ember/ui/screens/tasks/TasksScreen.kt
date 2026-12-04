package com.example.ember.ui.screens.tasks

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import android.widget.Toast
import com.example.ember.ui.components.rememberNotificationPermission
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ember.data.model.Task
import com.example.ember.ui.theme.*
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun TasksScreen(viewModel: TasksViewModel = hiltViewModel()) {
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    var showAddDialog by remember { mutableStateOf(false) }

    // Ask for calendar access only when the user taps "Sync calendar". Once granted, syncing is automatic.
    val calendarPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) viewModel.syncCalendar()
    }

    Box(Modifier.fillMaxSize().background(Paper)) {
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
            Spacer(Modifier.height(24.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Tasks", style = MaterialTheme.typography.headlineLarge, color = Ink)
                    Text("From your entries, calendar, or you", style = MaterialTheme.typography.labelLarge, color = Taupe)
                }
                IconButton(onClick = { calendarPermission.launch(Manifest.permission.READ_CALENDAR) }) {
                    Icon(Icons.Outlined.CalendarMonth, contentDescription = "Sync calendar", tint = Clay)
                }
            }
            message?.let {
                Text(it, style = MaterialTheme.typography.labelLarge, color = Clay, modifier = Modifier.padding(top = 8.dp))
                LaunchedEffect(it) { kotlinx.coroutines.delay(3000); viewModel.messageShown() }
            }
            Spacer(Modifier.height(16.dp))

            if (tasks.isEmpty()) {
                Text(
                    "Nothing yet. Tap + to add one, import your calendar, or say something like " +
                        "\"I need to call the dentist tomorrow at 10\" in an entry.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Taupe
                )
            }

            LazyColumn(contentPadding = PaddingValues(bottom = 88.dp)) {
                items(tasks, key = { it.id }) { task ->
                    TaskRow(task, onToggle = { viewModel.toggle(task) }, onDelete = { viewModel.delete(task) })
                    HorizontalDivider(color = Oat.copy(alpha = 0.6f))
                }
            }
        }

        FloatingActionButton(
            onClick = { showAddDialog = true },
            containerColor = Clay,
            contentColor = Paper,
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
        ) {
            Icon(Icons.Filled.Add, contentDescription = "Add task")
        }
    }

    // A reminder is a notification — make sure we're allowed to show one when it's set.
    val context = LocalContext.current
    val askNotifications = rememberNotificationPermission { granted ->
        if (!granted) Toast.makeText(context, "Reminders need notifications to be allowed", Toast.LENGTH_LONG).show()
    }

    if (showAddDialog) {
        AddTaskDialog(
            onDismiss = { showAddDialog = false },
            onAdd = { title, due ->
                viewModel.add(title, due)
                showAddDialog = false
                if (due != null) askNotifications()
            }
        )
    }
}

/** Title + optional reminder time (system date & time pickers). */
@Composable
private fun AddTaskDialog(onDismiss: () -> Unit, onAdd: (String, Instant?) -> Unit) {
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var due by remember { mutableStateOf<LocalDateTime?>(null) }

    fun pickDateTime() {
        val now = LocalDateTime.now()
        DatePickerDialog(context, { _, y, m, d ->
            TimePickerDialog(context, { _, h, min ->
                due = LocalDateTime.of(y, m + 1, d, h, min)
            }, now.hour, now.minute, true).show()
        }, now.year, now.monthValue - 1, now.dayOfMonth).show()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Paper,
        title = { Text("New task", color = Ink) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    placeholder = { Text("What needs doing?") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                TextButton(onClick = ::pickDateTime) {
                    Icon(Icons.Outlined.NotificationsNone, contentDescription = null, tint = Clay)
                    Spacer(Modifier.width(8.dp))
                    Text(due?.format(DUE_FORMAT) ?: "Remind me at… (optional)", color = Clay)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.isNotBlank(),
                onClick = { onAdd(title, due?.atZone(ZoneId.systemDefault())?.toInstant()) }
            ) { Text("Add", color = Clay) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = Taupe) } }
    )
}

@Composable
private fun TaskRow(task: Task, onToggle: () -> Unit, onDelete: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = task.isDone,
            onCheckedChange = { onToggle() },
            colors = CheckboxDefaults.colors(checkedColor = Clay, uncheckedColor = Taupe)
        )
        Column(Modifier.weight(1f)) {
            Text(
                task.title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (task.isDone) Taupe else Ink,
                textDecoration = if (task.isDone) TextDecoration.LineThrough else null
            )
            task.dueAt?.let {
                Text(DUE_FORMAT.format(it.atZone(ZoneId.systemDefault())), style = MaterialTheme.typography.labelSmall, color = Taupe)
            }
        }
        if (task.isReminder) {
            Icon(Icons.Outlined.NotificationsNone, contentDescription = "Reminder", tint = Clay, modifier = Modifier.size(18.dp))
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Outlined.Close, contentDescription = "Delete", tint = Taupe, modifier = Modifier.size(18.dp))
        }
    }
}

private val DUE_FORMAT = DateTimeFormatter.ofPattern("EEE d MMM, HH:mm")
