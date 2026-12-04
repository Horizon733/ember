package com.example.ember

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.ember.data.cleanup.EntryCleanupWorker
import com.example.ember.data.local.ThemeMode
import com.example.ember.security.AppLock
import com.example.ember.security.BiometricAuth
import com.example.ember.ui.MainViewModel
import com.example.ember.ui.SnackbarManager
import com.example.ember.ui.components.LockScreen
import com.example.ember.ui.components.PerfOverlay
import com.example.ember.ui.navigation.EmberNavigation
import com.example.ember.ui.theme.EmberTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

// FragmentActivity (not plain ComponentActivity) because the fingerprint/face prompt needs one.
@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    @Inject
    lateinit var snackbarManager: SnackbarManager

    @Inject
    lateinit var appLock: AppLock

    private val viewModel: MainViewModel by viewModels()

    /** A screen a notification asked us to open (e.g. the gratitude prompt). Cleared once shown. */
    private val pendingRoute = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Keep the splash up until we know which screen to show (no onboarding flash).
        splash.setKeepOnScreenCondition { viewModel.startState.value == null }

        if (savedInstanceState == null) pendingRoute.value = intent.getStringExtra(EXTRA_OPEN_ROUTE)

        // With App lock on, also hide the journal from the recent-apps preview and screenshots.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.CREATED) {
                viewModel.startState.collect { state ->
                    if (state?.appLockEnabled == true) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }
        }

        // Permanently remove entries deleted more than 30 s ago (the Undo window has passed).
        WorkManager.getInstance(this).enqueueUniqueWork(
            "entry-cleanup", ExistingWorkPolicy.KEEP,
            OneTimeWorkRequestBuilder<EntryCleanupWorker>().build()
        )

        setContent {
            val start by viewModel.startState.collectAsStateWithLifecycle()
            val state = start ?: return@setContent          // splash is still showing
            val unlocked by appLock.unlocked.collectAsStateWithLifecycle()
            val route by pendingRoute.collectAsStateWithLifecycle()
            // Decided once: finishing onboarding later must not rebuild the navigation graph.
            val startWithOnboarding = remember { !state.onboardingCompleted }

            val dark = when (state.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            EmberTheme(darkTheme = dark) {
                Box(Modifier.fillMaxSize()) {
                    EmberNavigation(
                        startWithOnboarding = startWithOnboarding,
                        onOnboardingComplete = { viewModel.completeOnboarding() },
                        snackbarManager = snackbarManager,
                        pendingRoute = route,
                        onPendingRouteOpened = { pendingRoute.value = null }
                    )
                    // Developer overlay: demo builds only.
                    if (BuildConfig.DEMO && state.showPerfOverlay) {
                        PerfOverlay(
                            Modifier
                                .align(Alignment.TopEnd)
                                .statusBarsPadding()
                                .padding(end = 12.dp, top = 4.dp)
                        )
                    }
                    if (state.appLockEnabled && !unlocked) {
                        LockScreen(onUnlock = {
                            BiometricAuth.prompt(this@MainActivity, "Unlock Ember") { appLock.markUnlocked() }
                        })
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.getStringExtra(EXTRA_OPEN_ROUTE)?.let { pendingRoute.value = it }
    }

    override fun onStart() {
        super.onStart()
        appLock.onAppForegrounded()
    }

    override fun onStop() {
        super.onStop()
        appLock.onAppBackgrounded()
    }

    companion object {
        /** Put a navigation route in this extra to open that screen, e.g. from a notification. */
        const val EXTRA_OPEN_ROUTE = "open_route"
    }
}
