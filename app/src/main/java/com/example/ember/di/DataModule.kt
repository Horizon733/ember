package com.example.ember.di

import android.content.Context
import androidx.room.Room
import com.example.ember.data.local.EmberDatabase
import com.example.ember.data.local.dao.IntentionDao
import com.example.ember.data.local.dao.JournalEntryDao
import com.example.ember.data.local.dao.TaskDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): EmberDatabase {
        return Room.databaseBuilder(
            context,
            EmberDatabase::class.java,
            "ember_database"
        )
            .addMigrations(EmberDatabase.MIGRATION_1_2, EmberDatabase.MIGRATION_2_3, EmberDatabase.MIGRATION_3_4)
            .build()
    }

    @Provides
    fun provideJournalEntryDao(database: EmberDatabase): JournalEntryDao {
        return database.journalEntryDao()
    }

    @Provides
    fun provideIntentionDao(database: EmberDatabase): IntentionDao {
        return database.intentionDao()
    }

    @Provides
    fun provideTaskDao(database: EmberDatabase): TaskDao {
        return database.taskDao()
    }
}
