package io.github.aadhithianm.taskbuddy.feature.tasks

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.aadhithianm.taskbuddy.R
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddyRadius
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddySpacing
import io.github.aadhithianm.taskbuddy.core.designsystem.components.EmptyStateAction
import io.github.aadhithianm.taskbuddy.core.designsystem.components.EmptyStateCard
import io.github.aadhithianm.taskbuddy.core.designsystem.components.TaskRowData
import io.github.aadhithianm.taskbuddy.data.local.entity.Category
import io.github.aadhithianm.taskbuddy.data.local.entity.Task
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private val FilterChipDotSize = 8.dp

@Immutable
data class TasksScreenActions(
    val onSelectTab: (TasksFilterTab) -> Unit,
    val onSelectCategory: (Long?) -> Unit,
    val onManageCategories: () -> Unit,
    val onAddTask: () -> Unit,
    val onEditTask: (Task) -> Unit,
    val onToggleTaskDone: (Long) -> Unit,
    val onDeleteTask: (Long) -> Unit,
    val onUndoDelete: () -> Unit,
    val onClearUndo: () -> Unit,
)

internal data class DueDateFormatters(
    val todayLabel: String,
    val tomorrowLabel: String,
    val dateFormatter: DateTimeFormatter,
    val timeFormatter: DateTimeFormatter,
)

@Composable
fun TasksRoute(
    viewModel: TasksViewModel,
    today: LocalDate,
    onManageCategories: () -> Unit,
    modifier: Modifier = Modifier,
    habitsContent: @Composable (Modifier) -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val actions = remember(viewModel, onManageCategories) {
        TasksScreenActions(
            onSelectTab = viewModel::selectTab,
            onSelectCategory = viewModel::selectCategory,
            onManageCategories = onManageCategories,
            onAddTask = viewModel::openNewTaskEditor,
            onEditTask = viewModel::openEditTaskEditor,
            onToggleTaskDone = viewModel::toggleTaskDone,
            onDeleteTask = viewModel::deleteTask,
            onUndoDelete = viewModel::undoDelete,
            onClearUndo = viewModel::clearUndoBanner,
        )
    }

    TasksScreen(
        uiState = uiState,
        today = today,
        actions = actions,
        modifier = modifier,
        habitsContent = habitsContent,
    )

    if (uiState.isEditorOpen) {
        val editingTask = uiState.editingTask
        val subtasks by remember(editingTask?.id) {
            if (editingTask != null) {
                viewModel.observeSubtasks(editingTask.id)
            } else {
                kotlinx.coroutines.flow.flowOf(emptyList())
            }
        }.collectAsStateWithLifecycle(initialValue = emptyList())
        TaskEditorSheet(
            initialTask = editingTask,
            categories = uiState.categories,
            today = today,
            subtasks = subtasks,
            callbacks = TaskEditorCallbacks(
                onDismiss = viewModel::closeEditor,
                onSave = viewModel::saveTask,
                onDelete = viewModel::deleteTask,
                onAddSubtask = { step -> editingTask?.let { viewModel.addSubtask(it.id, step) } },
                onToggleSubtask = viewModel::toggleSubtask,
                onDeleteSubtask = viewModel::deleteSubtask,
            ),
        )
    }
}

@Composable
fun TasksScreen(
    uiState: TasksUiState,
    today: LocalDate,
    actions: TasksScreenActions,
    modifier: Modifier = Modifier,
    habitsContent: @Composable (Modifier) -> Unit = {},
) {
    val snackbarHostState = remember { SnackbarHostState() }
    TasksUndoSnackbarEffect(
        deletedTitle = uiState.lastDeletedTaskTitle,
        snackbarHostState = snackbarHostState,
        onUndoDelete = actions.onUndoDelete,
        onClearUndo = actions.onClearUndo,
    )

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            if (uiState.selectedTab != TasksFilterTab.HABITS) {
                AddTaskFab(onClick = actions.onAddTask)
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            TasksHeaderRow(onManageCategories = actions.onManageCategories)
            TasksFilterTabs(selectedTab = uiState.selectedTab, onSelectTab = actions.onSelectTab)
            if (uiState.selectedTab != TasksFilterTab.HABITS) {
                CategoryFilterRow(
                    categories = uiState.categories,
                    selectedCategoryId = uiState.selectedCategoryId,
                    onSelectCategory = actions.onSelectCategory,
                )
            }
            TasksBodyContent(
                uiState = uiState,
                today = today,
                actions = actions,
                habitsContent = habitsContent,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun TasksUndoSnackbarEffect(
    deletedTitle: String?,
    snackbarHostState: SnackbarHostState,
    onUndoDelete: () -> Unit,
    onClearUndo: () -> Unit,
) {
    val deletedMessage = deletedTitle?.let { stringResource(R.string.tasks_deleted_snackbar, it) }
    val undoLabel = stringResource(R.string.tasks_undo)

    LaunchedEffect(deletedTitle, deletedMessage) {
        if (deletedTitle != null && deletedMessage != null) {
            val result = snackbarHostState.showSnackbar(
                message = deletedMessage,
                actionLabel = undoLabel,
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) onUndoDelete() else onClearUndo()
        }
    }
}

@Composable
private fun AddTaskFab(onClick: () -> Unit) {
    val addTaskA11y = stringResource(R.string.tasks_add_task)
    FloatingActionButton(
        onClick = onClick,
        shape = RoundedCornerShape(TaskBuddyRadius.Medium),
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        modifier = Modifier.semantics { contentDescription = addTaskA11y },
    ) {
        Icon(imageVector = Icons.Rounded.Add, contentDescription = addTaskA11y)
    }
}

@Composable
private fun TasksHeaderRow(onManageCategories: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = TaskBuddySpacing.Lg,
                end = TaskBuddySpacing.Sm,
                top = TaskBuddySpacing.Md,
                bottom = TaskBuddySpacing.Xs,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.tasks_screen_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
        TextButton(
            onClick = onManageCategories,
            modifier = Modifier.sizeIn(minHeight = TaskBuddySpacing.TouchTargetMin),
        ) {
            Text(
                text = stringResource(R.string.tasks_manage_categories),
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TasksFilterTabs(
    selectedTab: TasksFilterTab,
    onSelectTab: (TasksFilterTab) -> Unit,
) {
    val tabs = TasksFilterTab.entries
    SecondaryTabRow(
        selectedTabIndex = tabs.indexOf(selectedTab),
        containerColor = MaterialTheme.colorScheme.background,
    ) {
        tabs.forEach { tab ->
            val labelRes = when (tab) {
                TasksFilterTab.ALL -> R.string.tasks_tab_all
                TasksFilterTab.PRIORITY -> R.string.tasks_tab_priority
                TasksFilterTab.HABITS -> R.string.tasks_tab_habits
            }
            Tab(
                selected = selectedTab == tab,
                onClick = { onSelectTab(tab) },
                modifier = Modifier.sizeIn(minHeight = TaskBuddySpacing.TouchTargetMin),
                text = {
                    Text(
                        text = stringResource(labelRes),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                    )
                },
            )
        }
    }
}

@Composable
private fun CategoryFilterRow(
    categories: List<Category>,
    selectedCategoryId: Long?,
    onSelectCategory: (Long?) -> Unit,
) {
    if (categories.isEmpty()) return

    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(
            horizontal = TaskBuddySpacing.Lg,
            vertical = TaskBuddySpacing.Sm,
        ),
        horizontalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Sm),
    ) {
        item(key = "all_categories") {
            FilterChip(
                selected = selectedCategoryId == null,
                onClick = { onSelectCategory(null) },
                modifier = Modifier.sizeIn(minHeight = TaskBuddySpacing.TouchTargetMin),
                shape = RoundedCornerShape(TaskBuddyRadius.Small),
                label = { Text(stringResource(R.string.tasks_filter_all_categories)) },
            )
        }
        items(categories, key = { it.id }) { category ->
            FilterChip(
                selected = selectedCategoryId == category.id,
                onClick = { onSelectCategory(category.id) },
                modifier = Modifier.sizeIn(minHeight = TaskBuddySpacing.TouchTargetMin),
                shape = RoundedCornerShape(TaskBuddyRadius.Small),
                leadingIcon = {
                    Box(
                        modifier = Modifier
                            .size(FilterChipDotSize)
                            .clip(CircleShape)
                            .background(Color(category.colorArgb)),
                    )
                },
                label = { Text(category.name, maxLines = 1) },
            )
        }
    }
}

@Composable
private fun TasksBodyContent(
    uiState: TasksUiState,
    today: LocalDate,
    actions: TasksScreenActions,
    habitsContent: @Composable (Modifier) -> Unit,
    modifier: Modifier = Modifier,
) {
    when {
        uiState.selectedTab == TasksFilterTab.HABITS -> {
            habitsContent(modifier)
        }
        uiState.sections.isEmpty() -> {
            TasksEmptyState(uiState = uiState, onAddTask = actions.onAddTask, modifier = modifier)
        }
        else -> {
            TasksGroupedList(uiState = uiState, today = today, actions = actions, modifier = modifier)
        }
    }
}

@Composable
private fun TasksEmptyState(
    uiState: TasksUiState,
    onAddTask: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val (titleRes, messageRes) = when {
        uiState.selectedCategoryId != null ->
            R.string.tasks_empty_category_title to R.string.tasks_empty_category_message
        uiState.selectedTab == TasksFilterTab.PRIORITY ->
            R.string.tasks_empty_priority_title to R.string.tasks_empty_priority_message
        else ->
            R.string.tasks_empty_all_title to R.string.tasks_empty_all_message
    }
    Box(modifier = modifier.fillMaxSize().padding(TaskBuddySpacing.Lg)) {
        EmptyStateCard(
            title = stringResource(titleRes),
            message = stringResource(messageRes),
            action = EmptyStateAction(
                label = stringResource(R.string.tasks_add_task),
                onClick = onAddTask,
            ),
        )
    }
}

@Composable
private fun TasksGroupedList(
    uiState: TasksUiState,
    today: LocalDate,
    actions: TasksScreenActions,
    modifier: Modifier = Modifier,
) {
    val todayLabel = stringResource(R.string.tasks_due_today)
    val tomorrowLabel = stringResource(R.string.tasks_due_tomorrow)
    val formatters = remember(todayLabel, tomorrowLabel) {
        DueDateFormatters(
            todayLabel = todayLabel,
            tomorrowLabel = tomorrowLabel,
            dateFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM),
            timeFormatter = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT),
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = TaskBuddySpacing.Lg,
            end = TaskBuddySpacing.Lg,
            top = TaskBuddySpacing.Sm,
            bottom = TaskBuddySpacing.Xxxl + TaskBuddySpacing.Xl,
        ),
        verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Sm),
    ) {
        uiState.sections.forEach { section ->
            item(key = "header_${section.group.name}") {
                TaskSectionHeader(group = section.group)
            }
            items(items = section.tasks, key = { it.id }) { task ->
                val category = task.categoryId?.let { uiState.allCategoriesById[it] }
                val rowData = TaskRowData(
                    title = task.title,
                    isDone = task.isDone,
                    priority = task.priority,
                    categoryName = category?.name,
                    categoryColor = category?.let { Color(it.colorArgb) },
                    dueLabel = formatDueLabel(task = task, today = today, formatters = formatters),
                )
                SwipeToDeleteTaskRow(
                    rowData = rowData,
                    onToggleDone = { actions.onToggleTaskDone(task.id) },
                    onClick = { actions.onEditTask(task) },
                    onDelete = { actions.onDeleteTask(task.id) },
                )
            }
        }
    }
}
