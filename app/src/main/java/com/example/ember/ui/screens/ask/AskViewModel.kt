package com.example.ember.ui.screens.ask

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ember.ai.AgentEvent
import com.example.ember.ai.EdgeModel
import com.example.ember.ai.JournalAgent
import com.example.ember.ai.ModelManager
import com.example.ember.ai.ModelState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** One chat bubble. [steps] are the tools the agent used to answer — shown so you can see it "think". */
data class ChatMessage(
    val fromUser: Boolean,
    val text: String,
    val steps: List<String> = emptyList()
)

data class AskUiState(
    val messages: List<ChatMessage> = emptyList(),
    val input: String = "",
    val isThinking: Boolean = false,
    val liveSteps: List<String> = emptyList()
)

@HiltViewModel
class AskViewModel @Inject constructor(
    private val agent: JournalAgent,
    private val modelManager: ModelManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(AskUiState())
    val uiState: StateFlow<AskUiState> = _uiState.asStateFlow()

    val modelState: StateFlow<ModelState> = modelManager.state
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ModelState.Missing)

    val suggestions = listOf("How was my week?", "What's on my plate?", "Remind me to stretch at 6pm")

    private var askJob: Job? = null

    fun onInputChanged(text: String) = _uiState.update { it.copy(input = text) }

    fun downloadModel() = modelManager.startDownload()

    // --- Model picker (device tiers) ---
    val selectedModel: StateFlow<EdgeModel> = modelManager.selected
    val ramGb: Double = modelManager.ramGb
    val hasGpu: Boolean = modelManager.hasGpu
    fun isAllowed(model: EdgeModel) = modelManager.isAllowed(model)
    fun selectModel(model: EdgeModel) = modelManager.select(model)
    val useGpu: StateFlow<Boolean> = modelManager.useGpu
    fun setUseGpu(enabled: Boolean) = modelManager.setUseGpu(enabled)

    fun send(text: String = _uiState.value.input) {
        val question = text.trim()
        if (question.isEmpty() || _uiState.value.isThinking) return

        _uiState.update {
            it.copy(
                messages = it.messages + ChatMessage(fromUser = true, text = question),
                input = "",
                isThinking = true,
                liveSteps = emptyList()
            )
        }

        askJob = viewModelScope.launch {
            val steps = mutableListOf<String>()
            try {
                agent.ask(question).collect { event ->
                    when (event) {
                        is AgentEvent.UsingTool -> {
                            steps += "${event.tool} ${event.args}"
                            _uiState.update { it.copy(liveSteps = steps.toList()) }
                        }
                        is AgentEvent.ToolResult -> Unit
                        is AgentEvent.Answer -> addReply(event.text, steps)
                    }
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                addReply("Stopped.", steps)
                throw e
            } catch (e: Exception) {
                addReply("Something went wrong: ${e.message}", steps)
            } finally {
                _uiState.update { it.copy(isThinking = false, liveSteps = emptyList()) }
            }
        }
    }

    /** Stops generation mid-way (cancels the coroutine → LiteRT-LM cancelProcess()). */
    fun stop() {
        askJob?.cancel()
    }

    /** Start over: stop any answer in progress and clear the conversation. */
    fun newChat() {
        askJob?.cancel()
        _uiState.value = AskUiState()
    }

    private fun addReply(text: String, steps: List<String>) = _uiState.update {
        it.copy(messages = it.messages + ChatMessage(fromUser = false, text = text, steps = steps.toList()))
    }
}
