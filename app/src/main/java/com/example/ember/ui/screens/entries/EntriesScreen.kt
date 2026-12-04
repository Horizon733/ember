package com.example.ember.ui.screens.entries

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.outlined.Adjust
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.ember.R
import com.example.ember.data.model.JournalEntry
import com.example.ember.data.model.TranscriptionStatus
import com.example.ember.ui.theme.*
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EntriesScreen(
    onNavigateToEntry: (String) -> Unit,
    onNavigateToRecording: () -> Unit,
    viewModel: EntriesViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var isSearchActive by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            if (isSearchActive) {
                SearchTopBar(
                    query = uiState.searchQuery,
                    onQueryChanged = { viewModel.onSearchQueryChanged(it) },
                    onClose = {
                        isSearchActive = false
                        viewModel.onSearchQueryChanged("")
                    }
                )
            } else {
                EntriesTopBar(onOpenSearch = { isSearchActive = true })
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onNavigateToRecording,
                containerColor = Clay,
                contentColor = Paper,
                shape = CircleShape,
                modifier = Modifier.size(56.dp)
            ) {
                Icon(imageVector = Icons.Filled.Mic, contentDescription = "Record")
            }
        },
        containerColor = Paper
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Spacer(modifier = Modifier.height(16.dp))
                FilterChipsRow(
                    activeFilter = uiState.activeFilter,
                    onFilterSelected = { viewModel.setFilter(it) }
                )
            }

            if (uiState.searchQuery.isEmpty()) {
                uiState.onThisDayEntry?.let { entry ->
                    item {
                        Spacer(modifier = Modifier.height(16.dp))
                        OnThisDayCard(entry, onClick = { onNavigateToEntry(entry.id) })
                        Spacer(modifier = Modifier.height(40.dp))
                    }
                }
            }

            uiState.groupedEntries.forEach { (groupLabel, entries) ->
                item {
                    Text(
                        text = groupLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = Taupe,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp)
                    )
                }
                items(entries, key = { it.id }) { entry ->
                    SwipeableEntryCard(
                        entry = entry,
                        onClick = { onNavigateToEntry(entry.id) },
                        onDelete = { viewModel.deleteEntry(entry.id) },
                        onRetry = { viewModel.retryTranscription(it) }
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
            
            item {
                Spacer(modifier = Modifier.height(128.dp))
            }
        }
    }
}

@Composable
private fun SearchTopBar(
    query: String,
    onQueryChanged: (String) -> Unit,
    onClose: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .background(Paper)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TextField(
            value = query,
            onValueChange = onQueryChanged,
            modifier = Modifier.weight(1f),
            placeholder = { Text("Search your transcriptions...") },
            leadingIcon = { Icon(Icons.Outlined.Search, null, tint = Taupe) },
            trailingIcon = {
                IconButton(onClick = onClose) {
                    Icon(Icons.Outlined.Close, null, tint = Taupe)
                }
            },
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                cursorColor = Clay
            ),
            singleLine = true
        )
    }
}

@Composable
private fun EntriesTopBar(onOpenSearch: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .background(Paper)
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
                text = "Your entries",
                style = MaterialTheme.typography.headlineLarge.copy(fontSize = 28.sp),
                color = Clay
            )
        }
        IconButton(onClick = onOpenSearch) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = "Search",
                tint = Taupe,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun FilterChipsRow(
    activeFilter: EntryFilter,
    onFilterSelected: (EntryFilter) -> Unit
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp)
    ) {
        items(EntryFilter.entries) { filter ->
            val isActive = activeFilter == filter
            Box(
                modifier = Modifier
                    .height(40.dp)
                    .clip(CircleShape)
                    .background(if (isActive) Clay else Oat.copy(alpha = 0.5f))
                    .clickable { onFilterSelected(filter) }
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = filter.name,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isActive) Paper else Ink
                )
            }
        }
    }
}

@Composable
private fun OnThisDayCard(entry: JournalEntry, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ReflectionCardBg)
            .border(0.5.dp, Taupe.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(24.dp)
    ) {
        Text(
            text = "ON THIS DAY",
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.15.sp),
            color = Taupe
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "A year ago you wrote...",
            style = MaterialTheme.typography.titleMedium,
            color = Ink
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = entry.transcript,
            style = MaterialTheme.typography.bodySmall.copy(
                fontStyle = FontStyle.Italic,
                color = Ink.copy(alpha = 0.8f)
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableEntryCard(
    entry: JournalEntry,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    onRetry: (JournalEntry) -> Unit = {}
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = {
            if (it == SwipeToDismissBoxValue.EndToStart) {
                onDelete()
                true
            } else false
        },
        positionalThreshold = { it * 0.4f }
    )

    SwipeToDismissBox(
        state = dismissState,
        backgroundContent = {
            val color = Clay.copy(alpha = 0.6f)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(12.dp))
                    .background(color)
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = "Delete",
                    tint = Paper,
                    modifier = Modifier.size(24.dp)
                )
            }
        },
        enableDismissFromStartToEnd = false,
        content = {
            EntryTimelineCard(entry, onClick = onClick, onRetry = onRetry)
        }
    )
}

@Composable
private fun EntryTimelineCard(
    entry: JournalEntry,
    onClick: () -> Unit,
    onRetry: (JournalEntry) -> Unit = {}
) {
    val dateFormatter = DateTimeFormatter.ofPattern("EEEE, hh:mm a", Locale.US)
    val dateText = entry.createdAt.atZone(java.time.ZoneId.systemDefault()).format(dateFormatter)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(0.5.dp, Taupe.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
            .clickable {
                if (entry.transcriptionStatus == TranscriptionStatus.FAILED) {
                    onRetry(entry)
                } else {
                    onClick()
                }
            }
            .padding(24.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = dateText,
                style = MaterialTheme.typography.labelSmall,
                color = Taupe
            )
            val icon = when {
                entry.isGratitude -> Icons.Outlined.Favorite
                entry.tags.contains("goals") -> Icons.Outlined.Adjust
                else -> Icons.Outlined.Mic
            }
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = Clay
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        
        when (entry.transcriptionStatus) {
            TranscriptionStatus.PENDING -> {
                Text(
                    text = "Transcribing...",
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontStyle = FontStyle.Italic
                    ),
                    color = Taupe,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            TranscriptionStatus.FAILED -> {
                Text(
                    text = "Transcription failed — tap to retry",
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontStyle = FontStyle.Italic
                    ),
                    color = Clay,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            else -> {
                Text(
                    text = entry.transcript,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            entry.tags.take(2).forEach { tag ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (tag == "family") SageContainer else ReflectionCardBg)
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = tag.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            letterSpacing = 0.05.sp
                        ),
                        color = if (tag == "family") Ink.copy(alpha = 0.7f) else Taupe
                    )
                }
            }
        }
    }
}
