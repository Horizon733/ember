package com.example.ember.ui.screens.typing

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material3.*
import androidx.compose.runtime.*
import com.example.ember.ui.components.rememberAudioPermissionHandler
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ember.ui.theme.Clay
import com.example.ember.ui.theme.Ink
import com.example.ember.ui.theme.Paper
import com.example.ember.ui.theme.Taupe
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TypingEntryScreen(
    onClose: () -> Unit,
    onSaved: () -> Unit,
    onSwitchToVoice: () -> Unit,
    viewModel: TypingEntryViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val focusRequester = remember { FocusRequester() }
    // Switching to voice needs the mic; ask first instead of opening a recorder that can't record.
    val requestMic = rememberAudioPermissionHandler(onPermissionGranted = onSwitchToVoice)

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                TypingEntryEvent.Close -> onClose()
                TypingEntryEvent.Saved -> onSaved()
                TypingEntryEvent.SwitchToVoice -> requestMic()
            }
        }
    }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    if (uiState.showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.onDiscardCanceled() },
            title = { Text("Discard this entry?", style = MaterialTheme.typography.titleMedium) },
            confirmButton = {
                TextButton(onClick = { viewModel.onDiscardConfirmed() }) {
                    Text("Discard", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.onDiscardCanceled() }) {
                    Text("Cancel", color = Taupe)
                }
            },
            containerColor = Paper,
            shape = MaterialTheme.shapes.large
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(onClick = { viewModel.onCloseClicked() }) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close",
                            tint = Taupe
                        )
                    }
                },
                actions = {
                    TextButton(
                        onClick = { viewModel.onSaveClicked() },
                        enabled = uiState.canSave
                    ) {
                        Text(
                            text = "Save",
                            color = if (uiState.canSave) Clay else Taupe.copy(alpha = 0.4f),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Paper
                )
            )
        },
        containerColor = Paper,
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.ime)
                    .padding(horizontal = 24.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${uiState.wordCount} words",
                        style = MaterialTheme.typography.labelSmall,
                        color = Taupe
                    )
                    IconButton(
                        onClick = { viewModel.onSwitchToVoice() },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Mic,
                            contentDescription = "Switch to voice",
                            tint = Taupe,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .padding(horizontal = 20.dp)
                .padding(top = 24.dp, bottom = 24.dp)
        ) {
            DateEyebrow()
            Spacer(modifier = Modifier.height(16.dp))
            Box(modifier = Modifier.fillMaxSize()) {
                BasicTextField(
                    value = uiState.text,
                    onValueChange = { viewModel.onTextChanged(it) },
                    modifier = Modifier
                        .fillMaxSize()
                        .focusRequester(focusRequester),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = Ink,
                        lineHeight = 1.7.sp
                    ),
                    cursorBrush = SolidColor(Clay),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Default
                    ),
                    decorationBox = { innerTextField ->
                        if (uiState.text.isEmpty()) {
                            Text(
                                text = "What's on your mind?",
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    color = Taupe.copy(alpha = 0.6f),
                                    fontStyle = FontStyle.Italic
                                )
                            )
                        }
                        innerTextField()
                    }
                )
            }
        }
    }
}

@Composable
private fun DateEyebrow() {
    val now = LocalDateTime.now()
    val dayFormatter = DateTimeFormatter.ofPattern("EEEE", Locale.US)
    val hour = now.hour
    val timeOfDay = when {
        hour < 12 -> "MORNING"
        hour < 17 -> "AFTERNOON"
        else -> "EVENING"
    }
    val dateText = "${now.format(dayFormatter)} · $timeOfDay".uppercase()

    Text(
        text = dateText,
        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.15.sp),
        color = Taupe
    )
}
