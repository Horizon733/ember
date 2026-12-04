package com.example.ember.ai

import android.content.Context
import android.util.Log
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Content
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.Message
import com.google.ai.edge.litertlm.SamplerConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The only class that talks to LiteRT-LM.
 *
 * Memory rules (E2B holds 1-2 GB of RAM while loaded; which model is chosen by device tier — see [DeviceTier]):
 *  1. Load lazily — nothing is in memory until the first question.
 *  2. One generation at a time (Mutex) — never two copies of the KV cache.
 *  3. Unload after [IDLE_UNLOAD_MS] of inactivity.
 *  4. Unload immediately when Android says memory is low ([release], called from onTrimMemory).
 */
@Singleton
class GemmaEngine @Inject constructor(
    @ApplicationContext private val context: Context,
    private val modelManager: ModelManager
) {
    private val mutex = Mutex()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var engine: Engine? = null
    private var loadedModel: EdgeModel? = null
    private var loadedOnGpu = false
    private var idleUnloadJob: Job? = null

    val isModelAvailable: Boolean get() = modelManager.isAvailable(modelManager.selected.value)

    /**
     * Opens a fresh conversation, runs [block], then closes it.
     * A new conversation per task keeps the context (and memory) small.
     */
    suspend fun <T> withConversation(
        systemPrompt: String,
        examples: List<Pair<String, String>> = emptyList(),   // (user, model) turns shown before the real one
        block: suspend (Conversation) -> T
    ): T =
        mutex.withLock {
            idleUnloadJob?.cancel()
            try {
                // User switched model or CPU/GPU? Free the old engine before loading the new one.
                val wanted = modelManager.selected.value
                val gpu = modelManager.useGpu.value
                if (loadedModel != wanted || loadedOnGpu != gpu) unloadLocked()
                val loaded = engine ?: load(wanted, gpu).also { engine = it; loadedModel = wanted; loadedOnGpu = gpu }
                // Qwen3's built-in switch: "/no_think" skips the reasoning preamble → faster, clean JSON.
                val prompt = if (wanted.disableThinking) "$systemPrompt\n/no_think" else systemPrompt
                val config = ConversationConfig(
                    systemInstruction = Contents.of(prompt),
                    initialMessages = examples.flatMap { (user, model) -> listOf(Message.user(user), Message.model(model)) },
                    // Low temperature = consistent JSON. Small models go fully greedy (always the most
                    // likely next word) — less creativity, fewer invented details.
                    samplerConfig = if (wanted.compact) SamplerConfig(topK = 1, topP = 1.0, temperature = 0.0, seed = 0)
                    else SamplerConfig(topK = 40, topP = 0.95, temperature = 0.2, seed = 0)
                )
                loaded.createConversation(config).use { block(it) }
            } finally {
                scheduleIdleUnload()
            }
        }

    /** Free the model now (e.g. on low memory). Waits for any running generation to finish. */
    fun release() {
        scope.launch { mutex.withLock { unloadLocked() } }
    }

    private suspend fun load(model: EdgeModel, gpu: Boolean): Engine = withContext(Dispatchers.IO) {
        val file = modelManager.prepare(model)
        Log.i(TAG, "Loading ${model.label} on ${if (gpu) "GPU" else "CPU"} (${file.length() / 1_000_000} MB)…")
        val config = EngineConfig(
            modelPath = file.absolutePath,
            // CPU works everywhere. GPU is faster on many phones (toggle on the Ask screen).
            backend = if (gpu) Backend.GPU() else Backend.CPU(),
            maxNumTokens = model.maxTokens,     // caps the KV cache = caps memory
            cacheDir = context.cacheDir.path    // speeds up the 2nd+ load
        )
        Engine(config).apply { initialize() }   // takes a few seconds — always off the main thread
    }

    private fun scheduleIdleUnload() {
        idleUnloadJob = scope.launch {
            delay(IDLE_UNLOAD_MS)
            mutex.withLock { unloadLocked() }
        }
    }

    private fun unloadLocked() {
        engine?.close()
        if (engine != null) Log.i(TAG, "Model unloaded")
        engine = null
        loadedModel = null
    }

    companion object {
        private const val TAG = "GemmaEngine"
        private const val IDLE_UNLOAD_MS = 60_000L
    }
}

/** Sends one message and returns the model's full text reply. Cancelling the coroutine stops generation. */
suspend fun Conversation.ask(text: String): String = withContext(Dispatchers.IO) {
    val reply = StringBuilder()
    try {
        sendMessageAsync(text).collect { chunk ->
            chunk.contents.contents.filterIsInstance<Content.Text>().forEach { reply.append(it.text) }
        }
    } catch (e: kotlinx.coroutines.CancellationException) {
        cancelProcess()
        throw e
    }
    // Reasoning models may still emit <think>…</think> — the user only needs the answer.
    reply.toString().replace(THINK_BLOCK, "").trim()
}

private val THINK_BLOCK = Regex("(?s)<think>.*?(</think>|$)")
