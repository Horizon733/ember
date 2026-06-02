package com.example.ember.ui.screens.onboarding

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.ember.ui.components.rememberAudioPermissionHandler
import com.example.ember.ui.theme.Clay
import com.example.ember.ui.theme.DarkInkText
import com.example.ember.ui.theme.Ink
import com.example.ember.ui.theme.Oat
import com.example.ember.ui.theme.Paper
import com.example.ember.ui.theme.ReflectionCardBg
import com.example.ember.ui.theme.SageContainer
import com.example.ember.ui.theme.Taupe

@Composable
fun PrivacyPermissionsScreen(
    onContinue: () -> Unit,
    viewModel: PrivacyPermissionsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    
    val micPermissionHandler = rememberAudioPermissionHandler(
        onPermissionGranted = { viewModel.toggleMic() }
    )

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
                    tint = MaterialTheme.colorScheme.onSecondary // Using a derived dark sage color if possible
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
                text = "Privacy isn't a feature; it's our foundation. Your voice recordings and transcripts never leave this device. We use on-device processing to help you look back, without ever seeing your data.",
                style = MaterialTheme.typography.bodySmall.copy(
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Normal,
                    lineHeight = 22.sp,
                    color = Ink.copy(alpha = 0.7f)
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 340.dp)
            )

            Spacer(modifier = Modifier.height(40.dp))

            // Permission Cards
            PermissionCard(
                icon = Icons.Outlined.Mic,
                title = "Microphone access",
                description = "To record your voice journals.",
                checked = uiState.micGranted,
                onCheckedChange = { micPermissionHandler() }
            )
            Spacer(modifier = Modifier.height(8.dp))
            PermissionCard(
                icon = Icons.Outlined.Lock,
                title = "Face ID / Passcode",
                description = "To keep your journal private from others.",
                checked = uiState.biometricEnabled,
                onCheckedChange = { viewModel.toggleBiometric() }
            )
            Spacer(modifier = Modifier.height(8.dp))
            PermissionCard(
                icon = Icons.Outlined.Notifications,
                title = "Notifications",
                description = "For your optional daily gratitude nudge.",
                checked = uiState.notificationsGranted,
                onCheckedChange = { viewModel.toggleNotifications() }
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
                    text = "Continue",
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

@Composable
private fun PermissionCard(
    icon: ImageVector,
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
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
