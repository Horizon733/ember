package com.example.ember.ui.screens.goals

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ember.data.model.Intention
import com.example.ember.data.repository.IntentionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class GoalsUiState(
    val intentions: List<Intention> = emptyList()
)

@HiltViewModel
class GoalsViewModel @Inject constructor(
    private val intentionRepository: IntentionRepository
) : ViewModel() {
    val uiState: StateFlow<GoalsUiState> = intentionRepository.getAllIntentions()
        .map { GoalsUiState(intentions = it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = GoalsUiState()
        )

    fun addIntention(title: String) {
        viewModelScope.launch {
            intentionRepository.saveIntention(Intention(title = title))
        }
    }

    fun renameIntention(id: String, newTitle: String) {
        viewModelScope.launch {
            val intention = Intention(id = id, title = newTitle)
            intentionRepository.updateIntention(intention)
        }
    }

    fun deleteIntention(id: String) {
        viewModelScope.launch {
            intentionRepository.deleteIntention(id)
        }
    }
}
