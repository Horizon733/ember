package com.example.ember.reminders

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.ember.data.model.Task
import com.example.ember.notifications.Notifications
import com.example.ember.ui.navigation.Screen
import java.time.Duration
import java.time.Instant
import java.util.concurrent.TimeUnit

/**
 * Shows a reminder notification. Scheduled with a delay through WorkManager,
 * so it survives reboots and needs no exact-alarm permission.
 */
class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val taskId = inputData.getString(KEY_TASK_ID) ?: return Result.failure()
        val title = inputData.getString(KEY_TITLE) ?: return Result.failure()
        if (!Notifications.canPost(applicationContext)) {
            Log.w("ReminderWorker", "Notifications are off — reminder not shown")
            return Result.success()
        }
        Notifications.show(
            applicationContext,
            id = taskId.hashCode(),                 // one notification per task, even if titles repeat
            channel = Notifications.CHANNEL_REMINDERS,
            title = "Reminder",
            text = title,
            openRoute = Screen.Tasks.route
        )
        return Result.success()
    }

    companion object {
        private const val KEY_TASK_ID = "taskId"
        private const val KEY_TITLE = "title"

        fun schedule(context: Context, task: Task) {
            val due = task.dueAt ?: return
            val delay = Duration.between(Instant.now(), due).toMillis().coerceAtLeast(0)
            val request = OneTimeWorkRequestBuilder<ReminderWorker>()
                .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                .setInputData(workDataOf(KEY_TASK_ID to task.id, KEY_TITLE to task.title))
                .build()
            WorkManager.getInstance(context)
                .enqueueUniqueWork("reminder-${task.id}", ExistingWorkPolicy.REPLACE, request)
        }

        fun cancel(context: Context, taskId: String) {
            WorkManager.getInstance(context).cancelUniqueWork("reminder-$taskId")
        }
    }
}
