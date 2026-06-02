package com.example.ember.ui.screens.ask

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.ember.R
import com.example.ember.data.model.JournalEntry
import com.example.ember.ui.theme.*
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun AskScreen(
    onNavigateToEntry: (String) -> Unit,
    viewModel: AskViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Paper)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter)
        ) {
            // Top Bar
            AskTopBar()

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
            ) {
                Spacer(modifier = Modifier.height(80.dp))

                // Header
                Text(
                    text = "Ask your journal",
                    style = MaterialTheme.typography.headlineLarge,
                    color = Ink
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Everything stays on your phone",
                    style = MaterialTheme.typography.labelLarge,
                    color = Taupe
                )
                
                Spacer(modifier = Modifier.height(40.dp))

                // Conversation
                uiState.conversation.forEach { turn ->
                    QATurnSection(turn, onNavigateToEntry)
                    Spacer(modifier = Modifier.height(32.dp))
                }
                
                Spacer(modifier = Modifier.height(200.dp))
            }
        }

        // Bottom Fixed Input
        AskBottomSection(
            inputText = uiState.inputText,
            suggestedQuestions = uiState.suggestedQuestions,
            onInputChanged = { viewModel.onInputChanged(it) },
            onSend = { viewModel.onSendQuestion() }
        )
    }
}

@Composable
private fun AskTopBar() {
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
                style = MaterialTheme.typography.headlineLarge.copy(fontSize = 28.sp),
                color = Clay
            )
        }
        Row {
            IconButton(onClick = { /* Search */ }) {
                Icon(Icons.Outlined.Search, null, tint = Taupe)
            }
            IconButton(onClick = { /* More */ }) {
                Icon(Icons.Outlined.MoreVert, null, tint = Taupe)
            }
        }
    }
}

@Composable
private fun QATurnSection(turn: QATurn, onNavigateToEntry: (String) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        // User Message
        Box(
            modifier = Modifier
                .align(Alignment.End)
                .widthIn(max = 300.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(ReflectionCardBg)
                .padding(horizontal = 24.dp, vertical = 12.dp)
        ) {
            Text(
                text = turn.question,
                style = MaterialTheme.typography.labelLarge.copy(lineHeight = 21.sp),
                color = DarkInkText
            )
        }

        Spacer(modifier = Modifier.height(32.dp))

        // Ember Answer
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = null,
                tint = Clay,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "EMBER",
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.1.sp),
                color = Clay
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = turn.answer,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontStyle = FontStyle.Italic,
                lineHeight = 28.sp
            ),
            color = Ink.copy(alpha = 0.9f)
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Sources
        Text(
            text = "FROM YOUR ENTRIES",
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.05.sp),
            color = Taupe
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            turn.sources.forEach { entry ->
                SourceCard(entry, onClick = { onNavigateToEntry(entry.id) })
            }
        }
    }
}

@Composable
private fun RowScope.SourceCard(entry: JournalEntry, onClick: () -> Unit) {
    val dateText = entry.createdAt.atZone(java.time.ZoneId.systemDefault()).format(
        DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US)
    )
    Column(
        modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(12.dp))
            .background(Oat.copy(alpha = 0.5f))
            .clickable(onClick = onClick)
            .padding(24.dp)
    ) {
        Text(
            text = dateText,
            style = MaterialTheme.typography.labelMedium,
            color = Clay
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = entry.transcript,
            style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Normal),
            color = DarkInkText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun BoxScope.AskBottomSection(
    inputText: String,
    suggestedQuestions: List<String>,
    onInputChanged: (String) -> Unit,
    onSend: () -> Unit
) {
    Column(
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    0f to Color.Transparent,
                    0.2f to Paper
                )
            )
            .padding(20.dp)
    ) {
        // Suggested Questions
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(bottom = 8.dp)
        ) {
            items(suggestedQuestions) { question ->
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Oat.copy(alpha = 0.5f))
                        .clickable { onInputChanged(question) }
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = question,
                        style = MaterialTheme.typography.labelLarge,
                        color = DarkInkText
                    )
                }
            }
        }

        // Input Field
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(CircleShape)
                .background(ReflectionCardBg),
            contentAlignment = Alignment.CenterStart
        ) {
            BasicTextField(
                value = inputText,
                onValueChange = onInputChanged,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 56.dp),
                textStyle = MaterialTheme.typography.labelLarge.copy(color = Ink),
                decorationBox = { innerTextField ->
                    if (inputText.isEmpty()) {
                        Text(
                            text = "Ask anything…",
                            style = MaterialTheme.typography.labelLarge,
                            color = Taupe
                        )
                    }
                    innerTextField()
                }
            )
            
            IconButton(
                onClick = onSend,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 8.dp)
                    .size(40.dp)
                    .background(Clay, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Filled.ArrowUpward,
                    contentDescription = "Send",
                    tint = Paper,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
