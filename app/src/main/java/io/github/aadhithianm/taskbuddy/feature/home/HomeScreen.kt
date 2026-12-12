package io.github.aadhithianm.taskbuddy.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.aadhithianm.taskbuddy.R
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddyRadius
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddySpacing
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddyThemeTokens
import io.github.aadhithianm.taskbuddy.core.designsystem.components.EmptyStateAction
import io.github.aadhithianm.taskbuddy.core.designsystem.components.EmptyStateCard
import io.github.aadhithianm.taskbuddy.core.designsystem.components.TaskRow
import io.github.aadhithianm.taskbuddy.core.designsystem.components.TaskRowData
import io.github.aadhithianm.taskbuddy.feature.stats.StreakCalendarCard
import io.github.aadhithianm.taskbuddy.feature.stats.StreakCalendarState
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private val CategoryDotSize = 10.dp
private const val UNCATEGORIZED_KEY_ID = -1L

@Immutable
data class HomeActions(
    val onToggleTaskDone: (Long) -> Unit,
    val onTaskClick: (Long) -> Unit,
    val onDeleteTask: (Long) -> Unit,
    val onUndoDelete: () -> Unit,
    val onDismissUndo: () -> Unit,
    val onAddTaskClick: () -> Unit,
    val onPetTap: () -> Unit = {},
    val onPetLongPress: () -> Unit = {},
    val onStreakClick: () -> Unit = {},
    val onRewardsClick: () -> Unit = {},
)

@Composable
fun HomeRoute(
    viewModel: HomeViewModel,
    onTaskClick: (Long) -> Unit,
    onAddTaskClick: () -> Unit,
    onRewardsClick: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsState()
    val actions = remember(viewModel, onTaskClick, onAddTaskClick, onRewardsClick) {
        HomeActions(
            onToggleTaskDone = viewModel::toggleTaskDone,
            onTaskClick = onTaskClick,
            onDeleteTask = viewModel::deleteTask,
            onUndoDelete = viewModel::undoDelete,
            onDismissUndo = viewModel::clearUndo,
            onAddTaskClick = onAddTaskClick,
            onPetTap = viewModel::onPetTapped,
            onPetLongPress = viewModel::onPetLongPressed,
            onRewardsClick = onRewardsClick,
        )
    }
    HomeScreen(
        uiState = uiState,
        actions = actions,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    uiState: HomeUiState,
    actions: HomeActions,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var showStreakSheet by remember { mutableStateOf(false) }
    val deletedTask = uiState.deletedTaskForUndo
    val deletedMessage = deletedTask?.let { stringResource(R.string.home_task_deleted, it.title) }
    val undoLabel = stringResource(R.string.home_undo_action)

    LaunchedEffect(deletedTask?.id) {
        if (deletedTask != null && deletedMessage != null) {
            val result = snackbarHostState.showSnackbar(
                message = deletedMessage,
                actionLabel = undoLabel,
                duration = SnackbarDuration.Short,
            )
            when (result) {
                SnackbarResult.ActionPerformed -> actions.onUndoDelete()
                SnackbarResult.Dismissed -> actions.onDismissUndo()
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        HomeTaskList(
            uiState = uiState,
            actions = actions.copy(onStreakClick = { showStreakSheet = true }),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        )
    }

    if (showStreakSheet) {
        ModalBottomSheet(
            onDismissRequest = { showStreakSheet = false },
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Box(modifier = Modifier.padding(horizontal = TaskBuddySpacing.Lg, vertical = TaskBuddySpacing.Md)) {
                StreakCalendarCard(
                    state = StreakCalendarState(
                        streakState = uiState.streakState,
                        streakMode = uiState.streakMode,
                        restWeekday = uiState.restWeekday,
                        pendingRestWeekday = uiState.pendingRestWeekday,
                        pendingRestEffectiveDate = uiState.pendingRestWeekdayEffectiveDate,
                        today = uiState.today,
                        dayRecords = uiState.dayRecords,
                    ),
                )
            }
        }
    }
}

private data class HomeSectionSpec(
    val key: String,
    val title: String,
    val dotColor: Color,
    val tasks: List<HomeTaskItem>,
)

private data class HomeDueFormatter(
    val overdueLabel: String,
    val todayLabel: String,
    val timeFormatter: DateTimeFormatter,
)

@Composable
private fun HomeTaskList(
    uiState: HomeUiState,
    actions: HomeActions,
    modifier: Modifier = Modifier,
) {
    val overdueLabel = stringResource(R.string.home_due_overdue)
    val todayLabel = stringResource(R.string.home_due_today)
    val timeFormatter = remember { DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT) }
    val dueFormatter = remember(overdueLabel, todayLabel, timeFormatter) {
        HomeDueFormatter(overdueLabel, todayLabel, timeFormatter)
    }
    val priorityTitle = stringResource(R.string.home_priority_section_title)
    val priorityColor = TaskBuddyThemeTokens.colors.priorityHigh
    val uncategorizedTitle = stringResource(R.string.home_category_uncategorized)
    val defaultCategoryColor = MaterialTheme.colorScheme.primary

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = TaskBuddySpacing.Lg, vertical = TaskBuddySpacing.Lg),
        verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Md),
    ) {
        item(key = "home_header_pet_stage") {
            HomePetStageCard(
                uiState = uiState,
                callbacks = HomePetStageCallbacks(
                    onPetTap = actions.onPetTap,
                    onPetLongPress = actions.onPetLongPress,
                    onStreakClick = actions.onStreakClick,
                    onRewardsClick = actions.onRewardsClick,
                ),
            )
        }
        if (uiState.isEmpty) {
            item(key = "home_empty_state") {
                EmptyStateCard(
                    title = stringResource(R.string.home_empty_title),
                    message = stringResource(R.string.home_empty_message),
                    action = EmptyStateAction(stringResource(R.string.home_empty_action), actions.onAddTaskClick),
                )
            }
        } else {
            if (uiState.priorityTasks.isNotEmpty()) {
                homeTaskSection(
                    spec = HomeSectionSpec("priority", priorityTitle, priorityColor, uiState.priorityTasks),
                    dueFormatter = dueFormatter,
                    actions = actions,
                )
            }
            uiState.categoryGroups.forEach { group ->
                val groupKey = group.categoryId ?: UNCATEGORIZED_KEY_ID
                homeTaskSection(
                    spec = HomeSectionSpec(
                        key = "cat_$groupKey",
                        title = group.categoryName ?: uncategorizedTitle,
                        dotColor = group.categoryColorArgb?.let { Color(it) } ?: defaultCategoryColor,
                        tasks = group.tasks,
                    ),
                    dueFormatter = dueFormatter,
                    actions = actions,
                )
            }
        }
    }
}

private fun LazyListScope.homeTaskSection(
    spec: HomeSectionSpec,
    dueFormatter: HomeDueFormatter,
    actions: HomeActions,
) {
    item(key = "${spec.key}_header") {
        SectionHeader(
            title = spec.title,
            count = spec.tasks.size,
            dotColor = spec.dotColor,
        )
    }
    items(
        items = spec.tasks,
        key = { item -> "${spec.key}_${item.task.id}" },
    ) { item ->
        SwipeableTaskRow(
            rowData = item.toTaskRowData(
                dueFormatter.overdueLabel,
                dueFormatter.todayLabel,
                dueFormatter.timeFormatter,
            ),
            taskId = item.task.id,
            actions = actions,
        )
    }
}

@Composable
private fun SectionHeader(
    title: String,
    count: Int,
    dotColor: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = TaskBuddySpacing.Sm)
            .semantics { heading() },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Sm),
    ) {
        Box(
            modifier = Modifier
                .size(CategoryDotSize)
                .clip(CircleShape)
                .background(dotColor),
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SwipeableTaskRow(
    rowData: TaskRowData,
    taskId: Long,
    actions: HomeActions,
    modifier: Modifier = Modifier,
) {
    val dismissState = rememberSwipeToDismissBoxState()
    LaunchedEffect(dismissState.currentValue) {
        if (dismissState.currentValue == SwipeToDismissBoxValue.EndToStart) {
            actions.onDeleteTask(taskId)
        }
    }

    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier.fillMaxWidth(),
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
                    imageVector = Icons.Default.Delete,
                    contentDescription = stringResource(R.string.a11y_home_delete_task, rowData.title),
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
        },
    ) {
        TaskRow(
            data = rowData,
            onToggleDone = { actions.onToggleTaskDone(taskId) },
            onClick = { actions.onTaskClick(taskId) },
        )
    }
}

private fun HomeTaskItem.toTaskRowData(
    overdueLabel: String,
    todayLabel: String,
    timeFormatter: DateTimeFormatter,
): TaskRowData {
    val formattedTime = task.dueTime?.format(timeFormatter)
    val dueLabel = when {
        isOverdue && formattedTime != null -> "$overdueLabel · $formattedTime"
        isOverdue -> overdueLabel
        formattedTime != null -> "$todayLabel · $formattedTime"
        task.dueDate != null -> todayLabel
        else -> null
    }
    return TaskRowData(
        title = task.title,
        isDone = task.isDone,
        priority = task.priority,
        categoryName = categoryName,
        categoryColor = categoryColorArgb?.let { Color(it) },
        dueLabel = dueLabel,
    )
}
