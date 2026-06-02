package com.example.ember.ui.screens.tagmanagement

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ember.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TagManagementScreen(
    onBack: () -> Unit,
    viewModel: TagManagementViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Manage tags",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontSize = 28.sp,
                            color = Clay
                        )
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = Taupe)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Paper)
            )
        },
        containerColor = Paper
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 24.dp)
        ) {
            items(uiState.tags) { tag ->
                TagRow(
                    tag = tag.name,
                    usageCount = tag.count,
                    onRename = { viewModel.onRenameClicked(tag.name) },
                    onDelete = { viewModel.onDeleteClicked(tag.name) }
                )
            }
        }
    }

    // Dialogs
    uiState.showRenameDialogFor?.let { oldName ->
        RenameTagDialog(
            oldName = oldName,
            onDismiss = { viewModel.onDismissRenameDialog() },
            onRename = { newName -> viewModel.renameTag(oldName, newName) }
        )
    }

    uiState.showDeleteDialogFor?.let { tagName ->
        DeleteTagDialog(
            tagName = tagName,
            onDismiss = { viewModel.onDismissDeleteDialog() },
            onConfirm = { viewModel.deleteTagGlobally(tagName) }
        )
    }
}

@Composable
fun TagRow(
    tag: String,
    usageCount: Int,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tag,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 17.sp,
                        color = Ink
                    )
                )
                Text(
                    text = "Used in $usageCount entries",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 12.sp,
                        color = Taupe
                    )
                )
            }
            Box {
                IconButton(onClick = { showMenu = true }) {
                    Icon(Icons.Outlined.MoreVert, contentDescription = "Options", tint = Taupe)
                }
                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false },
                    containerColor = Paper
                ) {
                    DropdownMenuItem(
                        text = { Text("Rename") },
                        onClick = {
                            showMenu = false
                            onRename()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Delete from all entries", color = Color(0xFFB85C5C)) },
                        onClick = {
                            showMenu = false
                            onDelete()
                        }
                    )
                }
            }
        }
        Divider(color = OutlineVariant.copy(alpha = 0.3f), thickness = 0.5.dp)
    }
}

@Composable
fun RenameTagDialog(
    oldName: String,
    onDismiss: () -> Unit,
    onRename: (String) -> Unit
) {
    var newName by remember { mutableStateOf(oldName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rename tag", style = MaterialTheme.typography.titleMedium) },
        text = {
            TextField(
                value = newName,
                onValueChange = { newName = it },
                textStyle = MaterialTheme.typography.bodyLarge,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Clay
                )
            )
        },
        confirmButton = {
            TextButton(onClick = { onRename(newName) }) {
                Text("Rename", color = Clay)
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
fun DeleteTagDialog(
    tagName: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Remove tag?", style = MaterialTheme.typography.titleMedium) },
        text = {
            Text(
                "Remove '$tagName' from all entries? This won't delete the entries themselves.",
                style = MaterialTheme.typography.bodyMedium,
                color = Taupe
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Remove", color = Color(0xFFB85C5C))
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
