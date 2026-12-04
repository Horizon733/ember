package com.example.ember.ui.screens.home

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.ember.R
import com.example.ember.data.model.JournalEntry
import com.example.ember.data.model.TranscriptionStatus
import com.example.ember.ui.components.rememberAudioPermissionHandler
import com.example.ember.ui.theme.Clay
import com.example.ember.ui.theme.Ink
import com.example.ember.ui.theme.Oat
import com.example.ember.ui.theme.Paper
import com.example.ember.ui.theme.Taupe
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HomeScreen(
    onNavigateToRecording: () -> Unit,
    onNavigateToTyping: () -> Unit,
    onNavigateToEntry: (String) -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    
    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let { viewModel.onAudioFileSelected(it) } }

    val micPermissionHandler = rememberAudioPermissionHandler(
        onPermissionGranted = onNavigateToRecording
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Paper)
    ) {
        // Top Bar
        HomeTopBar()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .padding(horizontal = 24.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Hero Greeting
            HeroSection(uiState.greeting, uiState.dateLabel)

            // Central Record Button
            RecordButtonSection(onClick = micPermissionHandler)

            // Secondary Capture Chips
            CaptureChipsSection(
                onNavigateToTyping,
                onVoiceNote = {
                    audioPickerLauncher.launch(arrayOf(
                        "audio/mpeg",       // mp3
                        "audio/mp4",        // m4a (WhatsApp, iPhone)
                        "audio/x-m4a",
                        "audio/wav",
                        "audio/ogg",
                        "audio/3gpp",       // older Android
                        "audio/*"           // catch-all fallback
                    ))
                }
            )

            // Today So Far
            TodaySoFarSection(uiState.todaysEntries, onNavigateToEntry, viewModel::retryTranscription)
            
            Spacer(modifier = Modifier.height(128.dp))
        }
    }
}

@Composable
private fun HomeTopBar() {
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
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 28.sp,
                    fontFamily = MaterialTheme.typography.displayLarge.fontFamily
                ),
                color = Clay
            )
        }
        IconButton(onClick = { /* Notifications */ }) {
            Icon(
                imageVector = Icons.Outlined.Notifications,
                contentDescription = "Notifications",
                tint = Taupe,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun HeroSection(greeting: String, date: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 40.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = greeting,
            style = MaterialTheme.typography.displayLarge,
            color = Ink,
            textAlign = TextAlign.Left
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = date,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 14.sp,
                letterSpacing = 0.02.sp
            ),
            color = Taupe
        )
    }
}

@Composable
private fun RecordButtonSection(onClick: () -> Unit) {
    Column(
        modifier = Modifier.padding(vertical = 64.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.Center) {
            // Outer Ring
            Box(
                modifier = Modifier
                    .size(144.dp)
                    .background(Clay.copy(alpha = 0.1f), CircleShape)
            )
            // Button
            Button(
                onClick = onClick,
                modifier = Modifier.size(112.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = Clay),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Mic,
                    contentDescription = "Record",
                    tint = Paper,
                    modifier = Modifier.size(36.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Outlined.Mic,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = Taupe
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "Hold to talk",
                style = MaterialTheme.typography.labelLarge,
                color = Taupe
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "English only for now",
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                color = Taupe.copy(alpha = 0.7f)
            ),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun CaptureChipsSection(
    onTypeInstead: () -> Unit,
    onVoiceNote: () -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 64.dp)
    ) {
        CaptureChip(icon = Icons.Outlined.Edit, label = "Type instead", onClick = onTypeInstead)
        Spacer(modifier = Modifier.width(12.dp))
        CaptureChip(icon = Icons.Outlined.AudioFile, label = "Voice note", onClick = onVoiceNote)
    }
}

@Composable
private fun CaptureChip(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .height(40.dp)
            .clip(CircleShape)
            .background(Oat)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = Ink
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = Ink
        )
    }
}

@Composable
private fun TodaySoFarSection(
    entries: List<JournalEntry>,
    onEntryClick: (String) -> Unit,
    onRetry: (JournalEntry) -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Oat.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
            .padding(40.dp)
    ) {
        Text(
            text = "TODAY SO FAR",
            style = MaterialTheme.typography.labelSmall.copy(
                letterSpacing = 0.1.sp
            ),
            color = Taupe,
            modifier = Modifier.padding(bottom = 24.dp)
        )

        if (entries.isEmpty()) {
            Text(
                text = "Nothing yet today. What's on your mind?",
                style = MaterialTheme.typography.bodySmall.copy(
                    fontStyle = FontStyle.Italic
                ),
                color = Ink
            )
        } else {
            entries.forEachIndexed { index, entry ->
                if (index > 0) {
                    Spacer(modifier = Modifier.height(20.dp))
                    Box(modifier = Modifier.fillMaxWidth().height(0.5.dp).background(Taupe.copy(alpha = 0.2f)))
                    Spacer(modifier = Modifier.height(20.dp))
                }
                TodayEntryRow(entry, onEntryClick, onRetry)
            }
        }
    }
}

@Composable
private fun TodayEntryRow(
    entry: JournalEntry,
    onClick: (String) -> Unit,
    onRetry: (JournalEntry) -> Unit = {}
) {
    val timeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.US)
    val time = entry.createdAt.atZone(java.time.ZoneId.systemDefault()).format(timeFormatter)

    Column(modifier = Modifier
        .fillMaxWidth()
        .clickable { 
            if (entry.transcriptionStatus == TranscriptionStatus.FAILED) {
                onRetry(entry)
            } else {
                onClick(entry.id)
            }
        }) {
        Text(
            text = time,
            style = MaterialTheme.typography.labelSmall,
            color = Taupe
        )
        Spacer(modifier = Modifier.height(4.dp))
        
        when (entry.transcriptionStatus) {
            TranscriptionStatus.PENDING -> {
                Text(
                    text = "Transcribing...",
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontStyle = FontStyle.Italic,
                        fontSize = 17.sp
                    ),
                    color = Taupe,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            TranscriptionStatus.FAILED -> {
                Text(
                    text = "Transcription failed — tap to retry",
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontStyle = FontStyle.Italic,
                        fontSize = 17.sp
                    ),
                    color = Clay,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            else -> {
                Text(
                    text = entry.transcript,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontStyle = FontStyle.Italic,
                        fontSize = 17.sp
                    ),
                    color = Ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .background(Oat, CircleShape)
                .padding(horizontal = 12.dp, vertical = 2.dp)
        ) {
            Text(
                text = entry.tags.firstOrNull() ?: "Reflection",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                color = Taupe
            )
        }
    }
}
