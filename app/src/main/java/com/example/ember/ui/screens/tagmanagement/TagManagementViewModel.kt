package com.example.ember.ui.screens.tagmanagement

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ember.data.repository.TagRepository
import com.example.ember.data.repository.TagSummary
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TagManagementUiState(
    val tags: List<TagSummary> = emptyList(),
    val showRenameDialogFor: String? = null,
    val showDeleteDialogFor: String? = null
)

@HiltViewModel
class TagManagementViewModel @Inject constructor(
    private val tagRepository: TagRepository
) : ViewModel() {

    private val _showRenameDialogFor = MutableStateFlow<String?>(null)
    private val _showDeleteDialogFor = MutableStateFlow<String?>(null)

    val uiState: StateFlow<TagManagementUiState> = combine(
        tagRepository.getAllTags(),
        _showRenameDialogFor,
        _showDeleteDialogFor
    ) { tags, renameTag, deleteTag ->
        TagManagementUiState(
            tags = tags,
            showRenameDialogFor = renameTag,
            showDeleteDialogFor = deleteTag
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TagManagementUiState()
    )

    fun onRenameClicked(tagName: String) {
        _showRenameDialogFor.value = tagName
    }

    fun onDeleteClicked(tagName: String) {
        _showDeleteDialogFor.value = tagName
    }

    fun onDismissRenameDialog() {
        _showRenameDialogFor.value = null
    }

    fun onDismissDeleteDialog() {
        _showDeleteDialogFor.value = null
    }

    fun renameTag(oldName: String, newName: String) {
        viewModelScope.launch {
            tagRepository.renameTag(oldName, newName)
            _showRenameDialogFor.value = null
        }
    }

    fun deleteTagGlobally(tagName: String) {
        viewModelScope.launch {
            tagRepository.deleteTagGlobally(tagName)
            _showDeleteDialogFor.value = null
        }
    }
}
