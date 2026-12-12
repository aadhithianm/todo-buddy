package io.github.aadhithianm.taskbuddy.feature.tasks

import androidx.compose.runtime.Immutable
import io.github.aadhithianm.taskbuddy.data.local.entity.SubtaskEntity

@Immutable
internal data class SubtasksEditorState(
    val isEditing: Boolean,
    val subtasks: List<SubtaskEntity>,
    val pendingSubtasks: List<String>,
    val onAddSubtask: (String) -> Unit,
    val onToggleSubtask: (Long) -> Unit,
    val onDeleteSubtask: (Long) -> Unit,
    val onDeletePending: (Int) -> Unit,
)
