package com.example.ember.ui.screens.you

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.ember.R
import com.example.ember.ui.theme.*

@Composable
fun YouScreen(
    onExportJournal: () -> Unit = {},
    onPrivacyPermissions: () -> Unit = {},
    onChangeTheme: () -> Unit = {},
    onHowItWorks: () -> Unit = {},
    onChangeLanguage: () -> Unit = {},
    onNavigateToGratitude: () -> Unit = {},
    onNavigateToSummary: () -> Unit = {},
    onNavigateToGoals: () -> Unit = {},
    onManageTags: () -> Unit = {},
    viewModel: YouViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Paper)
    ) {
        YouTopBar()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.CenterHorizontally)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 40.dp, bottom = 128.dp)
        ) {
            // Profile Header
            ProfileHeader(uiState.userInitial, uiState.userName)

            Spacer(modifier = Modifier.height(64.dp))

            // Settings Groups
            SettingsGroup(label = "Privacy & data") {
                SettingRow(
                    title = "On-device storage",
                    trailing = {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(SageContainer)
                                .padding(horizontal = 12.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "On",
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                                color = DarkSageText
                            )
                        }
                    }
                )
                SettingRow(
                    title = "Export my journal",
                    onClick = onExportJournal,
                    trailing = { Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = Taupe) }
                )
                SettingRow(
                    title = "Lock with Face ID",
                    trailing = {
                        Switch(
                            checked = uiState.faceIdEnabled,
                            onCheckedChange = { viewModel.toggleFaceId() },
                            colors = SwitchDefaults.colors(checkedTrackColor = Clay)
                        )
                    }
                )
                SettingRow(
                    title = "Privacy & permissions",
                    onClick = onPrivacyPermissions,
                    trailing = { Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = Taupe) }
                )
                SettingRow(
                    title = "Manage tags",
                    onClick = onManageTags,
                    trailing = { Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = Taupe) }
                )
            }

            Spacer(modifier = Modifier.height(40.dp))

            SettingsGroup(label = "Reminders") {
                SettingRow(
                    title = "Daily gratitude nudge",
                    subtitle = "Scheduled for ${uiState.gratitudeNudgeTime}",
                    onClick = onNavigateToGratitude, // For testing as requested
                    trailing = {
                        Switch(
                            checked = uiState.gratitudeNudgeEnabled,
                            onCheckedChange = { viewModel.toggleGratitudeNudge() },
                            colors = SwitchDefaults.colors(checkedTrackColor = Clay)
                        )
                    }
                )
                SettingRow(
                    title = "Weekly review",
                    onClick = onNavigateToSummary,
                    trailing = {
                        Switch(
                            checked = uiState.weeklyReviewEnabled,
                            onCheckedChange = { viewModel.toggleWeeklyReview() },
                            colors = SwitchDefaults.colors(checkedTrackColor = Clay)
                        )
                    }
                )
                SettingRow(
                    title = "Your intentions",
                    onClick = onNavigateToGoals,
                    trailing = { Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = Taupe) }
                )
            }

            Spacer(modifier = Modifier.height(40.dp))

            SettingsGroup(label = "Appearance") {
                SettingRow(
                    title = "Theme",
                    subtitle = uiState.themeName,
                    onClick = onChangeTheme,
                    trailing = { Icon(Icons.Outlined.Palette, null, tint = Taupe) }
                )
                SettingRow(
                    title = "Night mode",
                    trailing = {
                        Switch(
                            checked = uiState.nightModeEnabled,
                            onCheckedChange = { viewModel.toggleNightMode() },
                            colors = SwitchDefaults.colors(checkedTrackColor = Clay)
                        )
                    }
                )
                SettingRow(
                    title = "How it works",
                    onClick = onHowItWorks,
                    trailing = { Icon(Icons.Outlined.Info, null, tint = Taupe) }
                )
            }

            Spacer(modifier = Modifier.height(40.dp))

            SettingsGroup(label = "Voice & language") {
                SettingRow(
                    title = "Transcription language",
                    subtitle = uiState.transcriptionLanguage,
                    onClick = onChangeLanguage,
                    trailing = { Icon(Icons.Outlined.Language, null, tint = Taupe) }
                )
                SettingRow(
                    title = "Replay original audio",
                    trailing = {
                        Switch(
                            checked = uiState.replayAudioEnabled,
                            onCheckedChange = { viewModel.toggleReplayAudio() },
                            colors = SwitchDefaults.colors(checkedTrackColor = Clay)
                        )
                    }
                )
            }

            Spacer(modifier = Modifier.height(64.dp))

            // Version info
            Text(
                text = "Ember Version 1.0.0 (MVP)",
                style = MaterialTheme.typography.labelMedium.copy(
                    color = Taupe.copy(alpha = 0.7f)
                ),
                modifier = Modifier.fillMaxWidth(),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

@Composable
private fun YouTopBar() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painter = painterResource(id = R.drawable.ember_app_icon),
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = Clay
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Ember",
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontSize = 28.sp,
                    fontFamily = MaterialTheme.typography.displayLarge.fontFamily
                ),
                color = Clay
            )
        }
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(Oat),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = "Search",
                tint = DarkInkText,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun ProfileHeader(initial: String, name: String) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(Oat),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initial,
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontSize = 28.sp,
                    fontFamily = MaterialTheme.typography.displayLarge.fontFamily
                ),
                color = Clay
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = name,
            style = MaterialTheme.typography.headlineLarge.copy(fontSize = 28.sp),
            color = Ink
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Outlined.VerifiedUser,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = Taupe
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "EVERYTHING STAYS ON THIS DEVICE.",
                style = MaterialTheme.typography.labelSmall.copy(
                    letterSpacing = 0.05.sp
                ),
                color = Taupe
            )
        }
    }
}

@Composable
private fun SettingsGroup(label: String, content: @Composable ColumnScope.() -> Unit) {
    Column {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
                letterSpacing = 0.1.sp
            ),
            color = Taupe,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
        )
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(Oat)
        ) {
            content()
        }
    }
}

@Composable
private fun SettingRow(
    title: String,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit = {}
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .padding(24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                    color = Ink
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                        color = Taupe
                    )
                }
            }
            trailing()
        }
        // Divider
        Box(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .fillMaxWidth()
                .height(0.5.dp)
                .background(OutlineVariant.copy(alpha = 0.3f))
        )
    }
}
