package com.example.ember

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.ember.data.cleanup.EntryCleanupWorker
import com.example.ember.ui.MainViewModel
import com.example.ember.ui.SnackbarManager
import com.example.ember.ui.navigation.EmberNavigation
import com.example.ember.ui.theme.EmberTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var snackbarManager: SnackbarManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Schedule cleanup on app start
        WorkManager.getInstance(this).enqueue(
            OneTimeWorkRequestBuilder<EntryCleanupWorker>().build()
        )

        setContent {
            val viewModel: MainViewModel = hiltViewModel()
            val onboardingCompleted by viewModel.onboardingCompleted.collectAsState()

            EmberTheme {
                EmberNavigation(
                    startWithOnboarding = !onboardingCompleted,
                    onOnboardingComplete = { viewModel.completeOnboarding() },
                    snackbarManager = snackbarManager
                )
            }
        }
    }
}
