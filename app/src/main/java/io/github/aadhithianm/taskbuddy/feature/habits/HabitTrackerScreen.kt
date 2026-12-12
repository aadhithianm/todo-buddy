package io.github.aadhithianm.taskbuddy.feature.habits

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.aadhithianm.taskbuddy.R
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddySpacing
import io.github.aadhithianm.taskbuddy.core.designsystem.components.TaskBuddyCard
import io.github.aadhithianm.taskbuddy.core.designsystem.components.TaskBuddyTimePickerDialog
import io.github.aadhithianm.taskbuddy.notify.NotificationPermissionHelper
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private enum class WakeTimeTarget {
    START,
    END,
}

@Immutable
data class HabitTrackerActions(
    val onIncrementWater: () -> Unit,
    val onDecrementWater: () -> Unit,
    val onIncrementGoal: () -> Unit,
    val onDecrementGoal: () -> Unit,
    val onTogglePriority: (Boolean) -> Unit,
    val onToggleSmartReminders: (Boolean) -> Unit,
    val onUpdateWakeWindow: (LocalTime, LocalTime) -> Unit,
)

@Composable
fun HabitTrackerRoute(
    viewModel: HabitTrackerViewModel,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var hasPermission by remember {
        mutableStateOf(NotificationPermissionHelper.hasNotificationPermission(context))
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasPermission = granted || NotificationPermissionHelper.hasNotificationPermission(context)
    }

    LaunchedEffect(uiState.pendingPermissionPrompt) {
        if (uiState.pendingPermissionPrompt) {
            viewModel.consumePermissionPrompt()
            if (
                NotificationPermissionHelper.shouldShowContextualPrompt(
                    context = context,
                    remindersEnabled = uiState.remindersGloballyEnabled,
                    hasCreatedReminder = uiState.smartRemindersEnabled,
                )
            ) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                hasPermission = NotificationPermissionHelper.hasNotificationPermission(context)
            }
        }
    }

    val actions = remember(viewModel) {
        HabitTrackerActions(
            onIncrementWater = viewModel::incrementWater,
            onDecrementWater = viewModel::decrementWater,
            onIncrementGoal = { viewModel.updateDailyGoal(1) },
            onDecrementGoal = { viewModel.updateDailyGoal(-1) },
            onTogglePriority = viewModel::togglePriority,
            onToggleSmartReminders = viewModel::toggleSmartReminders,
            onUpdateWakeWindow = viewModel::updateWakeWindow,
        )
    }

    HabitTrackerScreen(
        uiState = uiState,
        hasNotificationPermission = hasPermission,
        onRequestNotificationPermission = {
            if (NotificationPermissionHelper.isPermissionRequired()) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        },
        actions = actions,
        modifier = modifier,
    )
}

@Composable
fun HabitTrackerScreen(
    uiState: HabitTrackerUiState,
    hasNotificationPermission: Boolean,
    onRequestNotificationPermission: () -> Unit,
    actions: HabitTrackerActions,
    modifier: Modifier = Modifier,
) {
    var activeTimePicker by remember { mutableStateOf<WakeTimeTarget?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(TaskBuddySpacing.Lg),
        verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Md),
    ) {
        item(key = "water_progress_card") {
            WaterProgressCard(uiState = uiState, actions = actions)
        }
        item(key = "water_goal_card") {
            WaterGoalCard(uiState = uiState, actions = actions)
        }
        item(key = "water_reminders_card") {
            WaterRemindersCard(
                uiState = uiState,
                hasNotificationPermission = hasNotificationPermission,
                actions = actions,
                onRequestNotificationPermission = onRequestNotificationPermission,
                onPickTime = { activeTimePicker = it },
            )
        }
    }

    activeTimePicker?.let { target ->
        val initialTime = if (target == WakeTimeTarget.START) uiState.wakeStart else uiState.wakeEnd
        TaskBuddyTimePickerDialog(
            initialTime = initialTime,
            confirmLabel = stringResource(R.string.habits_time_confirm),
            dismissLabel = stringResource(R.string.habits_time_cancel),
            onDismiss = { activeTimePicker = null },
            onConfirm = { picked ->
                activeTimePicker = null
                if (target == WakeTimeTarget.START) {
                    actions.onUpdateWakeWindow(picked, uiState.wakeEnd)
                } else {
                    actions.onUpdateWakeWindow(uiState.wakeStart, picked)
                }
            },
        )
    }
}

@Composable
private fun WaterGoalCard(
    uiState: HabitTrackerUiState,
    actions: HabitTrackerActions,
) {
    TaskBuddyCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Md)) {
            WaterGoalStepperRow(
                dailyGoal = uiState.dailyGoal,
                unit = uiState.unit,
                onDecrement = actions.onDecrementGoal,
                onIncrement = actions.onIncrementGoal,
            )
            HabitSwitchRow(
                title = stringResource(R.string.habits_priority_title),
                subtitle = stringResource(R.string.habits_priority_subtitle),
                checked = uiState.isPriority,
                onCheckedChange = actions.onTogglePriority,
            )
        }
    }
}

@Composable
private fun WaterGoalStepperRow(
    dailyGoal: Int,
    unit: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
) {
    val decGoalA11y = stringResource(R.string.a11y_habits_goal_decrement)
    val incGoalA11y = stringResource(R.string.a11y_habits_goal_increment)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .sizeIn(minHeight = TaskBuddySpacing.TouchTargetMin),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.habits_daily_goal_label),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(R.string.habits_daily_goal_value, dailyGoal, unit),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Sm)) {
            OutlinedButton(
                onClick = onDecrement,
                modifier = Modifier
                    .sizeIn(
                        minWidth = TaskBuddySpacing.TouchTargetMin,
                        minHeight = TaskBuddySpacing.TouchTargetMin,
                    )
                    .semantics { contentDescription = decGoalA11y },
            ) {
                Text(stringResource(R.string.habits_decrement_symbol))
            }
            OutlinedButton(
                onClick = onIncrement,
                modifier = Modifier
                    .sizeIn(
                        minWidth = TaskBuddySpacing.TouchTargetMin,
                        minHeight = TaskBuddySpacing.TouchTargetMin,
                    )
                    .semantics { contentDescription = incGoalA11y },
            ) {
                Text(stringResource(R.string.habits_increment_symbol))
            }
        }
    }
}

@Composable
private fun HabitSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .sizeIn(minHeight = TaskBuddySpacing.TouchTargetMin),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = TaskBuddySpacing.Md),
            verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Xs),
        ) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.sizeIn(
                minWidth = TaskBuddySpacing.TouchTargetMin,
                minHeight = TaskBuddySpacing.TouchTargetMin,
            ),
        )
    }
}

@Composable
private fun WaterRemindersCard(
    uiState: HabitTrackerUiState,
    hasNotificationPermission: Boolean,
    actions: HabitTrackerActions,
    onRequestNotificationPermission: () -> Unit,
    onPickTime: (WakeTimeTarget) -> Unit,
) {
    TaskBuddyCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Md)) {
            Text(
                text = stringResource(R.string.habits_reminders_section_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            HabitSwitchRow(
                title = stringResource(R.string.habits_reminders_toggle_title),
                subtitle = stringResource(R.string.habits_reminders_toggle_subtitle),
                checked = uiState.smartRemindersEnabled,
                onCheckedChange = actions.onToggleSmartReminders,
            )
            WakeWindowRow(
                wakeStart = uiState.wakeStart,
                wakeEnd = uiState.wakeEnd,
                onPickStart = { onPickTime(WakeTimeTarget.START) },
                onPickEnd = { onPickTime(WakeTimeTarget.END) },
            )
            WaterReminderStatusNote(
                remindersGloballyEnabled = uiState.remindersGloballyEnabled,
                smartRemindersEnabled = uiState.smartRemindersEnabled,
                hasNotificationPermission = hasNotificationPermission,
                onRequestNotificationPermission = onRequestNotificationPermission,
            )
        }
    }
}

@Composable
private fun WakeWindowRow(
    wakeStart: LocalTime,
    wakeEnd: LocalTime,
    onPickStart: () -> Unit,
    onPickEnd: () -> Unit,
) {
    val timeFormatter = remember { DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT) }
    Column(verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Sm)) {
        Text(
            text = stringResource(R.string.habits_wake_window_label),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Sm),
        ) {
            OutlinedButton(
                onClick = onPickStart,
                modifier = Modifier
                    .weight(1f)
                    .sizeIn(minHeight = TaskBuddySpacing.TouchTargetMin),
            ) {
                Text(
                    text = stringResource(R.string.habits_wake_start_label, wakeStart.format(timeFormatter)),
                    maxLines = 1,
                )
            }
            OutlinedButton(
                onClick = onPickEnd,
                modifier = Modifier
                    .weight(1f)
                    .sizeIn(minHeight = TaskBuddySpacing.TouchTargetMin),
            ) {
                Text(
                    text = stringResource(R.string.habits_wake_end_label, wakeEnd.format(timeFormatter)),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun WaterReminderStatusNote(
    remindersGloballyEnabled: Boolean,
    smartRemindersEnabled: Boolean,
    hasNotificationPermission: Boolean,
    onRequestNotificationPermission: () -> Unit,
) {
    if (!remindersGloballyEnabled) {
        Text(
            text = stringResource(R.string.habits_global_reminders_off),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    } else if (smartRemindersEnabled && !hasNotificationPermission) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.habits_permission_needed_message),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            TextButton(
                onClick = onRequestNotificationPermission,
                modifier = Modifier.sizeIn(minHeight = TaskBuddySpacing.TouchTargetMin),
            ) {
                Text(stringResource(R.string.habits_permission_allow))
            }
        }
    }
}
