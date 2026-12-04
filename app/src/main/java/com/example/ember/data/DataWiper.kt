package com.example.ember.data

import android.content.Context
import androidx.core.app.NotificationManagerCompat
import androidx.work.WorkManager
import com.example.ember.data.local.SettingsDataStore
import com.example.ember.data.local.dao.IntentionDao
import com.example.ember.data.local.dao.JournalEntryDao
import com.example.ember.data.local.dao.TaskDao
import com.example.ember.reminders.ReminderWorker
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * "Delete all my data": every entry, recording, task, reminder and intention, for good.
 * Settings and the downloaded AI model are kept (the model can be removed separately).
 */
@Singleton
class DataWiper @Inject constructor(
    @ApplicationContext private val context: Context,
    private val entries: JournalEntryDao,
    private val tasks: TaskDao,
    private val intentions: IntentionDao,
    private val settings: SettingsDataStore
) {
    suspend fun deleteEverything() = withContext(Dispatchers.IO) {
        // Stop anything still working on an entry, and every scheduled reminder.
        tasks.getAllOnce().forEach { ReminderWorker.cancel(context, it.id) }
        WorkManager.getInstance(context).cancelAllWorkByTag(WORK_TAG_ENTRY)
        NotificationManagerCompat.from(context).cancelAll()

        entries.deleteAll()
        tasks.deleteAll()
        intentions.deleteAll()
        settings.setTypingDraft("")

        File(context.filesDir, "recordings").deleteRecursively()
        File(context.filesDir, "imports").deleteRecursively()
    }

    companion object {
        /** Tag on transcription / agent work, so it can all be cancelled at once. */
        const val WORK_TAG_ENTRY = "entry-work"
    }
}
