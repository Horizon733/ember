package com.example.ember.ui.screens.you

import android.app.TimePickerDialog
import android.content.Intent
import android.net.Uri
import android.text.format.Formatter
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ember.AppInfo
import com.example.ember.BuildConfig
import com.example.ember.R
import com.example.ember.data.local.ThemeMode
import com.example.ember.security.BiometricAuth
import com.example.ember.security.findFragmentActivity
import com.example.ember.ui.components.rememberNotificationPermission
import com.example.ember.ui.theme.*
import java.time.LocalDate

@Composable
fun YouScreen(
    onPrivacyPermissions: () -> Unit = {},
    onHowItWorks: () -> Unit = {},
    onNavigateToSummary: () -> Unit = {},
    onNavigateToGoals: () -> Unit = {},
    onManageTags: () -> Unit = {},
    onLicenses: () -> Unit = {},
    viewModel: YouViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Which dialog is open (only one at a time).
    var dialog by remember { mutableStateOf<YouDialog?>(null) }

    // System file pickers for Export (save a .zip) and Import (open a .zip).
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        uri?.let(viewModel::exportTo)
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(viewModel::importFrom)
    }

    // Nudges are notifications → ask for that permission only when one is switched on.
    var pendingNudge by remember { mutableStateOf<(() -> Unit)?>(null) }
    val askNotifications = rememberNotificationPermission { granted ->
        if (granted) pendingNudge?.invoke()
        pendingNudge = null
    }
    fun withNotifications(action: () -> Unit) {
        pendingNudge = action
        askNotifications()
    }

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
            ProfileHeader(name = uiState.userName, onEditName = { dialog = YouDialog.Name })

            Spacer(modifier = Modifier.height(64.dp))

            SettingsGroup(label = "Privacy & data") {
                SettingRow(
                    title = "App lock",
                    subtitle = "Fingerprint, face or screen lock",
                    trailing = {
                        Switch(
                            checked = uiState.appLockEnabled,
                            onCheckedChange = { turnOn ->
                                val activity = context.findFragmentActivity()
                                when {
                                    !turnOn -> viewModel.setAppLock(false)
                                    activity == null || !BiometricAuth.isAvailable(context) ->
                                        Toast.makeText(context, "Set up a screen lock on your phone first.", Toast.LENGTH_LONG).show()
                                    else -> BiometricAuth.prompt(activity, "Turn on App lock") { viewModel.setAppLock(true) }
                                }
                            },
                            colors = SwitchDefaults.colors(checkedTrackColor = Clay)
                        )
                    }
                )
                SettingRow(
                    title = "Export my journal",
                    subtitle = "Entries, recordings and tasks as one .zip file",
                    onClick = { exportLauncher.launch("ember-journal-${LocalDate.now()}.zip") },
                    trailing = { ChevronIcon() }
                )
                SettingRow(
                    title = "Import a backup",
                    subtitle = "Adds entries from an Ember .zip export",
                    onClick = { importLauncher.launch(arrayOf("application/zip", "application/octet-stream")) },
                    trailing = { ChevronIcon() }
                )
                SettingRow(
                    title = "Privacy & permissions",
                    onClick = onPrivacyPermissions,
                    trailing = { ChevronIcon() }
                )
                SettingRow(
                    title = "Manage tags",
                    onClick = onManageTags,
                    trailing = { ChevronIcon() }
                )
                SettingRow(
                    title = "Privacy policy",
                    onClick = { context.openUrl(AppInfo.PRIVACY_POLICY_URL) },
                    trailing = { ChevronIcon() }
                )
                SettingRow(
                    title = "Delete all my data",
                    subtitle = "Entries, recordings, tasks and intentions",
                    titleColor = Danger,
                    onClick = { dialog = YouDialog.DeleteAll }
                )
            }

            Spacer(modifier = Modifier.height(40.dp))

            SettingsGroup(label = "Reminders") {
                SettingRow(
                    title = "Daily gratitude nudge",
                    subtitle = "At ${uiState.gratitudeNudgeTime} · tap to change",
                    onClick = {
                        val (h, m) = uiState.gratitudeNudgeTime.split(":").map { it.toIntOrNull() ?: 0 }
                        TimePickerDialog(context, { _, hour, minute ->
                            viewModel.setGratitudeNudgeTime("%02d:%02d".format(hour, minute))
                        }, h, m, true).show()
                    },
                    trailing = {
                        Switch(
                            checked = uiState.gratitudeNudgeEnabled,
                            onCheckedChange = { on ->
                                if (on) withNotifications { viewModel.setGratitudeNudge(true) }
                                else viewModel.setGratitudeNudge(false)
                            },
                            colors = SwitchDefaults.colors(checkedTrackColor = Clay)
                        )
                    }
                )
                SettingRow(
                    title = "Weekly review",
                    subtitle = "Sunday evening · tap to see this week",
                    onClick = onNavigateToSummary,
                    trailing = {
                        Switch(
                            checked = uiState.weeklyReviewEnabled,
                            onCheckedChange = { on ->
                                if (on) withNotifications { viewModel.setWeeklyReview(true) }
                                else viewModel.setWeeklyReview(false)
                            },
                            colors = SwitchDefaults.colors(checkedTrackColor = Clay)
                        )
                    }
                )
                SettingRow(
                    title = "Your intentions",
                    onClick = onNavigateToGoals,
                    trailing = { ChevronIcon() }
                )
                SettingRow(
                    title = "How it works",
                    onClick = onHowItWorks,
                    trailing = { Icon(Icons.Outlined.Info, null, tint = Taupe) }
                )
            }

            Spacer(modifier = Modifier.height(40.dp))

            SettingsGroup(label = "Appearance") {
                SettingRow(
                    title = "Theme",
                    subtitle = uiState.themeMode.label,
                    onClick = { dialog = YouDialog.Theme },
                    trailing = { Icon(Icons.Outlined.Palette, null, tint = Taupe) }
                )
            }

            Spacer(modifier = Modifier.height(40.dp))

            SettingsGroup(label = "Voice") {
                // Ember's Whisper model (base.en) only understands English, so there's nothing to choose.
                SettingRow(
                    title = "Transcription language",
                    subtitle = "English"
                )
                SettingRow(
                    title = "Keep original audio",
                    subtitle = if (uiState.keepOriginalAudio) "Recordings are kept (compressed) to replay"
                    else "Recordings are deleted after transcription",
                    trailing = {
                        Switch(
                            checked = uiState.keepOriginalAudio,
                            onCheckedChange = { viewModel.toggleKeepOriginalAudio() },
                            colors = SwitchDefaults.colors(checkedTrackColor = Clay)
                        )
                    }
                )
            }

            Spacer(modifier = Modifier.height(40.dp))

            SettingsGroup(label = "On-device AI") {
                SettingRow(
                    title = "Downloaded AI model",
                    subtitle = if (uiState.modelBytes > 0) Formatter.formatShortFileSize(context, uiState.modelBytes) + " · tap to remove"
                    else "None — download it from Ask",
                    onClick = if (uiState.modelBytes > 0) ({ dialog = YouDialog.RemoveModel }) else null
                )
                // Developer tool: only in the demo flavor.
                if (BuildConfig.DEMO) {
                    SettingRow(
                        title = "Show CPU / GPU usage",
                        subtitle = "Live overlay while the model runs",
                        trailing = {
                            Switch(
                                checked = uiState.showPerfOverlay,
                                onCheckedChange = { viewModel.togglePerfOverlay() },
                                colors = SwitchDefaults.colors(checkedTrackColor = Clay)
                            )
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(40.dp))

            SettingsGroup(label = "About") {
                SettingRow(
                    title = "Contact support",
                    subtitle = AppInfo.SUPPORT_EMAIL,
                    onClick = { context.sendEmail(subject = "Ember feedback", body = "") },
                    trailing = { Icon(Icons.Outlined.MailOutline, null, tint = Taupe) }
                )
                SettingRow(
                    title = "Open-source licenses",
                    onClick = onLicenses,
                    trailing = { ChevronIcon() }
                )
            }

            Spacer(modifier = Modifier.height(64.dp))

            Text(
                text = "Ember ${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.labelMedium.copy(
                    color = Taupe.copy(alpha = 0.7f)
                ),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
        }
    }

    when (dialog) {
        YouDialog.Name -> NameDialog(
            current = uiState.userName,
            onSave = { viewModel.setUserName(it); dialog = null },
            onDismiss = { dialog = null }
        )
        YouDialog.Theme -> ChoiceDialog(
            title = "Theme",
            options = ThemeMode.entries.associateWith { it.label },
            selected = uiState.themeMode,
            onSelect = { viewModel.setThemeMode(it); dialog = null },
            onDismiss = { dialog = null }
        )
        YouDialog.DeleteAll -> ConfirmDialog(
            title = "Delete all your data?",
            text = "Every entry, recording, task and intention on this phone will be erased. This can't be undone. Export first if you want a copy.",
            confirmLabel = "Delete everything",
            onConfirm = { viewModel.deleteAllData(); dialog = null },
            onDismiss = { dialog = null }
        )
        YouDialog.RemoveModel -> ConfirmDialog(
            title = "Remove the AI model?",
            text = "Frees ${Formatter.formatShortFileSize(context, uiState.modelBytes)}. Ask and automatic tasks stop working until you download it again.",
            confirmLabel = "Remove",
            onConfirm = { viewModel.removeModel(); dialog = null },
            onDismiss = { dialog = null }
        )
        null -> Unit
    }
}

private enum class YouDialog { Name, Theme, DeleteAll, RemoveModel }

private fun android.content.Context.openUrl(url: String) {
    runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
}

private fun android.content.Context.sendEmail(subject: String, body: String) {
    val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")).apply {
        putExtra(Intent.EXTRA_EMAIL, arrayOf(AppInfo.SUPPORT_EMAIL))
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, body)
    }
    runCatching { startActivity(intent) }
        .onFailure { Toast.makeText(this, "No email app found. Write to ${AppInfo.SUPPORT_EMAIL}", Toast.LENGTH_LONG).show() }
}

@Composable
private fun ChevronIcon() = Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = Taupe)

@Composable
private fun YouTopBar() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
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
}

@Composable
private fun ProfileHeader(name: String, onEditName: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(Oat)
                .clickable(onClickLabel = "Edit name", onClick = onEditName),
            contentAlignment = Alignment.Center
        ) {
            if (name.isNotBlank()) {
                Text(
                    text = name.first().uppercase(),
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontSize = 28.sp,
                        fontFamily = MaterialTheme.typography.displayLarge.fontFamily
                    ),
                    color = Clay
                )
            } else {
                Icon(painterResource(R.drawable.ember_app_icon), contentDescription = null, tint = Clay, modifier = Modifier.size(32.dp))
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = name.ifBlank { "Add your name" },
            style = MaterialTheme.typography.headlineLarge.copy(fontSize = 28.sp),
            color = if (name.isBlank()) Taupe else Ink,
            modifier = Modifier.clickable(onClickLabel = "Edit name", onClick = onEditName)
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
private fun NameDialog(current: String, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf(current) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Paper,
        title = { Text("Your name", color = Ink) },
        text = {
            Column {
                Text("Optional. Only used to greet you on Home.", style = MaterialTheme.typography.labelMedium, color = Taupe)
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(value = text, onValueChange = { text = it.take(40) }, singleLine = true)
            }
        },
        confirmButton = { TextButton(onClick = { onSave(text) }) { Text("Save", color = Clay) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = Taupe) } }
    )
}

@Composable
private fun <T> ChoiceDialog(
    title: String,
    options: Map<T, String>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Paper,
        title = { Text(title, color = Ink) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                options.forEach { (value, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(selected = value == selected, role = Role.RadioButton) { onSelect(value) }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = value == selected, onClick = null, colors = RadioButtonDefaults.colors(selectedColor = Clay))
                        Spacer(Modifier.width(12.dp))
                        Text(label, color = Ink, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close", color = Taupe) } }
    )
}

@Composable
private fun ConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Paper,
        title = { Text(title, color = Ink) },
        text = { Text(text, color = DarkInkText, style = MaterialTheme.typography.labelLarge) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirmLabel, color = Danger) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = Taupe) } }
    )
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
    titleColor: androidx.compose.ui.graphics.Color = Ink,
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
                    color = titleColor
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
