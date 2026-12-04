package com.example.ember.ui.screens.gratitude

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import com.example.ember.ui.components.rememberAudioPermissionHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ember.ui.theme.*

@Composable
fun GratitudePromptScreen(
    onStartRecording: () -> Unit,
    onTypeInstead: () -> Unit,
    onSkip: () -> Unit
) {
    val micPermissionHandler = rememberAudioPermissionHandler(
        onPermissionGranted = onStartRecording
    )

    val infiniteTransition = rememberInfiniteTransition(label = "BreatheTransition")
    val breatheScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "BreatheScale"
    )
    val breatheAlpha by infiniteTransition.animateFloat(
        initialValue = 0.8f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "BreatheAlpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Paper)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.widthIn(max = 680.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header Section
            Icon(
                imageVector = Icons.Outlined.Favorite,
                contentDescription = null,
                modifier = Modifier.size(40.dp),
                tint = Sage
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "One good thing today?",
                style = MaterialTheme.typography.headlineLarge,
                color = Clay,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Even a small one counts.",
                style = MaterialTheme.typography.labelLarge.copy(color = Taupe),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )

            Spacer(modifier = Modifier.height(64.dp))

            // Record Button Section
            Box(contentAlignment = Alignment.Center) {
                // Breathing backdrop
                Box(
                    modifier = Modifier
                        .size(128.dp)
                        .scale(breatheScale)
                        .alpha(breatheAlpha)
                        .background(Sage.copy(alpha = 0.1f), CircleShape)
                )
                // Main Button
                Button(
                    onClick = micPermissionHandler,
                    modifier = Modifier.size(112.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = Clay),
                    elevation = ButtonDefaults.buttonElevation(0.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Mic,
                        contentDescription = "Hold to answer",
                        modifier = Modifier.size(36.dp),
                        tint = Paper
                    )
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "HOLD TO ANSWER",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                    letterSpacing = 0.05.sp,
                    color = Clay
                )
            )

            Spacer(modifier = Modifier.height(64.dp))

            // Quiet Alternatives
            TextButton(onClick = onTypeInstead) {
                Text(
                    text = "I'll type it",
                    style = MaterialTheme.typography.labelLarge,
                    color = Taupe
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
            TextButton(onClick = onSkip) {
                Text(
                    text = "Skip for today",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = Taupe.copy(alpha = 0.6f)
                    )
                )
            }
        }
    }
}
