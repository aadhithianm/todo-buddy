package io.github.aadhithianm.taskbuddy.feature.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.github.aadhithianm.taskbuddy.AppContainer
import io.github.aadhithianm.taskbuddy.data.local.entity.Category
import io.github.aadhithianm.taskbuddy.data.repository.CategoryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CategoriesUiState(
    val activeCategories: List<Category> = emptyList(),
    val archivedCategories: List<Category> = emptyList(),
    val isEditorOpen: Boolean = false,
    val editingCategory: Category? = null,
)

private data class CategoriesEditorState(
    val isEditorOpen: Boolean = false,
    val editingCategory: Category? = null,
)

class CategoriesViewModel(
    private val categoryRepository: CategoryRepository,
) : ViewModel() {

    private val editorState = MutableStateFlow(CategoriesEditorState())

    val uiState: StateFlow<CategoriesUiState> = combine(
        categoryRepository.observeAllCategories(),
        editorState,
    ) { allCategories, editor ->
        val (archived, active) = allCategories.partition { it.archived }
        CategoriesUiState(
            activeCategories = active,
            archivedCategories = archived,
            isEditorOpen = editor.isEditorOpen,
            editingCategory = editor.editingCategory,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = CategoriesUiState(),
    )

    fun openNewCategoryEditor() {
        editorState.update { CategoriesEditorState(isEditorOpen = true, editingCategory = null) }
    }

    fun openEditCategoryEditor(category: Category) {
        editorState.update { CategoriesEditorState(isEditorOpen = true, editingCategory = category) }
    }

    fun closeEditor() {
        editorState.update { CategoriesEditorState(isEditorOpen = false, editingCategory = null) }
    }

    fun saveCategory(
        name: String,
        colorArgb: Long,
        iconKey: String,
    ) {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) return

        val editing = editorState.value.editingCategory
        editorState.update { CategoriesEditorState(isEditorOpen = false, editingCategory = null) }

        viewModelScope.launch {
            if (editing == null) {
                val nextSortOrder = (uiState.value.activeCategories.maxOfOrNull { it.sortOrder } ?: -1) + 1
                categoryRepository.createCategory(
                    name = trimmedName,
                    colorArgb = colorArgb,
                    iconKey = iconKey,
                    sortOrder = nextSortOrder,
                )
            } else {
                categoryRepository.updateCategory(
                    editing.copy(
                        name = trimmedName,
                        colorArgb = colorArgb,
                        iconKey = iconKey,
                    ),
                )
            }
        }
    }

    fun archiveCategory(categoryId: Long) {
        viewModelScope.launch {
            categoryRepository.setArchived(id = categoryId, archived = true)
        }
    }

    fun unarchiveCategory(categoryId: Long) {
        viewModelScope.launch {
            categoryRepository.setArchived(id = categoryId, archived = false)
        }
    }

    companion object {
        private const val STOP_TIMEOUT_MS = 5_000L

        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    CategoriesViewModel(
                        categoryRepository = container.categoryRepository,
                    ) as T
            }
    }
}
