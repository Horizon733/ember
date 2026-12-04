package com.example.ember.ui.navigation

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ember.ui.SnackbarManager
import com.example.ember.ui.screens.ask.AskScreen
import com.example.ember.ui.screens.entries.EntriesScreen
import com.example.ember.ui.screens.entrydetail.EntryDetailScreen
import com.example.ember.ui.screens.goals.GoalsScreen
import com.example.ember.ui.screens.gratitude.GratitudePromptScreen
import com.example.ember.ui.screens.home.HomeScreen
import com.example.ember.ui.screens.licenses.LicensesScreen
import com.example.ember.ui.screens.onboarding.HowItWorksScreen
import com.example.ember.ui.screens.onboarding.PrivacyPermissionsScreen
import com.example.ember.ui.screens.onboarding.WelcomeScreen
import com.example.ember.ui.screens.recording.RecordingScreen
import com.example.ember.ui.screens.recording.SavedConfirmationScreen
import com.example.ember.ui.screens.summary.WeeklySummaryScreen
import com.example.ember.ui.screens.tagmanagement.TagManagementScreen
import com.example.ember.ui.screens.tasks.TasksScreen
import com.example.ember.ui.screens.typing.TypingEntryScreen
import com.example.ember.ui.screens.you.YouScreen
import com.example.ember.ui.theme.Clay
import com.example.ember.ui.theme.Paper
import com.example.ember.ui.theme.Taupe
import kotlinx.coroutines.flow.collectLatest

@Composable
fun EmberNavigation(
    startWithOnboarding: Boolean,
    onOnboardingComplete: () -> Unit,
    snackbarManager: SnackbarManager,
    pendingRoute: String? = null,
    onPendingRouteOpened: () -> Unit = {}
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarManager) {
        snackbarManager.events.collectLatest { event ->
            val result = snackbarHostState.showSnackbar(
                message = event.message,
                actionLabel = event.actionLabel,
                duration = event.duration
            )
            if (result == androidx.compose.material3.SnackbarResult.ActionPerformed) {
                event.onAction?.invoke()
            }
        }
    }

    // A notification asked for a screen (e.g. the gratitude prompt) → open it, unless still onboarding.
    LaunchedEffect(pendingRoute, currentDestination) {
        val route = pendingRoute ?: return@LaunchedEffect
        if (currentDestination == null) return@LaunchedEffect      // graph not ready yet
        val onboarding = currentDestination.route in listOf(
            Screen.Welcome.route, Screen.HowItWorks.route, Screen.PrivacyPermissions.route
        )
        if (!onboarding) navController.navigate(route) { launchSingleTop = true }
        onPendingRouteOpened()
    }

    val showBottomNav = when (currentDestination?.route) {
        Screen.Home.route, Screen.Entries.route, Screen.Tasks.route, Screen.Ask.route, Screen.You.route,
        Screen.WeeklySummary.route, Screen.Goals.route -> true
        else -> false
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = Paper,
        bottomBar = {
            if (showBottomNav) {
                NavigationBar(
                    containerColor = Paper,
                    tonalElevation = 0.dp
                ) {
                    MainTab.entries.forEach { tab ->
                        val isYouTabActive = tab == MainTab.YOU &&
                            (currentDestination?.route == Screen.WeeklySummary.route ||
                             currentDestination?.route == Screen.Goals.route)

                        val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true || isYouTabActive

                        NavigationBarItem(
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label,
                                )
                            },
                            label = {
                                Text(
                                    text = tab.label,
                                    fontSize = 12.sp
                                )
                            },
                            selected = selected,
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Clay,
                                selectedTextColor = Clay,
                                unselectedIconColor = Taupe,
                                unselectedTextColor = Taupe,
                                indicatorColor = Paper
                            ),
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = if (startWithOnboarding) Screen.Welcome.route else Screen.Home.route,
            // consumeWindowInsets: tells imePadding() the bottom bar's space is already handled,
            // so the keyboard doesn't push the chat box up by an extra bar-height gap.
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
        ) {
            // --- Onboarding (first launch only) ---
            composable(Screen.Welcome.route) {
                WelcomeScreen { navController.navigate(Screen.HowItWorks.route) }
            }
            composable(Screen.HowItWorks.route) {
                HowItWorksScreen { navController.navigate(Screen.PrivacyPermissions.route) }
            }
            composable(Screen.PrivacyPermissions.route) {
                PrivacyPermissionsScreen(onContinue = {
                    onOnboardingComplete()
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Welcome.route) { inclusive = true }
                    }
                })
            }

            // --- Main tabs ---
            composable(Screen.Home.route) {
                HomeScreen(
                    onNavigateToRecording = { navController.navigate(Screen.Recording.route) },
                    onNavigateToTyping = { navController.navigate(Screen.Typing.route) },
                    onNavigateToEntry = { entryId ->
                        navController.navigate(Screen.EntryDetail.createRoute(entryId))
                    }
                )
            }
            composable(Screen.Entries.route) {
                EntriesScreen(
                    onNavigateToEntry = { entryId ->
                        navController.navigate(Screen.EntryDetail.createRoute(entryId))
                    },
                    onNavigateToRecording = { navController.navigate(Screen.Recording.route) }
                )
            }
            composable(Screen.Tasks.route) { TasksScreen() }
            composable(Screen.Ask.route) { AskScreen() }
            composable(Screen.You.route) {
                YouScreen(
                    onPrivacyPermissions = { navController.navigate(Screen.PrivacySettings.route) },
                    onHowItWorks = { navController.navigate(Screen.HowItWorksSettings.route) },
                    onNavigateToSummary = { navController.navigate(Screen.WeeklySummary.route) },
                    onNavigateToGoals = { navController.navigate(Screen.Goals.route) },
                    onManageTags = { navController.navigate(Screen.TagManagement.route) },
                    onLicenses = { navController.navigate(Screen.Licenses.route) }
                )
            }

            // --- Opened from Settings ---
            composable(Screen.PrivacySettings.route) {
                PrivacyPermissionsScreen(onContinue = { navController.popBackStack() }, continueLabel = "Done")
            }
            composable(Screen.HowItWorksSettings.route) {
                HowItWorksScreen { navController.popBackStack() }
            }
            composable(Screen.Licenses.route) {
                LicensesScreen(onBack = { navController.popBackStack() })
            }
            composable(Screen.TagManagement.route) {
                TagManagementScreen(onBack = { navController.popBackStack() })
            }

            // --- Writing an entry ---
            composable(Screen.Recording.route) {
                RecordingScreen(
                    onCancel = { navController.popBackStack() },
                    onStopRecording = {
                        navController.navigate(Screen.SavedConfirmation.route) {
                            popUpTo(Screen.Recording.route) { inclusive = true }
                        }
                    }
                )
            }
            composable(Screen.SavedConfirmation.route) {
                SavedConfirmationScreen(onComplete = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Home.route) { inclusive = true }
                    }
                })
            }
            composable(
                route = Screen.EntryDetail.route,
                arguments = listOf(navArgument("entryId") { type = NavType.StringType })
            ) { backStackEntry ->
                val entryId = backStackEntry.arguments?.getString("entryId") ?: ""
                EntryDetailScreen(
                    entryId = entryId,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Screen.WeeklySummary.route) {
                WeeklySummaryScreen(onOpenSettings = { navController.navigate(Screen.You.route) { launchSingleTop = true } })
            }

            composable(Screen.GratitudePrompt.route) {
                GratitudePromptScreen(
                    onStartRecording = { navController.navigate(Screen.Recording.route) },
                    onTypeInstead = { navController.navigate(Screen.Typing.route) },
                    onSkip = { navController.popBackStack() }
                )
            }

            composable(Screen.Goals.route) {
                GoalsScreen(
                    onViewRelatedEntries = { /* Pre-filter logic later */ }
                )
            }

            composable(Screen.Typing.route) {
                TypingEntryScreen(
                    onClose = { navController.popBackStack() },
                    onSaved = {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Home.route) { inclusive = true }
                        }
                    },
                    onSwitchToVoice = {
                        navController.navigate(Screen.Recording.route) {
                            popUpTo(Screen.Typing.route) { inclusive = true }
                        }
                    }
                )
            }
        }
    }
}
