package com.example.ember.ui.screens.goals

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ember.R
import com.example.ember.data.model.Intention
import com.example.ember.ui.theme.*

@Composable
fun GoalsScreen(
    onViewRelatedEntries: (String) -> Unit = {},
    viewModel: GoalsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showAddDialog by remember { mutableStateOf(false) }
    var editingIntention by remember { mutableStateOf<Intention?>(null) }
    var showDeleteConfirmBy by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Paper)
    ) {
        GoalsTopBar()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.CenterHorizontally)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 40.dp, bottom = 128.dp)
        ) {
            // Header
            Text(
                text = "Your intentions",
                style = MaterialTheme.typography.displayLarge.copy(fontSize = 32.sp),
                color = Ink
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Things you're holding in mind. No scores, no pressure.",
                style = MaterialTheme.typography.labelLarge.copy(color = Taupe),
                modifier = Modifier.padding(bottom = 40.dp)
            )

            // Goals list
            uiState.intentions.forEach { intention ->
                IntentionCard(
                    intention = intention,
                    onViewEntries = onViewRelatedEntries,
                    onLongPress = { editingIntention = intention }
                )
                Spacer(modifier = Modifier.height(24.dp))
            }

            // Add button
            OutlinedButton(
                onClick = { showAddDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(12.dp),
                border = androidx.compose.foundation.BorderStroke(2.dp, Clay),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Clay)
            ) {
                Text(
                    text = "+ Add an intention",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }

    if (showAddDialog) {
        IntentionEditDialog(
            title = "What are you holding in mind?",
            initialText = "",
            onDismiss = { showAddDialog = false },
            onConfirm = { 
                viewModel.addIntention(it)
                showAddDialog = false
            }
        )
    }

    editingIntention?.let { intention ->
        IntentionEditDialog(
            title = "Edit intention",
            initialText = intention.title,
            onDismiss = { editingIntention = null },
            onConfirm = { 
                viewModel.renameIntention(intention.id, it)
                editingIntention = null
            },
            onDelete = {
                showDeleteConfirmBy = intention.id
                editingIntention = null
            }
        )
    }

    showDeleteConfirmBy?.let { id ->
        AlertDialog(
            onDismissRequest = { showDeleteConfirmBy = null },
            title = { Text("Delete this intention?", style = MaterialTheme.typography.titleMedium) },
            text = { Text("You can always add it back later.", color = Taupe) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteIntention(id)
                    showDeleteConfirmBy = null
                }) {
                    Text("Delete", color = Color(0xFFB85C5C))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmBy = null }) {
                    Text("Cancel", color = Taupe)
                }
            },
            containerColor = Paper,
            shape = MaterialTheme.shapes.large
        )
    }
}

@Composable
private fun IntentionEditDialog(
    title: String,
    initialText: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    var text by remember { mutableStateOf(initialText) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleMedium) },
        text = {
            Column {
                TextField(
                    value = text,
                    onValueChange = { text = it },
                    placeholder = { Text("e.g. Be more patient at work") },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Clay
                    )
                )
                if (onDelete != null) {
                    Spacer(modifier = Modifier.height(16.dp))
                    TextButton(
                        onClick = onDelete,
                        modifier = Modifier.align(Alignment.Start)
                    ) {
                        Text("Delete intention", color = Color(0xFFB85C5C))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { if (text.isNotBlank()) onConfirm(text) }) {
                Text(if (onDelete == null) "Add" else "Save", color = Clay)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = Taupe)
            }
        },
        containerColor = Paper,
        shape = MaterialTheme.shapes.large
    )
}

@Composable
private fun IntentionCard(
    intention: Intention,
    onViewEntries: (String) -> Unit,
    onLongPress: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Oat)
            .pointerInput(Unit) {
                detectTapGestures(onLongPress = { onLongPress() })
            }
            .padding(24.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(Sage)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = intention.title,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 20.sp),
                color = Ink
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Things you've mentioned related to this goal will appear here.",
            style = MaterialTheme.typography.bodySmall.copy(
                fontStyle = FontStyle.Italic,
                color = DarkInkText.copy(alpha = 0.8f)
            )
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.clickable { onViewEntries(intention.id) },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "View related entries",
                style = MaterialTheme.typography.labelMedium,
                color = Clay
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = Clay
            )
        }
    }
}

@Composable
private fun GoalsTopBar() {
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
        IconButton(onClick = { /* Search */ }) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = "Search",
                tint = DarkInkText,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}
