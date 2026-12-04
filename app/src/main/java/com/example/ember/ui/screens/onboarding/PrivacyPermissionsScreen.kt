package com.example.ember.ui.screens.onboarding

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ember.notifications.Notifications
import com.example.ember.security.BiometricAuth
import com.example.ember.security.findFragmentActivity
import com.example.ember.ui.components.rememberAudioPermissionHandler
import com.example.ember.ui.components.rememberNotificationPermission
import com.example.ember.ui.theme.Clay
import com.example.ember.ui.theme.DarkInkText
import com.example.ember.ui.theme.DarkSageText
import com.example.ember.ui.theme.Ink
import com.example.ember.ui.theme.Oat
import com.example.ember.ui.theme.Paper
import com.example.ember.ui.theme.ReflectionCardBg
import com.example.ember.ui.theme.SageContainer
import com.example.ember.ui.theme.Taupe

@Composable
fun PrivacyPermissionsScreen(
    onContinue: () -> Unit,
    continueLabel: String = "Continue",
    viewModel: PrivacyPermissionsViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val appLockEnabled by viewModel.appLockEnabled.collectAsStateWithLifecycle()

    // Permissions can change behind our back (system Settings), so re-read them every time
    // this screen comes back to the front. Bumping `refresh` re-runs the reads below.
    var refresh by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        refresh++
        onPauseOrDispose { }
    }
    val micGranted = remember(refresh) { context.isGranted(Manifest.permission.RECORD_AUDIO) }
    val calendarGranted = remember(refresh) { context.isGranted(Manifest.permission.READ_CALENDAR) }
    val notificationsOn = remember(refresh) { Notifications.canPost(context) }

    val requestMic = rememberAudioPermissionHandler(onPermissionGranted = { refresh++ }, onPermissionDenied = { refresh++ })
    val requestNotifications = rememberNotificationPermission { refresh++ }
    val requestCalendar = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { refresh++ }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Paper)
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(64.dp))

            // Header
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .background(SageContainer, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Shield,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                    tint = DarkSageText
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "Your thoughts stay yours.",
                style = MaterialTheme.typography.headlineLarge,
                color = Ink,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Your recordings and transcripts are processed on this device. Nothing is sent to a server — the only download is the AI model itself.",
                style = MaterialTheme.typography.bodySmall.copy(
                    fontStyle = FontStyle.Normal,
                    lineHeight = 22.sp,
                    color = Ink.copy(alpha = 0.7f)
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 340.dp)
            )

            Spacer(modifier = Modifier.height(40.dp))

            // A switch that is already on can only be turned off in Android Settings
            // (apps can't revoke their own permissions), so tapping it opens that page.
            PermissionCard(
                icon = Icons.Outlined.Mic,
                title = "Microphone",
                description = "To record your voice journals.",
                checked = micGranted,
                onCheckedChange = { if (micGranted) context.openAppSettings() else requestMic() }
            )
            Spacer(modifier = Modifier.height(8.dp))
            PermissionCard(
                icon = Icons.Outlined.Lock,
                title = "App lock",
                description = "Ask for your fingerprint, face or screen lock before opening Ember.",
                checked = appLockEnabled,
                onCheckedChange = { turnOn ->
                    val activity = context.findFragmentActivity()
                    when {
                        !turnOn -> viewModel.setAppLock(false)
                        activity == null || !BiometricAuth.isAvailable(context) ->
                            Toast.makeText(context, "Set up a screen lock on your phone first.", Toast.LENGTH_LONG).show()
                        else -> BiometricAuth.prompt(activity, "Turn on App lock") { viewModel.setAppLock(true) }
                    }
                }
            )
            Spacer(modifier = Modifier.height(8.dp))
            PermissionCard(
                icon = Icons.Outlined.Notifications,
                title = "Notifications",
                description = "For reminders and your optional daily nudge.",
                checked = notificationsOn,
                onCheckedChange = { if (notificationsOn) context.openAppSettings() else requestNotifications() }
            )
            Spacer(modifier = Modifier.height(8.dp))
            PermissionCard(
                icon = Icons.Outlined.CalendarMonth,
                title = "Calendar (optional)",
                description = "Read-only: shows your meetings in Tasks and lets you ask about them.",
                checked = calendarGranted,
                onCheckedChange = {
                    if (calendarGranted) context.openAppSettings() else requestCalendar.launch(Manifest.permission.READ_CALENDAR)
                }
            )

            Spacer(modifier = Modifier.weight(1f))
            Spacer(modifier = Modifier.height(48.dp))

            // Bottom Action
            Button(
                onClick = onContinue,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Clay,
                    contentColor = Paper
                ),
                shape = RoundedCornerShape(28.dp)
            ) {
                Text(
                    text = continueLabel,
                    style = MaterialTheme.typography.labelLarge
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "You can change these anytime in settings.",
                style = MaterialTheme.typography.labelMedium.copy(
                    color = Taupe.copy(alpha = 0.7f),
                    fontSize = 12.sp
                ),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

private fun Context.isGranted(permission: String): Boolean =
    ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

private fun Context.openAppSettings() {
    startActivity(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))
    )
}

@Composable
private fun PermissionCard(
    icon: ImageVector,
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Oat, RoundedCornerShape(12.dp))
            .padding(24.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(ReflectionCardBg, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = Clay
                )
            }
            Spacer(modifier = Modifier.width(24.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 20.sp),
                    color = Ink
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.labelMedium.copy(color = DarkInkText),
                    lineHeight = 18.sp
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Paper,
                    checkedTrackColor = Clay,
                    uncheckedThumbColor = Taupe,
                    uncheckedTrackColor = Oat.copy(alpha = 0.5f)
                )
            )
        }
    }
}
