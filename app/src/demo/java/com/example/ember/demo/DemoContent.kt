package com.example.ember.demo

import com.example.ember.data.local.SettingsDataStore
import com.example.ember.data.model.JournalEntry
import com.example.ember.data.repository.JournalRepository
import kotlinx.coroutines.flow.first
import java.time.Instant
import java.time.temporal.ChronoUnit

/**
 * DEMO FLAVOR ONLY (src/demo/…). The production flavor has an empty copy of this file
 * (src/production/…), so none of this sample data ever reaches the Play Store build.
 *
 * Adds a few sample entries the very first time the demo app starts, so the workshop
 * has something to search and ask about. Runs once — deleting them later is permanent.
 */
object DemoContent {

    suspend fun seedIfFirstRun(repository: JournalRepository, settings: SettingsDataStore) {
        if (settings.demoSeeded.first()) return
        sampleEntries().forEach { repository.saveEntry(it) }
        settings.setDemoSeeded(true)
    }

    private fun sampleEntries() = listOf(
        JournalEntry(
            createdAt = Instant.now().minus(1, ChronoUnit.DAYS),
            title = "Morning Reflection",
            transcript = "Today I woke up feeling very energized. I want to focus on my deep work sessions and really make progress on the project.",
            tags = listOf("work", "focus"),
        ),
        JournalEntry(
            createdAt = Instant.now().minus(3, ChronoUnit.DAYS),
            title = "Family Dinner",
            transcript = "Had a wonderful dinner with the family. We talked about our upcoming trip and everyone seemed so happy to be together.",
            tags = listOf("family", "calm"),
            isGratitude = true,
        ),
        JournalEntry(
            createdAt = Instant.now().minus(5, ChronoUnit.DAYS),
            title = "Work Stress",
            transcript = "Feeling a bit overwhelmed with the new deadlines. Need to remember to take breaks and breathe through the stressful moments.",
            tags = listOf("work"),
        ),
        JournalEntry(
            createdAt = Instant.now().minus(8, ChronoUnit.DAYS),
            title = "Quiet Evening",
            transcript = "The sunset today was absolutely beautiful. I spent some time reading by the window and felt a deep sense of peace.",
            tags = listOf("calm", "nature"),
        ),
        JournalEntry(
            createdAt = Instant.now().minus(12, ChronoUnit.DAYS),
            title = "Goal Setting",
            transcript = "I'm thinking about my goals for the next month. I want to prioritize my health and make sure I'm getting enough sleep.",
            tags = listOf("goals", "health"),
        ),
    )
}
