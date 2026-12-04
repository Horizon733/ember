package com.example.ember.di

import android.content.Context
import com.example.ember.audio.transcription.TranscriptionService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object TranscriptionModule {

    @Provides
    @Singleton
    fun provideTranscriptionService(
        @ApplicationContext context: Context
    ): TranscriptionService {
        return TranscriptionService(context)
    }
}
