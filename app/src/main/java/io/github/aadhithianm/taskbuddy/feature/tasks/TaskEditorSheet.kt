package io.github.aadhithianm.taskbuddy.feature.tasks

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.aadhithianm.taskbuddy.R
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddyRadius
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddySpacing
import io.github.aadhithianm.taskbuddy.core.designsystem.components.PriorityBadge
import io.github.aadhithianm.taskbuddy.data.local.entity.Category
import io.github.aadhithianm.taskbuddy.data.local.entity.RepeatRule
import io.github.aadhithianm.taskbuddy.data.local.entity.SubtaskEntity
import io.github.aadhithianm.taskbuddy.data.local.entity.Task
import io.github.aadhithianm.taskbuddy.data.local.entity.TaskPriority
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private val CategorySwatchSize = 10.dp
private const val NOTES_MAX_LINES = 4
private const val DEFAULT_DUE_HOUR = 9
private const val DEFAULT_DUE_MINUTE = 0

@Immutable
data class TaskEditorCallbacks(
    val onDismiss: () -> Unit,
    val onSave: (TaskDraft) -> Unit,
    val onDelete: ((Long) -> Unit)? = null,
    val onAddSubtask: (String) -> Unit = {},
    val onToggleSubtask: (Long) -> Unit = {},
    val onDeleteSubtask: (Long) -> Unit = {},
)

private data class DueScheduleState(
    val dueDate: LocalDate?,
    val dueTime: LocalTime?,
    val onDueDateChange: (LocalDate?) -> Unit,
    val onOpenDatePicker: () -> Unit,
    val onOpenTimePicker: () -> Unit,
    val onClearTime: () -> Unit,
    val subtasks: List<SubtaskEntity> = emptyList(),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskEditorSheet(
    initialTask: Task?,
    categories: List<Category>,
    today: LocalDate,
    callbacks: TaskEditorCallbacks,
    subtasks: List<SubtaskEntity> = emptyList(),
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var dueDate by remember(initialTask?.id) { mutableStateOf(initialTask?.dueDate) }
    var dueTime by remember(initialTask?.id) { mutableStateOf(initialTask?.dueTime) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    val scheduleState = DueScheduleState(
        dueDate = dueDate,
        dueTime = dueTime,
        onDueDateChange = { nextDate ->
            dueDate = nextDate
            if (nextDate == null) dueTime = null
        },
        onOpenDatePicker = { showDatePicker = true },
        onOpenTimePicker = { showTimePicker = true },
        onClearTime = { dueTime = null },
        subtasks = subtasks,
    )

    ModalBottomSheet(
        onDismissRequest = callbacks.onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(
            topStart = TaskBuddyRadius.Large,
            topEnd = TaskBuddyRadius.Large,
        ),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        TaskEditorFormContent(
            initialTask = initialTask,
            categories = categories,
            today = today,
            scheduleState = scheduleState,
            callbacks = callbacks,
        )
    }

    if (showDatePicker) {
        TaskDueDatePickerDialog(
            initialDate = dueDate ?: today,
            onDismiss = { showDatePicker = false },
            onConfirm = { pickedDate ->
                dueDate = pickedDate
                showDatePicker = false
            },
        )
    }

    if (showTimePicker) {
        TaskDueTimePickerDialog(
            initialTime = dueTime ?: LocalTime.of(DEFAULT_DUE_HOUR, DEFAULT_DUE_MINUTE),
            onDismiss = { showTimePicker = false },
            onConfirm = { pickedTime ->
                if (dueDate == null) dueDate = today
                dueTime = pickedTime
                showTimePicker = false
            },
        )
    }
}

@Composable
private fun TaskEditorFormContent(
    initialTask: Task?,
    categories: List<Category>,
    today: LocalDate,
    scheduleState: DueScheduleState,
    callbacks: TaskEditorCallbacks,
) {
    var title by rememberSaveable(initialTask?.id) { mutableStateOf(initialTask?.title.orEmpty()) }
    var notes by rememberSaveable(initialTask?.id) { mutableStateOf(initialTask?.notes.orEmpty()) }
    var categoryId by rememberSaveable(initialTask?.id) { mutableStateOf(initialTask?.categoryId) }
    var priority by rememberSaveable(initialTask?.id) {
        mutableStateOf(initialTask?.priority ?: TaskPriority.MEDIUM)
    }
    var repeatRule by rememberSaveable(initialTask?.id) {
        mutableStateOf(RepeatRule.fromStorage(initialTask?.repeatRule))
    }
    var pendingSubtasks by remember(initialTask?.id) { mutableStateOf<List<String>>(emptyList()) }
    var showTitleError by rememberSaveable(initialTask?.id) { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = TaskBuddySpacing.Xl)
            .padding(bottom = TaskBuddySpacing.Xl)
            .navigationBarsPadding()
            .imePadding(),
        verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Lg),
    ) {
        TaskEditorHeader(isEditing = initialTask != null)
        TaskTitleAndNotesFields(
            title, notes, showTitleError,
            onTitleChange = { title = it; if (showTitleError && it.isNotBlank()) showTitleError = false },
            onNotesChange = { notes = it },
        )
        PriorityPickerSection(selected = priority, onSelect = { priority = it })
        CategoryPickerSection(categories, categoryId, onSelect = { categoryId = it })
        TaskEditorScheduleSection(today = today, scheduleState = scheduleState)
        RepeatRulePickerSection(selected = repeatRule, onSelect = { repeatRule = it })
        SubtasksEditorSection(
            state = SubtasksEditorState(
                isEditing = initialTask != null,
                subtasks = scheduleState.subtasks,
                pendingSubtasks = pendingSubtasks,
                onAddSubtask = { step ->
                    if (initialTask != null) callbacks.onAddSubtask(step) else pendingSubtasks += step
                },
                onToggleSubtask = callbacks.onToggleSubtask,
                onDeleteSubtask = callbacks.onDeleteSubtask,
                onDeletePending = { idx -> pendingSubtasks = pendingSubtasks.filterIndexed { i, _ -> i != idx } },
            ),
        )
        EditorActionRow(
            isEditing = initialTask != null,
            onDelete = { initialTask?.let { callbacks.onDelete?.invoke(it.id) } },
            onSave = {
                if (title.isBlank()) showTitleError = true else callbacks.onSave(
                    TaskDraft(
                        title, notes, categoryId, priority,
                        scheduleState.dueDate, scheduleState.dueTime, repeatRule, pendingSubtasks,
                    ),
                )
            },
        )
    }
}

@Composable
private fun TaskEditorHeader(isEditing: Boolean) {
    Text(
        text = stringResource(if (isEditing) R.string.editor_title_edit else R.string.editor_title_new),
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
private fun TaskEditorScheduleSection(
    today: LocalDate,
    scheduleState: DueScheduleState,
) {
    DueDateSection(
        dueDate = scheduleState.dueDate,
        today = today,
        onDueDateChange = scheduleState.onDueDateChange,
        onOpenDatePicker = scheduleState.onOpenDatePicker,
    )
    DueTimeSection(
        dueTime = scheduleState.dueTime,
        onOpenTimePicker = scheduleState.onOpenTimePicker,
        onClearTime = scheduleState.onClearTime,
    )
}

@Composable
private fun TaskTitleAndNotesFields(
    title: String,
    notes: String,
    showTitleError: Boolean,
    onTitleChange: (String) -> Unit,
    onNotesChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = title,
        onValueChange = onTitleChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(R.string.editor_field_title_label)) },
        placeholder = { Text(stringResource(R.string.editor_field_title_placeholder)) },
        isError = showTitleError,
        supportingText = if (showTitleError) {
            { Text(stringResource(R.string.editor_field_title_error)) }
        } else {
            null
        },
        singleLine = true,
        shape = RoundedCornerShape(TaskBuddyRadius.Small),
    )

    OutlinedTextField(
        value = notes,
        onValueChange = onNotesChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(R.string.editor_field_notes_label)) },
        placeholder = { Text(stringResource(R.string.editor_field_notes_placeholder)) },
        maxLines = NOTES_MAX_LINES,
        shape = RoundedCornerShape(TaskBuddyRadius.Small),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PriorityPickerSection(
    selected: TaskPriority,
    onSelect: (TaskPriority) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Sm)) {
        Text(
            text = stringResource(R.string.editor_section_priority),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Sm),
            verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Xs),
        ) {
            TaskPriority.entries.forEach { option ->
                FilterChip(
                    selected = selected == option,
                    onClick = { onSelect(option) },
                    modifier = Modifier.sizeIn(minHeight = TaskBuddySpacing.TouchTargetMin),
                    shape = RoundedCornerShape(TaskBuddyRadius.Small),
                    label = { PriorityBadge(priority = option) },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryPickerSection(
    categories: List<Category>,
    selectedCategoryId: Long?,
    onSelect: (Long?) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Sm)) {
        Text(
            text = stringResource(R.string.editor_section_category),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Sm),
            verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Xs),
        ) {
            FilterChip(
                selected = selectedCategoryId == null,
                onClick = { onSelect(null) },
                modifier = Modifier.sizeIn(minHeight = TaskBuddySpacing.TouchTargetMin),
                shape = RoundedCornerShape(TaskBuddyRadius.Small),
                label = { Text(stringResource(R.string.editor_category_none)) },
            )
            categories.forEach { category ->
                FilterChip(
                    selected = selectedCategoryId == category.id,
                    onClick = { onSelect(category.id) },
                    modifier = Modifier.sizeIn(minHeight = TaskBuddySpacing.TouchTargetMin),
                    shape = RoundedCornerShape(TaskBuddyRadius.Small),
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(CategorySwatchSize)
                                .clip(CircleShape)
                                .background(Color(category.colorArgb)),
                        )
                    },
                    label = { Text(category.name, maxLines = 1) },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DueDateSection(
    dueDate: LocalDate?,
    today: LocalDate,
    onDueDateChange: (LocalDate?) -> Unit,
    onOpenDatePicker: () -> Unit,
) {
    val tomorrow = today.plusDays(1)
    val dateFormatter = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM) }
    val clearDateA11y = stringResource(R.string.a11y_clear_due_date)

    Column(verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Sm)) {
        Text(
            text = stringResource(R.string.editor_section_due),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Sm),
            verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Xs),
        ) {
            FilterChip(
                selected = dueDate == today,
                onClick = { onDueDateChange(today) },
                modifier = Modifier.sizeIn(minHeight = TaskBuddySpacing.TouchTargetMin),
                shape = RoundedCornerShape(TaskBuddyRadius.Small),
                label = { Text(stringResource(R.string.tasks_due_today)) },
            )
            FilterChip(
                selected = dueDate == tomorrow,
                onClick = { onDueDateChange(tomorrow) },
                modifier = Modifier.sizeIn(minHeight = TaskBuddySpacing.TouchTargetMin),
                shape = RoundedCornerShape(TaskBuddyRadius.Small),
                label = { Text(stringResource(R.string.tasks_due_tomorrow)) },
            )
            OutlinedButton(
                onClick = onOpenDatePicker,
                modifier = Modifier.sizeIn(minHeight = TaskBuddySpacing.TouchTargetMin),
                shape = RoundedCornerShape(TaskBuddyRadius.Small),
            ) {
                Icon(
                    imageVector = Icons.Rounded.DateRange,
                    contentDescription = null,
                    modifier = Modifier.padding(end = TaskBuddySpacing.Xs),
                )
                Text(
                    text = dueDate?.let { dateFormatter.format(it) }
                        ?: stringResource(R.string.editor_pick_date),
                )
            }
            if (dueDate != null) {
                IconButton(
                    onClick = { onDueDateChange(null) },
                    modifier = Modifier
                        .size(TaskBuddySpacing.TouchTargetMin)
                        .semantics { contentDescription = clearDateA11y },
                ) {
                    Icon(imageVector = Icons.Rounded.Close, contentDescription = clearDateA11y)
                }
            }
        }
    }
}

@Composable
private fun DueTimeSection(
    dueTime: LocalTime?,
    onOpenTimePicker: () -> Unit,
    onClearTime: () -> Unit,
) {
    val timeFormatter = remember { DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT) }
    val clearTimeA11y = stringResource(R.string.a11y_clear_due_time)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Sm),
    ) {
        OutlinedButton(
            onClick = onOpenTimePicker,
            modifier = Modifier.sizeIn(minHeight = TaskBuddySpacing.TouchTargetMin),
            shape = RoundedCornerShape(TaskBuddyRadius.Small),
        ) {
            Icon(
                imageVector = Icons.Rounded.Notifications,
                contentDescription = null,
                modifier = Modifier.padding(end = TaskBuddySpacing.Xs),
            )
            Text(
                text = dueTime?.let { timeFormatter.format(it) }
                    ?: stringResource(R.string.editor_pick_time),
            )
        }
        if (dueTime != null) {
            IconButton(
                onClick = onClearTime,
                modifier = Modifier
                    .size(TaskBuddySpacing.TouchTargetMin)
                    .semantics { contentDescription = clearTimeA11y },
            ) {
                Icon(imageVector = Icons.Rounded.Close, contentDescription = clearTimeA11y)
            }
        }
    }
}

@Composable
private fun EditorActionRow(
    isEditing: Boolean,
    onDelete: () -> Unit,
    onSave: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Sm),
    ) {
        if (isEditing) {
            TextButton(
                onClick = onDelete,
                modifier = Modifier.sizeIn(minHeight = TaskBuddySpacing.TouchTargetMin),
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.error,
                ),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = null,
                    modifier = Modifier.padding(end = TaskBuddySpacing.Xs),
                )
                Text(stringResource(R.string.editor_delete))
            }
        }
        Spacer(modifier = Modifier.weight(1f))
        Button(
            onClick = onSave,
            modifier = Modifier.sizeIn(minHeight = TaskBuddySpacing.TouchTargetMin),
            shape = RoundedCornerShape(TaskBuddyRadius.Small),
        ) {
            Text(stringResource(R.string.editor_save))
        }
    }
}
