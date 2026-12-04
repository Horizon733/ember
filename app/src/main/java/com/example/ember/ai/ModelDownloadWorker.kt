package com.example.ember.ai

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.ember.R
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * Downloads the model once, in the background, with resume support.
 * Writes to a ".part" file and only renames it when complete, so a half-downloaded
 * model is never mistaken for a ready one.
 */
@HiltWorker
class ModelDownloadWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val modelManager: ModelManager
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        setForeground(foregroundInfo())
        val model = EdgeModel.valueOf(inputData.getString(KEY_MODEL) ?: return@withContext Result.failure())
        val target = modelManager.downloadTarget(model)
        val part = File(target.path + ".part").apply { parentFile?.mkdirs() }

        try {
            val connection = (URL(model.downloadUrl).openConnection() as HttpURLConnection).apply {
                if (part.exists()) setRequestProperty("Range", "bytes=${part.length()}-") // resume
                connectTimeout = 15_000
                readTimeout = 30_000
            }
            val resumed = connection.responseCode == HttpURLConnection.HTTP_PARTIAL
            val alreadyHave = if (resumed) part.length() else 0L
            val total = alreadyHave + connection.contentLengthLong

            connection.inputStream.use { input ->
                FileOutputStream(part, resumed).use { output ->
                    val buffer = ByteArray(1 shl 16)
                    var written = alreadyHave
                    var lastReported = 0f
                    while (true) {
                        ensureActive()
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        written += read
                        val progress = written.toFloat() / total
                        if (progress - lastReported >= 0.01f) {   // report every 1%
                            lastReported = progress
                            setProgress(workDataOf(KEY_PROGRESS to progress))
                        }
                    }
                }
            }
            if (!part.renameTo(target)) return@withContext Result.retry()
            Result.success()
        } catch (e: Exception) {
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }

    private fun foregroundInfo(): ForegroundInfo {
        val manager = applicationContext.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Model download", NotificationManager.IMPORTANCE_LOW)
            )
        }
        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setContentTitle("Downloading Gemma (one time)")
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setOngoing(true)
            .build()
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            ForegroundInfo(NOTIFICATION_ID, notification)
        }
    }

    companion object {
        const val KEY_PROGRESS = "progress"
        const val KEY_MODEL = "model"
        private const val CHANNEL_ID = "model_download"
        private const val NOTIFICATION_ID = 1002
    }
}
