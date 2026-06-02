package com.example.ember.data.cleanup

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.ember.data.repository.JournalRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class EntryCleanupWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val repository: JournalRepository
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        return try {
            repository.cleanupOldSoftDeletedEntries(thresholdSecondsAgo = 30)
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }
}
