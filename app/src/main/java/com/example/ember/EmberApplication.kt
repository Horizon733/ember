package com.example.ember

import android.app.Application
import com.example.ember.data.repository.JournalRepository
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class EmberApplication : Application() {
    
    @Inject
    lateinit var repository: JournalRepository

    override fun onCreate() {
        super.onCreate()
        
        // Seed database if empty on startup
        MainScope().launch {
            repository.seedIfEmpty()
        }
    }
}
