package com.example.ember.ai

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/** What the UI needs to know about the selected model. */
sealed interface ModelState {
    data object Missing : ModelState
    data class Downloading(val progress: Float) : ModelState
    data object Ready : ModelState
    data object Failed : ModelState
}

/**
 * Picks the model for this phone and knows where its file lives.
 *
 * A model file can come from three places (checked in this order):
 *  1. Downloaded in-app        → files/models/<file>
 *  2. Pushed with adb          → /sdcard/Android/data/com.example.ember/files/<file>
 *  3. Bundled inside the APK   → assets/models/<file>  (copied out once, LiteRT-LM needs a real file path)
 */
@Singleton
class ModelManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val prefs = context.getSharedPreferences("model", Context.MODE_PRIVATE)

    val ramGb: Double = DeviceTier.totalRamGb(context)
    val hasGpu: Boolean = DeviceTier.hasGpu()

    /** Saved choice, or the biggest model this phone's tier allows. Never above the tier. */
    private val _selected = MutableStateFlow(
        prefs.getString(KEY_SELECTED, null)
            ?.let { name -> EdgeModel.entries.firstOrNull { it.name == name } }
            ?.takeIf { isAllowed(it) }
            ?: DeviceTier.recommended(context)
    )
    val selected: StateFlow<EdgeModel> = _selected.asStateFlow()

    fun isAllowed(model: EdgeModel): Boolean = ramGb >= model.minRamGb

    /** CPU (default, works everywhere) or GPU (faster on many phones). Only possible if a GPU driver exists. */
    private val _useGpu = MutableStateFlow(hasGpu && prefs.getBoolean(KEY_GPU, false))
    val useGpu: StateFlow<Boolean> = _useGpu.asStateFlow()

    fun setUseGpu(enabled: Boolean) {
        val value = enabled && hasGpu
        prefs.edit().putBoolean(KEY_GPU, value).apply()
        _useGpu.value = value
    }

    /** Switches model. Refuses models above this phone's tier. */
    fun select(model: EdgeModel) {
        if (!isAllowed(model)) return
        prefs.edit().putString(KEY_SELECTED, model.name).apply()
        _selected.value = model
    }

    fun downloadTarget(model: EdgeModel): File = File(context.filesDir, "models/${model.fileName}")

    /** An existing file on disk (downloaded or adb-pushed), or null. */
    fun fileFor(model: EdgeModel): File? =
        listOfNotNull(downloadTarget(model), context.getExternalFilesDir(null)?.resolve(model.fileName))
            .firstOrNull { it.exists() && it.length() > 0 }

    fun isBundled(model: EdgeModel): Boolean =
        context.assets.list("models")?.contains(model.fileName) == true

    fun isAvailable(model: EdgeModel): Boolean = fileFor(model) != null || isBundled(model)

    /** Returns a file path the engine can load, copying the APK-bundled model out on first use. */
    suspend fun prepare(model: EdgeModel): File = withContext(Dispatchers.IO) {
        fileFor(model)?.let { return@withContext it }
        check(isBundled(model)) { "${model.label} is not on this phone yet" }
        val target = downloadTarget(model).apply { parentFile?.mkdirs() }
        val part = File(target.path + ".part")
        context.assets.open(model.assetPath).use { input -> part.outputStream().use { input.copyTo(it) } }
        part.renameTo(target)
        target
    }

    /** Bumped when model files are deleted, so [state] re-checks what is on disk. */
    private val filesChanged = MutableStateFlow(0)

    val state: Flow<ModelState> = combine(
        _selected,
        WorkManager.getInstance(context).getWorkInfosForUniqueWorkFlow(DOWNLOAD_WORK),
        filesChanged
    ) { model, infos, _ ->
        val work = infos.firstOrNull()
        val progress = work?.progress?.getFloat(ModelDownloadWorker.KEY_PROGRESS, 0f) ?: 0f
        when {
            isAvailable(model) -> ModelState.Ready
            work?.state == WorkInfo.State.RUNNING || work?.state == WorkInfo.State.ENQUEUED ->
                ModelState.Downloading(progress)
            work?.state == WorkInfo.State.FAILED -> ModelState.Failed
            else -> ModelState.Missing
        }
    }

    fun startDownload() {
        val model = _selected.value
        val request = OneTimeWorkRequestBuilder<ModelDownloadWorker>()
            .setInputData(workDataOf(ModelDownloadWorker.KEY_MODEL to model.name))
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.UNMETERED).build())
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(DOWNLOAD_WORK, ExistingWorkPolicy.KEEP, request)
    }

    /** Bytes used by models this app downloaded (or copied out of the APK). */
    fun downloadedBytes(): Long =
        File(context.filesDir, "models").listFiles { f -> f.name.endsWith(".litertlm") || f.name.endsWith(".part") }
            ?.sumOf { it.length() } ?: 0L

    /**
     * Frees the storage: cancels a running download and deletes every downloaded LLM file.
     * (Whisper's speech model lives in the same folder but is kept — voice entries need it.)
     * Release [GemmaEngine] first so the model isn't in use.
     */
    fun deleteDownloaded() {
        WorkManager.getInstance(context).cancelUniqueWork(DOWNLOAD_WORK)
        File(context.filesDir, "models").listFiles { f -> f.name.endsWith(".litertlm") || f.name.endsWith(".part") }
            ?.forEach { it.delete() }
        filesChanged.value++
    }

    companion object {
        private const val KEY_SELECTED = "selected"
        private const val KEY_GPU = "use_gpu"
        private const val DOWNLOAD_WORK = "gemma-download"
    }
}
