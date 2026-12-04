package com.example.ember.ai

import android.content.Context
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.ember.data.DataWiper
import com.example.ember.data.repository.JournalRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/**
 * The pipeline's last step:  voice → Whisper (text) → **Gemma agent (tasks & reminders)**.
 * Runs in the background so the user never waits on the model. It's a normal (not foreground)
 * job: if Android stops it, WorkManager simply runs it again later.
 */
@HiltWorker
class EntryAgentWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val journal: JournalRepository,
    private val agent: JournalAgent
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        if (!agent.isReady) return Result.success()            // no model yet → skip quietly
        val entryId = inputData.getString(KEY_ENTRY_ID) ?: return Result.failure()
        val entry = journal.getEntryOnce(entryId) ?: return Result.success()
        if (entry.isDeleted || entry.transcript.isBlank()) return Result.success()

        return try {
            agent.processEntry(entry).collect { event -> Log.d(TAG, event.toString()) }
            Result.success()
        } catch (e: Exception) {
            Log.e(TAG, "Agent failed for $entryId", e)
            Result.failure()
        }
    }

    companion object {
        private const val TAG = "EntryAgentWorker"
        private const val KEY_ENTRY_ID = "entryId"

        fun enqueue(context: Context, entryId: String) {
            val request = OneTimeWorkRequestBuilder<EntryAgentWorker>()
                .setInputData(workDataOf(KEY_ENTRY_ID to entryId))
                .addTag(DataWiper.WORK_TAG_ENTRY)
                .build()
            // One agent run per entry; a re-transcription replaces the pending run.
            WorkManager.getInstance(context)
                .enqueueUniqueWork("agent-$entryId", ExistingWorkPolicy.REPLACE, request)
        }
    }
}
