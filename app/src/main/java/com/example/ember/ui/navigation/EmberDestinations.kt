package com.example.ember.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Home
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(val route: String) {
    object Welcome : Screen("welcome")
    object HowItWorks : Screen("how_it_works")
    object PrivacyPermissions : Screen("privacy_permissions")
    object Home : Screen("home")
    object Entries : Screen("entries")
    object Ask : Screen("ask")
    object You : Screen("you")
    object Recording : Screen("recording")
    object SavedConfirmation : Screen("saved_confirmation")
    object EntryDetail : Screen("entry_detail/{entryId}") {
        fun createRoute(entryId: String) = "entry_detail/$entryId"
    }
    object WeeklySummary : Screen("weekly_summary")
    object GratitudePrompt : Screen("gratitude_prompt")
    object Goals : Screen("goals")
    object Typing : Screen("typing")
    object TagManagement : Screen("tag_management")
}

enum class MainTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    HOME(
        route = Screen.Home.route,
        label = "Home",
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home
    ),
    ENTRIES(
        route = Screen.Entries.route,
        label = "Entries",
        selectedIcon = Icons.AutoMirrored.Filled.FormatListBulleted,
        unselectedIcon = Icons.AutoMirrored.Outlined.FormatListBulleted
    ),
    ASK(
        route = Screen.Ask.route,
        label = "Ask",
        selectedIcon = Icons.Filled.AutoAwesome,
        unselectedIcon = Icons.Outlined.AutoAwesome
    ),
    YOU(
        route = Screen.You.route,
        label = "You",
        selectedIcon = Icons.Filled.AccountCircle,
        unselectedIcon = Icons.Outlined.AccountCircle
    )
}
