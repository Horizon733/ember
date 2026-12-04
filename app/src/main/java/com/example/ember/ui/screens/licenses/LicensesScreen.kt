package com.example.ember.ui.screens.licenses

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.ember.ui.theme.Ink
import com.example.ember.ui.theme.Paper
import com.example.ember.ui.theme.Taupe

/** What Ember is built on, and under which licence. Tapping a row opens the licence text. */
private data class License(val name: String, val license: String, val url: String)

private val LICENSES = listOf(
    License("whisper.cpp (speech-to-text engine)", "MIT", "https://github.com/ggml-org/whisper.cpp/blob/master/LICENSE"),
    License("OpenAI Whisper model weights", "MIT", "https://github.com/openai/whisper/blob/main/LICENSE"),
    License("LiteRT-LM (on-device LLM runtime)", "Apache 2.0", "https://github.com/google-ai-edge/LiteRT-LM/blob/main/LICENSE"),
    License("Gemma 4 model", "Apache 2.0", "https://ai.google.dev/gemma/terms"),
    License("Qwen3 models", "Apache 2.0", "https://huggingface.co/Qwen/Qwen3-0.6B/blob/main/LICENSE"),
    License("Android Jetpack (Compose, Room, WorkManager, DataStore, Navigation, Biometric…)", "Apache 2.0", "https://www.apache.org/licenses/LICENSE-2.0"),
    License("Dagger / Hilt", "Apache 2.0", "https://github.com/google/dagger/blob/master/LICENSE.txt"),
    License("Kotlin & kotlinx.coroutines", "Apache 2.0", "https://github.com/Kotlin/kotlinx.coroutines/blob/master/LICENSE.txt"),
    License("Inter & Source Serif 4 fonts", "SIL Open Font License 1.1", "https://openfontlicense.org"),
)

@Composable
fun LicensesScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    Column(Modifier.fillMaxSize().background(Paper)) {
        Row(Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = Taupe)
            }
            Text("Open-source licenses", style = MaterialTheme.typography.titleMedium, color = Ink)
        }
        LazyColumn(Modifier.fillMaxSize()) {
            items(LICENSES) { item ->
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clickable { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(item.url))) } }
                        .padding(horizontal = 24.dp, vertical = 16.dp)
                ) {
                    Text(item.name, style = MaterialTheme.typography.labelLarge, color = Ink)
                    Text(item.license, style = MaterialTheme.typography.labelMedium, color = Taupe)
                }
            }
        }
    }
}
