package com.example.ember.audio.transcription

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.ForegroundInfo
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.ember.R
import com.example.ember.ai.EntryAgentWorker
import com.example.ember.audio.AudioCompressor
import com.example.ember.data.DataWiper
import com.example.ember.data.local.SettingsDataStore
import com.example.ember.data.model.TranscriptionStatus
import com.example.ember.data.repository.JournalRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
import java.io.File

/**
 * Pipeline step 2:  voice → **Whisper (text)** → Gemma agent (tasks & reminders).
 *
 * Writes back only the transcript and status (never a whole copy of the entry), so an entry the
 * user deleted or edited meanwhile stays deleted / edited.
 */
@HiltWorker
class TranscriptionWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val repository: JournalRepository,
    private val transcriptionService: TranscriptionService,
    private val settings: SettingsDataStore
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val entryId = inputData.getString(KEY_ENTRY_ID) ?: return Result.failure()
        val entry = repository.getEntryOnce(entryId)
        if (entry == null || entry.isDeleted) return Result.success()   // deleted meanwhile: nothing to do

        val audioFile = entry.audioPath?.let(::File)
        if (audioFile == null || !audioFile.exists()) {
            Log.e(TAG, "No audio for $entryId")
            repository.setTranscriptionStatus(entryId, TranscriptionStatus.FAILED)
            return Result.failure()
        }

        // Ask to run as a foreground job so Android doesn't stop a long transcription.
        // Android may refuse when the app is in the background — then we simply carry on.
        runCatching { setForeground(foregroundInfo()) }
            .onFailure { Log.w(TAG, "Running without a foreground notification", it) }

        return try {
            val transcript = transcriptionService.transcribe(audioFile)
            repository.saveTranscript(entryId, transcript, TranscriptionStatus.DONE)
            // Free Whisper's memory before Gemma loads — never keep two models in RAM.
            transcriptionService.release()

            tidyUpAudio(entryId, audioFile)
            EntryAgentWorker.enqueue(applicationContext, entryId)
            Result.success()
        } catch (e: Exception) {
            Log.e(TAG, "Transcription failed", e)
            repository.setTranscriptionStatus(entryId, TranscriptionStatus.FAILED)
            Result.failure(workDataOf("error" to e.message))
        }
    }

    /** "Keep original audio" off → delete it. On → shrink Ember's .wav to .m4a. */
    private suspend fun tidyUpAudio(entryId: String, audioFile: File) {
        val entry = repository.getEntryOnce(entryId)
        if (entry == null || entry.isDeleted) return

        if (!settings.keepOriginalAudio.first()) {
            repository.setAudioPath(entryId, null)
            audioFile.delete()
            return
        }
        if (audioFile.extension.equals("wav", ignoreCase = true)) {
            val m4a = AudioCompressor.wavToM4a(audioFile) ?: return
            repository.setAudioPath(entryId, m4a.absolutePath)
            audioFile.delete()
        }
    }

    private fun foregroundInfo(): ForegroundInfo {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            applicationContext.getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Transcription", NotificationManager.IMPORTANCE_LOW)
            )
        }
        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setContentTitle("Transcribing your entry")
            .setSmallIcon(R.drawable.ic_notification)
            .setOngoing(true)
            .build()
        return when {
            // Android 15+ has a type made for this: on-device audio processing.
            Build.VERSION.SDK_INT >= 35 ->
                ForegroundInfo(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROCESSING)
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q ->
                ForegroundInfo(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
            else -> ForegroundInfo(NOTIFICATION_ID, notification)
        }
    }

    companion object {
        private const val TAG = "TranscriptionWorker"
        private const val KEY_ENTRY_ID = "entryId"
        private const val NOTIFICATION_ID = 1001
        private const val CHANNEL_ID = "transcription_channel"

        /** Transcribes one entry in the background. Asking twice for the same entry runs it once. */
        fun enqueue(context: Context, entryId: String) {
            val request = OneTimeWorkRequestBuilder<TranscriptionWorker>()
                .setInputData(workDataOf(KEY_ENTRY_ID to entryId))
                .addTag(DataWiper.WORK_TAG_ENTRY)
                .build()
            WorkManager.getInstance(context)
                .enqueueUniqueWork("transcribe-$entryId", ExistingWorkPolicy.KEEP, request)
        }
    }
}
