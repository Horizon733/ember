package com.example.ember.ui.screens.recording

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ember.R
import com.example.ember.ui.theme.Clay
import com.example.ember.ui.theme.Ink
import com.example.ember.ui.theme.OutlineVariant
import com.example.ember.ui.theme.Paper
import com.example.ember.ui.theme.Taupe
import java.util.Locale

@Composable
fun RecordingScreen(
    onCancel: () -> Unit,
    onStopRecording: () -> Unit,
    viewModel: RecordingViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Paper),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Brand Header
        RecordingTopHeader()

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceAround
        ) {
            // Timer Block
            TimerBlock(uiState.timerSeconds)

            // Waveform visualization
            WaveformVisualization(uiState.currentAmplitude)

            // Hint Card
            HintCard()
        }

        // Recording Controls
        RecordingControls(
            isPaused = uiState.isPaused,
            onCancel = {
                viewModel.cancelRecording()
                onCancel()
            },
            onStop = {
                viewModel.stopRecording(onStopRecording)
            },
            onPauseToggle = { viewModel.togglePause() }
        )
    }
}

@Composable
private fun RecordingTopHeader() {
    Row(
        modifier = Modifier
            .height(64.dp)
            .fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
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
            style = MaterialTheme.typography.headlineLarge.copy(fontSize = 28.sp),
            color = Clay
        )
    }
}

@Composable
private fun TimerBlock(seconds: Int) {
    val minutes = seconds / 60
    val remainingSeconds = seconds % 60
    val timerText = String.format(Locale.US, "%02d:%02d", minutes, remainingSeconds)

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = timerText,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 20.sp,
                color = Ink.copy(alpha = 0.8f)
            )
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Take your time…",
            style = MaterialTheme.typography.bodySmall.copy(
                fontStyle = FontStyle.Italic,
                color = Taupe
            )
        )
    }
}

@Composable
private fun WaveformVisualization(amplitude: Float) {
    val amplitudeHistory = remember { mutableStateListOf<Float>().apply { repeat(15) { add(0f) } } }
    
    // Add current amplitude and remove oldest
    if (amplitudeHistory.size >= 15) {
        amplitudeHistory.removeAt(0)
    }
    amplitudeHistory.add(amplitude)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(128.dp)
            .padding(horizontal = 40.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        amplitudeHistory.forEach { amp ->
            val animatedHeight by animateFloatAsState(
                targetValue = (16.dp + (48.dp * amp * 10f)).value.coerceIn(16f, 64f),
                animationSpec = tween(100),
                label = "BarHeightAnim"
            )

            Box(
                modifier = Modifier
                    .padding(horizontal = 3.dp)
                    .width(6.dp)
                    .height(animatedHeight.dp)
                    .background(
                        Clay.copy(alpha = (0.4f + amp * 5f).coerceIn(0.4f, 1f)),
                        RoundedCornerShape(3.dp)
                    )
            )
        }
    }
}

@Composable
private fun HintCard() {
    Box(
        modifier = Modifier
            .widthIn(max = 280.dp)
            .background(Color(0xFFFFF1E7), RoundedCornerShape(12.dp))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Silence is part of the story. Don't feel rushed to fill every second.",
            style = MaterialTheme.typography.labelLarge.copy(
                color = Ink.copy(alpha = 0.7f),
                lineHeight = 20.sp
            ),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

@Composable
private fun RecordingControls(
    isPaused: Boolean,
    onCancel: () -> Unit,
    onStop: () -> Unit,
    onPauseToggle: () -> Unit,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "PulseTransition")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500),
            repeatMode = RepeatMode.Reverse
        ),
        label = "PulseScale"
    )
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.2f,
        targetValue = 0.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500),
            repeatMode = RepeatMode.Reverse
        ),
        label = "PulseAlpha"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 64.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        TextButton(onClick = onCancel) {
            Text(
                text = "Cancel",
                style = MaterialTheme.typography.labelLarge,
                color = Taupe
            )
        }
        
        Spacer(modifier = Modifier.width(40.dp))

        Box(contentAlignment = Alignment.Center) {
            // Pulsing Ring
            Box(
                modifier = Modifier
                    .size(96.dp * pulseScale)
                    .background(Clay.copy(alpha = pulseAlpha), CircleShape)
            )
            // Stop Button
            Button(
                onClick = onStop,
                modifier = Modifier.size(80.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = Clay),
                elevation = ButtonDefaults.buttonElevation(0.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Stop,
                    contentDescription = "Stop",
                    tint = Paper,
                    modifier = Modifier.size(32.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(40.dp))

        OutlinedButton(
            onClick = onPauseToggle,
            modifier = Modifier.size(48.dp),
            shape = CircleShape,
            contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
            border = androidx.compose.foundation.BorderStroke(0.5.dp, OutlineVariant)
        ) {
            Icon(
                imageVector = if (isPaused) Icons.Outlined.PlayArrow else Icons.Outlined.Pause,
                contentDescription = if (isPaused) "Resume" else "Pause",
                tint = Taupe,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}
