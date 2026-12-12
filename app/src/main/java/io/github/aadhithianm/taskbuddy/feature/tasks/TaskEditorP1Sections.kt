package io.github.aadhithianm.taskbuddy.feature.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.aadhithianm.taskbuddy.R
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddyRadius
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddySpacing
import io.github.aadhithianm.taskbuddy.data.local.entity.RepeatRule

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RepeatRulePickerSection(
    selected: RepeatRule,
    onSelect: (RepeatRule) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Sm)) {
        Text(
            text = stringResource(R.string.repeat_label),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Sm),
            verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Xs),
        ) {
            RepeatRule.entries.forEach { rule ->
                val labelRes = when (rule) {
                    RepeatRule.NONE -> R.string.repeat_none
                    RepeatRule.DAILY -> R.string.repeat_daily
                    RepeatRule.WEEKDAYS -> R.string.repeat_weekdays
                    RepeatRule.WEEKLY -> R.string.repeat_weekly
                    RepeatRule.MONTHLY -> R.string.repeat_monthly
                }
                FilterChip(
                    selected = selected == rule,
                    onClick = { onSelect(rule) },
                    modifier = Modifier.sizeIn(minHeight = TaskBuddySpacing.TouchTargetMin),
                    shape = RoundedCornerShape(TaskBuddyRadius.Small),
                    label = { Text(stringResource(labelRes)) },
                )
            }
        }
    }
}

@Composable
internal fun SubtasksEditorSection(state: SubtasksEditorState) {
    var draftStep by remember { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Sm)) {
        Text(
            text = stringResource(R.string.subtasks_label),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        SubtasksListContent(state = state)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Sm),
        ) {
            OutlinedTextField(
                value = draftStep,
                onValueChange = { draftStep = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text(stringResource(R.string.subtask_add_hint)) },
                singleLine = true,
                shape = RoundedCornerShape(TaskBuddyRadius.Small),
            )
            IconButton(
                onClick = {
                    val trimmed = draftStep.trim()
                    if (trimmed.isNotEmpty()) {
                        state.onAddSubtask(trimmed)
                        draftStep = ""
                    }
                },
                modifier = Modifier.sizeIn(
                    minWidth = TaskBuddySpacing.TouchTargetMin,
                    minHeight = TaskBuddySpacing.TouchTargetMin,
                ),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.subtask_add_cd),
                )
            }
        }
    }
}

@Composable
private fun SubtasksListContent(state: SubtasksEditorState) {
    if (state.isEditing) {
        state.subtasks.forEach { subtask ->
            SubtaskItemRow(
                title = subtask.title,
                isDone = subtask.isDone,
                showCheckbox = true,
                onToggle = { state.onToggleSubtask(subtask.id) },
                onDelete = { state.onDeleteSubtask(subtask.id) },
            )
        }
    } else {
        state.pendingSubtasks.forEachIndexed { index, stepTitle ->
            SubtaskItemRow(
                title = stepTitle,
                isDone = false,
                showCheckbox = false,
                onToggle = {},
                onDelete = { state.onDeletePending(index) },
            )
        }
    }
}

@Composable
private fun SubtaskItemRow(
    title: String,
    isDone: Boolean,
    showCheckbox: Boolean,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Xs),
    ) {
        if (showCheckbox) {
            Checkbox(checked = isDone, onCheckedChange = { onToggle() })
        }
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        IconButton(
            onClick = onDelete,
            modifier = Modifier.sizeIn(
                minWidth = TaskBuddySpacing.TouchTargetMin,
                minHeight = TaskBuddySpacing.TouchTargetMin,
            ),
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = stringResource(R.string.subtask_delete_cd),
            )
        }
    }
}
