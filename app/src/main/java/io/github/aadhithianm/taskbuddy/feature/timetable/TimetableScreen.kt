package io.github.aadhithianm.taskbuddy.feature.timetable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.aadhithianm.taskbuddy.R
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddySpacing
import io.github.aadhithianm.taskbuddy.core.designsystem.components.EmptyStateCard
import io.github.aadhithianm.taskbuddy.core.designsystem.components.TaskRow
import io.github.aadhithianm.taskbuddy.core.designsystem.components.TaskRowData
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

@Composable
fun TimetableRoute(
    viewModel: TimetableViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    TimetableScreen(
        uiState = uiState,
        onToggleTaskDone = viewModel::toggleTaskDone,
        onBack = onBack,
        modifier = modifier,
    )
}

@Composable
fun TimetableScreen(
    uiState: TimetableUiState,
    onToggleTaskDone: (Long) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val timeFormatter = remember { DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT) }
    val dateFormatter = remember { DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault()) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { TimetableTopBar(onBack = onBack) },
    ) { innerPadding ->
        if (uiState.groups.isEmpty()) {
            EmptyStateCard(
                title = stringResource(R.string.timetable_empty_title),
                message = stringResource(R.string.timetable_empty_message),
                modifier = Modifier.padding(innerPadding).padding(TaskBuddySpacing.Lg),
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(TaskBuddySpacing.Lg),
                verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Sm),
            ) {
                uiState.groups.forEachIndexed { index, group ->
                    item(key = "header_${index}_${group.date}_${group.isOverdue}") {
                        TimetableSectionHeader(group = group, today = uiState.today, dateFormatter = dateFormatter)
                    }
                    items(items = group.tasks, key = { "tt_${it.id}" }) { task ->
                        val category = task.categoryId?.let { uiState.categoriesById[it] }
                        TaskRow(
                            data = TaskRowData(
                                title = task.title,
                                isDone = task.isDone,
                                priority = task.priority,
                                categoryName = category?.name,
                                categoryColor = category?.colorArgb?.let(::Color),
                                dueLabel = task.dueTime?.format(timeFormatter),
                            ),
                            onToggleDone = { onToggleTaskDone(task.id) },
                            onClick = { onToggleTaskDone(task.id) },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimetableTopBar(onBack: () -> Unit) {
    TopAppBar(
        title = { Text(text = stringResource(R.string.timetable_title)) },
        navigationIcon = {
            IconButton(
                onClick = onBack,
                modifier = Modifier.sizeIn(
                    minWidth = TaskBuddySpacing.TouchTargetMin,
                    minHeight = TaskBuddySpacing.TouchTargetMin,
                ),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.rewards_back_cd),
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
        ),
    )
}

@Composable
private fun TimetableSectionHeader(
    group: TimetableDayGroup,
    today: LocalDate,
    dateFormatter: DateTimeFormatter,
) {
    val label = when {
        group.isOverdue -> stringResource(R.string.timetable_overdue)
        group.date == null -> stringResource(R.string.timetable_unscheduled)
        group.date == today -> stringResource(R.string.timetable_today)
        group.date == today.plusDays(1) -> stringResource(R.string.timetable_tomorrow)
        else -> group.date.format(dateFormatter)
    }
    Text(
        text = label,
        style = MaterialTheme.typography.titleMedium,
        color = if (group.isOverdue) {
            MaterialTheme.colorScheme.error
        } else {
            MaterialTheme.colorScheme.onBackground
        },
        modifier = Modifier
            .padding(top = TaskBuddySpacing.Sm)
            .semantics { heading() },
    )
}
