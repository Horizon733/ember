package com.example.ember.ui.screens.ask

import androidx.lifecycle.ViewModel
import com.example.ember.data.fake.FakeJournalData
import com.example.ember.data.model.JournalEntry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class QATurn(
    val question: String,
    val answer: String,
    val sources: List<JournalEntry>
)

data class AskUiState(
    val conversation: List<QATurn> = emptyList(),
    val inputText: String = "",
    val suggestedQuestions: List<String> = emptyList()
)

class AskViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(AskUiState())
    val uiState: StateFlow<AskUiState> = _uiState.asStateFlow()

    init {
        _uiState.update {
            it.copy(
                conversation = listOf(
                    QATurn(
                        question = "What was I worried about last month?",
                        answer = "Mostly the apartment move and a deadline at work. By the end of the month you sounded more settled.",
                        sources = listOf(
                            FakeJournalData.sampleEntries[2], // Mock source
                            FakeJournalData.sampleEntries[4]  // Mock source
                        )
                    )
                ),
                suggestedQuestions = listOf(
                    "How was my week?",
                    "When did I feel happiest?",
                    "Summary of last trip"
                )
            )
        }
    }

    fun onInputChanged(text: String) {
        _uiState.update { it.copy(inputText = text) }
    }

    fun onSendQuestion() {
        if (_uiState.value.inputText.isBlank()) return
        
        // Mock sending
        val newTurn = QATurn(
            question = _uiState.value.inputText,
            answer = "I'm looking through your entries... It seems you've been focused on your health and goals recently.",
            sources = listOf(FakeJournalData.sampleEntries[0])
        )
        
        _uiState.update { 
            it.copy(
                conversation = it.conversation + newTurn,
                inputText = ""
            )
        }
    }
}
