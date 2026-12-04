package com.example.ember.ui.screens.ask

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.platform.LocalContext
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.ember.AppInfo
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.AddComment
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ember.ai.EdgeModel
import com.example.ember.ai.ModelState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.ember.ui.theme.*

@Composable
fun AskScreen(viewModel: AskViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val model by viewModel.modelState.collectAsStateWithLifecycle()
    val selected by viewModel.selectedModel.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()

    // Keep the newest message in view.
    LaunchedEffect(state.messages.size, state.liveSteps.size) {
        val last = state.messages.size + (if (state.isThinking) 1 else 0)
        if (last > 0) listState.animateScrollToItem(last)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Paper)
            .imePadding()
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(24.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Ask your journal",
                style = MaterialTheme.typography.headlineLarge,
                color = Ink,
                modifier = Modifier.weight(1f)
            )
            if (state.messages.isNotEmpty()) {
                IconButton(onClick = viewModel::newChat) {
                    Icon(Icons.Outlined.AddComment, contentDescription = "New chat", tint = Clay)
                }
            }
        }
        ModelPicker(viewModel, selected)
        Spacer(Modifier.height(16.dp))

        if (model != ModelState.Ready) {
            ModelCard(selected, model, onDownload = viewModel::downloadModel)
        } else {
            Chat(viewModel, state, listState)
        }
    }
}

@Composable
private fun ColumnScope.Chat(
    viewModel: AskViewModel,
    state: AskUiState,
    listState: LazyListState
) {
    val context = LocalContext.current
    LazyColumn(
        state = listState,
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(vertical = 8.dp)
    ) {
        item {
            if (state.messages.isEmpty()) {
                Text(
                    "Ask about your entries, or tell me something to remember.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Taupe
                )
            }
        }
        itemsIndexed(state.messages) { index, message ->
            // The question this answer replied to, so a report has both sides.
            val question = state.messages.take(index).lastOrNull { it.fromUser }?.text.orEmpty()
            MessageBubble(message, onReport = { reportAnswer(context, question, message.text) })
        }
        if (state.isThinking) {
            item { Thinking(state.liveSteps) }
        }
    }

    if (state.messages.isEmpty()) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(viewModel.suggestions) { suggestion ->
                Text(
                    text = suggestion,
                    style = MaterialTheme.typography.labelLarge,
                    color = DarkInkText,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Oat.copy(alpha = 0.5f))
                        .clickable { viewModel.send(suggestion) }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }
        Spacer(Modifier.height(8.dp))
    }

    InputBar(
        text = state.input,
        isThinking = state.isThinking,
        onTextChange = viewModel::onInputChanged,
        onSend = { viewModel.send() },
        onStop = viewModel::stop
    )
    Spacer(Modifier.height(12.dp))
}

@Composable
private fun ModelPicker(viewModel: AskViewModel, selected: EdgeModel) {
    var open by remember { mutableStateOf(false) }
    val useGpu by viewModel.useGpu.collectAsStateWithLifecycle()
    Box {
        Text(
            text = "${selected.label} ▾ · ${if (useGpu) "GPU" else "CPU"} · offline",
            style = MaterialTheme.typography.labelLarge,
            color = Taupe,
            modifier = Modifier.clickable { open = true }
        )
        DropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = Paper) {
            Text(
                "This phone: %.1f GB RAM · GPU %s".format(viewModel.ramGb, if (viewModel.hasGpu) "yes" else "no"),
                style = MaterialTheme.typography.labelSmall,
                color = Taupe,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
            EdgeModel.entries.forEach { m ->
                val allowed = viewModel.isAllowed(m)
                DropdownMenuItem(
                    enabled = allowed,
                    text = {
                        Column {
                            Text(m.label + if (m == selected) "  ✓" else "", color = if (allowed) Ink else Taupe)
                            Text(
                                if (allowed) "${m.sizeMb} MB" else "Needs ${m.minRamGb.toInt() + 1} GB+ RAM",
                                style = MaterialTheme.typography.labelSmall,
                                color = Taupe
                            )
                        }
                    },
                    onClick = { viewModel.selectModel(m); open = false }
                )
            }
            HorizontalDivider(color = Oat)
            // CPU ⇄ GPU. Disabled when the phone has no GPU driver LiteRT-LM can use.
            DropdownMenuItem(
                enabled = viewModel.hasGpu,
                text = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Use GPU", color = Ink)
                            Text(
                                if (viewModel.hasGpu) "Faster · off = CPU" else "No GPU driver found",
                                style = MaterialTheme.typography.labelSmall,
                                color = Taupe
                            )
                        }
                        Switch(
                            checked = useGpu,
                            onCheckedChange = viewModel::setUseGpu,
                            enabled = viewModel.hasGpu,
                            colors = SwitchDefaults.colors(checkedTrackColor = Clay)
                        )
                    }
                },
                onClick = { viewModel.setUseGpu(!useGpu) }
            )
        }
    }
}

@Composable
private fun ModelCard(model: EdgeModel, state: ModelState, onDownload: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ReflectionCardBg)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(model.label, style = MaterialTheme.typography.titleMedium, color = Ink)
        when (state) {
            is ModelState.Downloading -> {
                Text("Downloading… ${(state.progress * 100).toInt()}%", color = DarkInkText)
                LinearProgressIndicator(
                    progress = { state.progress },
                    modifier = Modifier.fillMaxWidth(),
                    color = Clay,
                    trackColor = Oat
                )
            }
            else -> {
                Text(
                    if (state == ModelState.Failed) "Download failed. Check your Wi-Fi and try again."
                    else "A one-time ${model.sizeMb} MB download over Wi-Fi. After that, everything runs offline.",
                    color = DarkInkText
                )
                Button(onClick = onDownload, colors = ButtonDefaults.buttonColors(containerColor = Clay)) {
                    Text("Download model")
                }
                Text(
                    "Or: adb push ${model.fileName} /sdcard/Android/data/com.example.ember/files/",
                    style = MaterialTheme.typography.labelSmall,
                    color = Taupe
                )
            }
        }
    }
}

@Composable
private fun MessageBubble(message: ChatMessage, onReport: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (message.fromUser) Alignment.End else Alignment.Start
    ) {
        Text(
            text = message.text,
            style = MaterialTheme.typography.bodyLarge,
            color = Ink,
            modifier = Modifier
                .widthIn(max = 320.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(if (message.fromUser) ReflectionCardBg else Oat.copy(alpha = 0.35f))
                .padding(horizontal = 16.dp, vertical = 10.dp)
        )
        if (message.steps.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Steps(message.steps)
        }
        // Google Play requires a way to report AI answers that are offensive or wrong.
        if (!message.fromUser) {
            Text(
                text = "Report",
                style = MaterialTheme.typography.labelSmall,
                color = Taupe,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClickLabel = "Report this answer", onClick = onReport)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun Thinking(steps: List<String>) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = Clay)
            Spacer(Modifier.width(8.dp))
            Text("Thinking…", style = MaterialTheme.typography.labelLarge, color = Taupe)
        }
        Steps(steps)
    }
}

/** The agent's tool calls, e.g. "→ search_journal {"query":"work"}". */
@Composable
private fun Steps(steps: List<String>) {
    steps.forEach { step ->
        Text("→ $step", style = MaterialTheme.typography.labelSmall, color = Taupe, maxLines = 2)
    }
}

@Composable
private fun InputBar(
    text: String,
    isThinking: Boolean,
    onTextChange: (String) -> Unit,
    onSend: () -> Unit,
    onStop: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(ReflectionCardBg)
            .padding(start = 20.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BasicTextField(
            value = text,
            onValueChange = onTextChange,
            modifier = Modifier.weight(1f),
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = Ink),
            cursorBrush = SolidColor(Clay),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { onSend() }),
            decorationBox = { inner ->
                if (text.isEmpty()) Text("Ask anything…", color = Taupe, style = MaterialTheme.typography.bodyLarge)
                inner()
            }
        )
        IconButton(
            onClick = if (isThinking) onStop else onSend,
            modifier = Modifier
                .size(44.dp)
                .background(Clay, CircleShape)
        ) {
            Icon(
                imageVector = if (isThinking) Icons.Filled.Stop else Icons.Filled.ArrowUpward,
                contentDescription = if (isThinking) "Stop" else "Send",
                tint = Paper
            )
        }
    }
}

/**
 * Opens the user's email app with the question and answer filled in. The user sees exactly what
 * is sent and presses Send themselves — nothing leaves the phone without them.
 */
private fun reportAnswer(context: Context, question: String, answer: String) {
    val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")).apply {
        putExtra(Intent.EXTRA_EMAIL, arrayOf(AppInfo.SUPPORT_EMAIL))
        putExtra(Intent.EXTRA_SUBJECT, "Ember: reporting an AI answer")
        putExtra(
            Intent.EXTRA_TEXT,
            "What was wrong with this answer?\n\n\n---\nQuestion: $question\nAnswer: $answer\n(You can remove anything private before sending.)"
        )
    }
    runCatching { context.startActivity(intent) }
}
