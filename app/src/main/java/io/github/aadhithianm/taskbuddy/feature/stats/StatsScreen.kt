package io.github.aadhithianm.taskbuddy.feature.stats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.aadhithianm.taskbuddy.R
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddySpacing
import io.github.aadhithianm.taskbuddy.core.designsystem.components.TaskBuddyCard

@Composable
fun StatsRoute(
    viewModel: StatsViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    StatsScreen(
        uiState = uiState,
        onBack = onBack,
        modifier = modifier,
    )
}

@Composable
fun StatsScreen(
    uiState: StatsUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { StatsTopBar(onBack = onBack) },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(TaskBuddySpacing.Lg),
            verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Md),
        ) {
            item(key = "metrics_row_1") {
                StatsMetricsRow(
                    firstLabel = stringResource(R.string.stats_tasks_completed),
                    firstValue = uiState.completedTasksCount.toString(),
                    secondLabel = stringResource(R.string.stats_high_priority_done),
                    secondValue = uiState.highPriorityDoneCount.toString(),
                )
            }
            item(key = "metrics_row_2") {
                StatsMetricsRow(
                    firstLabel = stringResource(R.string.stats_weekly_rate),
                    firstValue = stringResource(R.string.stats_percent_format, uiState.weeklyCompletionPercent),
                    secondLabel = stringResource(R.string.stats_water_goal_days),
                    secondValue = uiState.waterGoalDaysCount.toString(),
                )
            }
            item(key = "streak_calendar") {
                StreakCalendarCard(
                    state = StreakCalendarState(
                        streakState = uiState.streakState,
                        streakMode = uiState.streakMode,
                        restWeekday = uiState.restWeekday,
                        pendingRestWeekday = uiState.pendingRestWeekday,
                        pendingRestEffectiveDate = uiState.pendingRestEffectiveDate,
                        today = uiState.today,
                        dayRecords = uiState.dayRecords,
                    ),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StatsTopBar(onBack: () -> Unit) {
    TopAppBar(
        title = { Text(text = stringResource(R.string.stats_title)) },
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
private fun StatsMetricsRow(
    firstLabel: String,
    firstValue: String,
    secondLabel: String,
    secondValue: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Md),
    ) {
        StatMetricCard(label = firstLabel, value = firstValue, modifier = Modifier.weight(1f))
        StatMetricCard(label = secondLabel, value = secondValue, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun StatMetricCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    TaskBuddyCard(modifier = modifier) {
        Column(
            modifier = Modifier.padding(TaskBuddySpacing.Md),
            verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Xs),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
