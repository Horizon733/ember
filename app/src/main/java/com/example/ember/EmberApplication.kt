package com.example.ember

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.example.ember.ai.GemmaEngine
import com.example.ember.audio.transcription.TranscriptionService
import com.example.ember.data.calendar.CalendarSyncWorker
import com.example.ember.data.local.SettingsDataStore
import com.example.ember.data.repository.JournalRepository
import com.example.ember.demo.DemoContent
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class EmberApplication : Application(), Configuration.Provider {

    @Inject
    lateinit var repository: JournalRepository

    @Inject
    lateinit var settings: SettingsDataStore

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var gemmaEngine: GemmaEngine

    @Inject
    lateinit var transcriptionService: TranscriptionService

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** Android is short on memory → free the big models. They reload on next use. */
    @Suppress("DEPRECATION")
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= TRIM_MEMORY_BACKGROUND || level == TRIM_MEMORY_RUNNING_LOW) {
            gemmaEngine.release()
            transcriptionService.release()
        }
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()

        // Demo flavor: add sample entries on the very first launch. Production flavor: does nothing.
        appScope.launch {
            DemoContent.seedIfFirstRun(repository, settings)
        }

        // Keep Tasks mirrored with the phone calendar (does nothing until calendar access is granted).
        CalendarSyncWorker.start(this)
    }
}
