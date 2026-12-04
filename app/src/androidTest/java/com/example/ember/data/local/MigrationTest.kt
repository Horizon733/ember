package com.example.ember.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Someone who installed the very first version of Ember must keep their journal after updating.
 *
 * This builds a version-1 database by hand (plain SQL, exactly as v1 created it), then opens it
 * with today's Room + all migrations. Room checks every table against the current entities when
 * it opens, so a wrong migration makes this test fail instead of the user's app.
 */
@RunWith(AndroidJUnit4::class)
class MigrationTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val dbName = "migration-test.db"

    @Before
    @After
    fun deleteTestDatabase() {
        context.deleteDatabase(dbName)
    }

    @Test
    fun version1_migratesToLatest_andKeepsEntries() = runBlocking {
        // 1) The database as version 1 of the app left it, with one entry in it.
        SQLiteDatabase.openOrCreateDatabase(context.getDatabasePath(dbName), null).use { db ->
            db.execSQL(
                """
                CREATE TABLE journal_entries (
                    id TEXT NOT NULL PRIMARY KEY,
                    createdAt INTEGER NOT NULL,
                    title TEXT,
                    transcript TEXT NOT NULL,
                    audioPath TEXT,
                    durationSeconds INTEGER NOT NULL,
                    tags TEXT NOT NULL,
                    isGratitude INTEGER NOT NULL,
                    isEdited INTEGER NOT NULL,
                    transcriptionStatus TEXT NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                "INSERT INTO journal_entries VALUES ('e1', 1700000000000, NULL, 'Walked by the river', NULL, 42, 'Voice', 1, 0, 'DONE')"
            )
            db.version = 1
        }

        // 2) Open it the way the app does. Room runs 1→2→3→4 and validates the result.
        val room = Room.databaseBuilder(context, EmberDatabase::class.java, dbName)
            .addMigrations(EmberDatabase.MIGRATION_1_2, EmberDatabase.MIGRATION_2_3, EmberDatabase.MIGRATION_3_4)
            .build()
        try {
            // 3) The old entry is still there, and the new tables work.
            val entry = room.journalEntryDao().getEntryByIdOnce("e1")!!
            assertEquals("Walked by the river", entry.transcript)
            assertEquals(42, entry.durationSeconds)
            assertFalse(entry.isDeleted)
            assertEquals(0, room.taskDao().getAllOnce().size)
            assertEquals(0, room.intentionDao().getAllOnce().size)
        } finally {
            room.close()
        }
    }
}
