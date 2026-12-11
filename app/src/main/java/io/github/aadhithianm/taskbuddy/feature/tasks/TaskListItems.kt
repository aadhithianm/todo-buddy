package io.github.aadhithianm.taskbuddy.feature.tasks

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import io.github.aadhithianm.taskbuddy.R
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddyRadius
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddySpacing
import io.github.aadhithianm.taskbuddy.core.designsystem.components.TaskRow
import io.github.aadhithianm.taskbuddy.core.designsystem.components.TaskRowData
import io.github.aadhithianm.taskbuddy.data.local.entity.Task
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
internal fun TaskSectionHeader(group: TaskTimeGroup) {
    val labelRes = when (group) {
        TaskTimeGroup.TODAY -> R.string.tasks_group_today
        TaskTimeGroup.TOMORROW -> R.string.tasks_group_tomorrow
        TaskTimeGroup.UPCOMING -> R.string.tasks_group_upcoming
        TaskTimeGroup.DONE -> R.string.tasks_group_done
    }
    Text(
        text = stringResource(labelRes),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(
            top = TaskBuddySpacing.Sm,
            bottom = TaskBuddySpacing.Xs,
        ),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SwipeToDeleteTaskRow(
    rowData: TaskRowData,
    onToggleDone: () -> Unit,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    val dismissState = rememberSwipeToDismissBoxState()
    LaunchedEffect(dismissState.currentValue) {
        if (dismissState.currentValue == SwipeToDismissBoxValue.EndToStart) {
            onDelete()
        }
    }
    val deleteA11y = stringResource(R.string.a11y_delete_task, rowData.title)

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        backgroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(TaskBuddyRadius.Medium))
                    .background(MaterialTheme.colorScheme.errorContainer)
                    .padding(horizontal = TaskBuddySpacing.Lg),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = deleteA11y,
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
        },
    ) {
        TaskRow(
            data = rowData,
            onToggleDone = onToggleDone,
            onClick = onClick,
        )
    }
}

internal fun formatDueLabel(
    task: Task,
    today: LocalDate,
    formatters: DueDateFormatters,
): String? {
    val datePart = task.dueDate?.let { date ->
        when (date) {
            today -> formatters.todayLabel
            today.plusDays(1) -> formatters.tomorrowLabel
            else -> formatters.dateFormatter.format(date)
        }
    }
    val timePart = task.dueTime?.let { formatters.timeFormatter.format(it) }
    return when {
        datePart != null && timePart != null -> "$datePart · $timePart"
        datePart != null -> datePart
        timePart != null -> timePart
        else -> null
    }
}
