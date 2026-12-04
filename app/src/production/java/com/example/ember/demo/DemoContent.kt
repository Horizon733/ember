package com.example.ember.demo

import com.example.ember.data.local.SettingsDataStore
import com.example.ember.data.repository.JournalRepository

/**
 * PRODUCTION FLAVOR: real users start with an empty journal.
 * The demo flavor's copy of this file (src/demo/…) adds sample entries instead.
 */
object DemoContent {
    @Suppress("UNUSED_PARAMETER")
    suspend fun seedIfFirstRun(repository: JournalRepository, settings: SettingsDataStore) = Unit
}
