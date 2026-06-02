package com.example.ember.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.ember.data.local.converters.Converters
import com.example.ember.data.local.dao.IntentionDao
import com.example.ember.data.local.dao.JournalEntryDao
import com.example.ember.data.local.entity.IntentionEntity
import com.example.ember.data.local.entity.JournalEntryEntity

@Database(
    entities = [JournalEntryEntity::class, IntentionEntity::class],
    version = 2,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class EmberDatabase : RoomDatabase() {
    abstract fun journalEntryDao(): JournalEntryDao
    abstract fun intentionDao(): IntentionDao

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
    }
}
