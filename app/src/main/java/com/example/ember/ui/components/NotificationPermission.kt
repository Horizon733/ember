package com.example.ember.ui.components

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.example.ember.notifications.Notifications

/**
 * Asks for notification permission at the moment it's needed (turning on a nudge, setting a
 * reminder) instead of on first launch. Returns a function to call; [onResult] gets the answer.
 *
 *  - Android 13+, not asked yet / asked once → the system dialog.
 *  - Already refused for good, or notifications switched off → Ember's page in system Settings.
 */
@Composable
fun rememberNotificationPermission(onResult: (Boolean) -> Unit = {}): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        onResult(granted)
    }
    return {
        when {
            Notifications.canPost(context) -> onResult(true)
            Build.VERSION.SDK_INT >= 33 -> launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
            else -> {
                context.startActivity(
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                )
                onResult(false)
            }
        }
    }
}
