package com.example.ember.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.ember.data.local.converters.Converters
import com.example.ember.data.local.dao.IntentionDao
import com.example.ember.data.local.dao.JournalEntryDao
import com.example.ember.data.local.dao.TaskDao
import com.example.ember.data.local.entity.IntentionEntity
import com.example.ember.data.local.entity.JournalEntryEntity
import com.example.ember.data.local.entity.TaskEntity

@Database(
    entities = [JournalEntryEntity::class, IntentionEntity::class, TaskEntity::class],
    version = 4,
    exportSchema = true   // writes app/schemas/<version>.json — keep them in git to test future migrations
)
@TypeConverters(Converters::class)
abstract class EmberDatabase : RoomDatabase() {
    abstract fun journalEntryDao(): JournalEntryDao
    abstract fun intentionDao(): IntentionDao
    abstract fun taskDao(): TaskDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Add columns to journal_entries
                db.execSQL("ALTER TABLE journal_entries ADD COLUMN isDeleted INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE journal_entries ADD COLUMN deletedAt INTEGER")

                // Create intentions table
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS intentions (
                        id TEXT NOT NULL PRIMARY KEY,
                        title TEXT NOT NULL,
                        createdAt INTEGER NOT NULL,
                        isArchived INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
            }
        }

        /** v3: tasks & reminders created by the on-device agent. */
        /** v4: link tasks to phone-calendar events so they can stay in sync. */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN calendarKey TEXT")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS tasks (
                        id TEXT NOT NULL PRIMARY KEY,
                        title TEXT NOT NULL,
                        dueAt INTEGER,
                        isReminder INTEGER NOT NULL,
                        isDone INTEGER NOT NULL,
                        sourceEntryId TEXT,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }
    }
}
