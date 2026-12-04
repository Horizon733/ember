package com.example.ember.data.calendar

import android.content.Context
import android.provider.CalendarContract
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.ember.data.repository.TaskRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.time.Duration
import java.util.concurrent.TimeUnit

/**
 * Keeps Tasks in sync with the phone calendar — all the time, all on-device.
 *
 * Three triggers, all WorkManager:
 *  1. Every hour (catches anything we missed, e.g. after a reboot).
 *  2. Whenever the calendar database changes (Android notifies us via a content-URI trigger).
 *  3. On app start and when the user taps "Sync calendar".
 */
@HiltWorker
class CalendarSyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val calendar: CalendarRepository,
    private val tasks: TaskRepository
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        if (calendar.hasPermission) {
            val result = tasks.syncCalendar(calendar.upcomingEvents(days = SYNC_DAYS))
            Log.i(TAG, "Calendar synced: $result")
        }
        // A content-URI trigger fires once, so re-arm it to keep watching.
        if (TAG_WATCH in tags) watchForChanges(applicationContext)
        return Result.success()
    }

    companion object {
        private const val TAG = "CalendarSync"
        private const val TAG_WATCH = "calendar-watch"
        /** Rolling window. Not "forever": a daily repeating event would mean endless copies. */
        const val SYNC_DAYS = 30L

        /** Call once at app start: hourly sync + change watcher + one sync right now. */
        fun start(context: Context) {
            val wm = WorkManager.getInstance(context)
            wm.enqueueUniquePeriodicWork(
                "calendar-hourly", ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<CalendarSyncWorker>(1, TimeUnit.HOURS).build()
            )
            watchForChanges(context)
            syncNow(context)
        }

        fun syncNow(context: Context) {
            WorkManager.getInstance(context).enqueueUniqueWork(
                "calendar-now", ExistingWorkPolicy.REPLACE,
                OneTimeWorkRequestBuilder<CalendarSyncWorker>().build()
            )
        }

        /** Runs the sync a few seconds after any calendar change (debounced, so a burst of edits = one sync). */
        private fun watchForChanges(context: Context) {
            val constraints = Constraints.Builder()
                .addContentUriTrigger(CalendarContract.Events.CONTENT_URI, true)
                .setTriggerContentUpdateDelay(Duration.ofSeconds(5))
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                TAG_WATCH, ExistingWorkPolicy.REPLACE,
                OneTimeWorkRequestBuilder<CalendarSyncWorker>()
                    .setConstraints(constraints)
                    .addTag(TAG_WATCH)
                    .build()
            )
        }
    }
}
