package com.example.ember.ui.screens.entrydetail

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ember.audio.PlaybackState
import com.example.ember.data.model.JournalEntry
import com.example.ember.data.model.TranscriptionStatus
import com.example.ember.ui.theme.*
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EntryDetailScreen(
    entryId: String,
    onBack: () -> Unit,
    viewModel: EntryDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showMenu by remember { mutableStateOf(false) }
    var showTagEditor by remember { mutableStateOf(false) }

    LaunchedEffect(entryId) {
        viewModel.loadEntry(entryId)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back",
                            tint = Taupe
                        )
                    }
                },
                actions = {
                    if (uiState.isEditing) {
                        TextButton(onClick = { viewModel.saveEdit() }) {
                            Text("Done", color = Clay, style = MaterialTheme.typography.labelLarge)
                        }
                    } else {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(
                                imageVector = Icons.Outlined.MoreVert,
                                contentDescription = "More",
                                tint = Taupe
                            )
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false },
                            containerColor = Paper
                        ) {
                            val entry = uiState.entry
                            DropdownMenuItem(
                                text = { Text(if (entry?.isGratitude == true) "Remove gratitude tag" else "Mark as gratitude") },
                                onClick = {
                                    showMenu = false
                                    viewModel.toggleGratitude()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Edit tags") },
                                onClick = {
                                    showMenu = false
                                    viewModel.setTagEditMode(true)
                                }
                            )
                            HorizontalDivider(color = OutlineVariant.copy(alpha = 0.2f))
                            DropdownMenuItem(
                                text = { Text("Delete entry", color = Danger) },
                                onClick = {
                                    showMenu = false
                                    viewModel.deleteEntry()
                                    onBack()
                                }
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Paper.copy(alpha = 0.8f)
                )
            )
        },
        containerColor = Paper
    ) { innerPadding ->
        uiState.entry?.let { entry ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .pointerInput(Unit) {
                        detectTapGestures(onTap = { 
                            viewModel.setTagEditMode(false) 
                        })
                    },
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(top = 32.dp, bottom = 128.dp)
                ) {
                    EntryHeader(entry)
                    Spacer(modifier = Modifier.height(16.dp))
                    // Typed entries, and voice entries whose audio was not kept, have nothing to play.
                    if (entry.audioPath != null) {
                        VoiceNotePill(
                            playbackState = uiState.playbackState,
                            durationSeconds = entry.durationSeconds,
                            onClick = { viewModel.togglePlayback() }
                        )
                    }
                    Spacer(modifier = Modifier.height(40.dp))
                    
                    if (uiState.isEditing) {
                        BasicTextField(
                            value = uiState.editedText,
                            onValueChange = { viewModel.onEditedTextChanged(it) },
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = Ink, lineHeight = 28.sp),
                            modifier = Modifier.fillMaxWidth(),
                            cursorBrush = SolidColor(Clay)
                        )
                    } else {
                        when (entry.transcriptionStatus) {
                            TranscriptionStatus.PENDING -> {
                                TranscriptionPendingView()
                            }
                            TranscriptionStatus.FAILED -> {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "Transcription failed.",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = Clay
                                    )
                                    TextButton(onClick = { viewModel.retryTranscription() }) {
                                        Text("Tap to retry", color = Clay)
                                    }
                                }
                            }
                            else -> {
                                Text(
                                    text = entry.transcript.ifBlank { "No transcript yet." },
                                    style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 28.sp),
                                    color = Ink,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { viewModel.enterEditMode() }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(40.dp))
                    TagsSection(
                        entry = entry,
                        isEditMode = uiState.isTagEditMode,
                        onEnterEditMode = { viewModel.setTagEditMode(true) },
                        onRemoveTag = { viewModel.removeTag(it) },
                        onAddTagClick = { showTagEditor = true }
                    )
                    Spacer(modifier = Modifier.height(32.dp))
                    ReflectionCard()
                }

                if (showTagEditor) {
                    AddTagBottomSheet(
                        onDismiss = { showTagEditor = false },
                        onAddTag = { 
                            viewModel.addTag(it)
                            showTagEditor = false
                        },
                        suggestions = viewModel.getTopTags().collectAsState(emptyList()).value
                    )
                }
            }
        }
    }
}

@Composable
private fun EntryHeader(entry: JournalEntry) {
    val formatter = DateTimeFormatter.ofPattern("EEEE · 'MORNING'", Locale.US)
    val dateText = entry.createdAt.atZone(ZoneId.systemDefault()).format(formatter).uppercase()

    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = dateText,
            style = MaterialTheme.typography.labelSmall,
            color = Taupe
        )
        if (entry.isEdited) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "edited",
                style = MaterialTheme.typography.labelSmall.copy(fontStyle = FontStyle.Italic),
                color = Taupe
            )
        }
    }
}

@Composable
private fun VoiceNotePill(
    playbackState: PlaybackState,
    durationSeconds: Int,
    onClick: () -> Unit
) {
    val isPlaying = playbackState is PlaybackState.Playing
    val positionMs = if (playbackState is PlaybackState.Playing) playbackState.positionMs else 0
    val displayMs = if (playbackState is PlaybackState.Paused) playbackState.positionMs else positionMs
    
    val minutes = (displayMs / 1000) / 60
    val seconds = (displayMs / 1000) % 60
    val timeText = if (displayMs > 0) {
        String.format(Locale.US, "%d:%02d / %02d:%02d", minutes, seconds, durationSeconds / 60, durationSeconds % 60)
    } else {
        String.format(Locale.US, "%d:%02d voice note", durationSeconds / 60, durationSeconds % 60)
    }

    Row(
        modifier = Modifier
            .height(36.dp)
            .background(Oat, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
            contentDescription = null,
            tint = Clay,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = timeText,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
            color = DarkInkText
        )
        Spacer(modifier = Modifier.width(12.dp))
        MiniWaveform(animate = isPlaying)
    }
}

@Composable
private fun MiniWaveform(animate: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        val heights = listOf(12.dp, 20.dp, 8.dp, 16.dp, 10.dp)
        val opacities = listOf(0.4f, 0.7f, 1f, 0.6f, 0.4f)
        heights.forEachIndexed { index, height ->
            Box(
                modifier = Modifier
                    .padding(horizontal = 1.dp)
                    .width(2.dp)
                    .height(height)
                    .background(
                        Clay.copy(alpha = if (animate) (opacities[index] * 0.5f + 0.5f) else opacities[index]),
                        RoundedCornerShape(1.dp)
                    )
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TagsSection(
    entry: JournalEntry,
    isEditMode: Boolean,
    onEnterEditMode: () -> Unit,
    onRemoveTag: (String) -> Unit,
    onAddTagClick: () -> Unit
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        entry.tags.forEach { tag ->
            TagChip(
                text = tag,
                isEditMode = isEditMode,
                onLongClick = onEnterEditMode,
                onRemove = { onRemoveTag(tag) }
            )
        }
        if (entry.isGratitude) {
            TagChip(text = "Gratitude", isGratitude = true)
        }
        
        if (isEditMode) {
            Box(
                modifier = Modifier
                    .background(Clay.copy(alpha = 0.1f), CircleShape)
                    .clickable { onAddTagClick() }
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "+ Add tag",
                    style = MaterialTheme.typography.labelLarge,
                    color = Clay
                )
            }
        }
    }
}

@Composable
private fun TranscriptionPendingView() {
    val infiniteTransition = rememberInfiniteTransition(label = "transcription")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "alpha"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(24.dp),
            color = Clay,
            strokeWidth = 2.dp,
            strokeCap = StrokeCap.Round
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Transcribing your note...",
            style = MaterialTheme.typography.bodyMedium,
            color = Taupe,
            modifier = Modifier.alpha(alpha)
        )
    }
}

@Composable
private fun TagChip(
    text: String,
    isGratitude: Boolean = false,
    isEditMode: Boolean = false,
    onLongClick: () -> Unit = {},
    onRemove: () -> Unit = {}
) {
    val bgColor = if (isGratitude) SageContainer else Oat
    val textColor = if (isGratitude) DarkSageText else DarkInkText
    
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(bgColor)
            .then(
                if (!isGratitude) {
                    Modifier.pointerInput(Unit) {
                        detectTapGestures(onLongPress = { onLongClick() })
                    }
                } else Modifier
            )
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = textColor
            )
            if (isEditMode && !isGratitude) {
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Remove",
                    tint = textColor.copy(alpha = 0.6f),
                    modifier = Modifier
                        .size(14.dp)
                        .clickable { onRemove() }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddTagBottomSheet(
    onDismiss: () -> Unit,
    onAddTag: (String) -> Unit,
    suggestions: List<String>
) {
    var tagText by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.2f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.BottomCenter
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = false) {}
                .windowInsetsPadding(WindowInsets.ime),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            colors = CardDefaults.cardColors(containerColor = Paper)
        ) {
            Column(
                modifier = Modifier.padding(24.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TextField(
                        value = tagText,
                        onValueChange = { tagText = it },
                        placeholder = { Text("New tag...") },
                        modifier = Modifier.weight(1f),
                        textStyle = MaterialTheme.typography.bodyLarge,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Clay
                        ),
                        singleLine = true
                    )
                    IconButton(onClick = { if (tagText.isNotBlank()) onAddTag(tagText) }) {
                        Icon(Icons.Default.Check, contentDescription = "Add", tint = Clay)
                    }
                }
                
                if (suggestions.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "SUGGESTIONS",
                        style = MaterialTheme.typography.labelSmall,
                        color = Taupe
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        suggestions.forEach { suggestion ->
                            Box(
                                modifier = Modifier
                                    .background(Oat, CircleShape)
                                    .clickable { onAddTag(suggestion) }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = suggestion,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = DarkInkText
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReflectionCard() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(ReflectionCardBg, RoundedCornerShape(12.dp))
            .border(0.5.dp, OutlineVariant.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
            .padding(24.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = null,
                tint = Clay,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "EMBER NOTICED",
                style = MaterialTheme.typography.labelSmall,
                color = DarkInkText
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "You sounded lighter than yesterday.",
            style = MaterialTheme.typography.bodySmall,
            color = Ink
        )
    }
}
