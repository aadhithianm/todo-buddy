package io.github.aadhithianm.taskbuddy.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.aadhithianm.taskbuddy.R
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddySpacing
import io.github.aadhithianm.taskbuddy.core.designsystem.components.TaskBuddyCard
import io.github.aadhithianm.taskbuddy.core.designsystem.components.TaskBuddyCardDefaults
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
internal fun NotificationsSettingsSection(
    uiState: SettingsUiState,
    hasNotificationPermission: Boolean,
    actions: SettingsActions,
    onPickTime: (QuietHoursTarget) -> Unit,
) {
    TaskBuddyCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Md)) {
            Text(
                text = stringResource(R.string.settings_notifications_section),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
            SettingsSwitchRow(
                title = stringResource(R.string.settings_reminders_title),
                subtitle = stringResource(R.string.settings_reminders_subtitle),
                checked = uiState.remindersEnabled,
                onCheckedChange = actions.onSetRemindersEnabled,
            )
            if (uiState.remindersEnabled && !hasNotificationPermission) {
                NotificationPermissionRow(onAllow = actions.onRequestNotificationPermission)
            }
            DailyCapRow(
                cap = uiState.maxPetNotificationsPerDay,
                onDecrease = actions.onDecreaseCap,
                onIncrease = actions.onIncreaseCap,
            )
            QuietHoursRow(
                quietStart = uiState.quietHoursStart,
                quietEnd = uiState.quietHoursEnd,
                onPickStart = { onPickTime(QuietHoursTarget.START) },
                onPickEnd = { onPickTime(QuietHoursTarget.END) },
            )
        }
    }
}

@Composable
private fun NotificationPermissionRow(onAllow: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.settings_permission_banner),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        TextButton(
            onClick = onAllow,
            modifier = Modifier.sizeIn(minHeight = TaskBuddySpacing.TouchTargetMin),
        ) {
            Text(stringResource(R.string.settings_permission_allow))
        }
    }
}

@Composable
private fun QuietHoursRow(
    quietStart: LocalTime,
    quietEnd: LocalTime,
    onPickStart: () -> Unit,
    onPickEnd: () -> Unit,
) {
    val timeFormatter = remember { DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT) }
    Column(verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Sm)) {
        Text(
            text = stringResource(R.string.settings_quiet_hours_label),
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
                    text = stringResource(R.string.settings_quiet_hours_start, quietStart.format(timeFormatter)),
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
                    text = stringResource(R.string.settings_quiet_hours_end, quietEnd.format(timeFormatter)),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun DailyCapRow(
    cap: Int,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
) {
    val decA11y = stringResource(R.string.a11y_settings_cap_decrease)
    val incA11y = stringResource(R.string.a11y_settings_cap_increase)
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
            Text(text = stringResource(R.string.settings_daily_cap_title), style = MaterialTheme.typography.bodyLarge)
            Text(
                text = stringResource(R.string.settings_daily_cap_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        DailyCapStepper(
            cap = cap,
            decA11y = decA11y,
            incA11y = incA11y,
            onDecrease = onDecrease,
            onIncrease = onIncrease,
        )
    }
}

@Composable
private fun DailyCapStepper(
    cap: Int,
    decA11y: String,
    incA11y: String,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Xs),
    ) {
        OutlinedButton(
            onClick = onDecrease,
            modifier = Modifier
                .sizeIn(minWidth = TaskBuddySpacing.TouchTargetMin, minHeight = TaskBuddySpacing.TouchTargetMin)
                .semantics { contentDescription = decA11y },
        ) { Text(stringResource(R.string.settings_decrement_symbol)) }
        Text(
            text = stringResource(R.string.settings_daily_cap_value, cap),
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = TaskBuddySpacing.Xs),
        )
        OutlinedButton(
            onClick = onIncrease,
            modifier = Modifier
                .sizeIn(minWidth = TaskBuddySpacing.TouchTargetMin, minHeight = TaskBuddySpacing.TouchTargetMin)
                .semantics { contentDescription = incA11y },
        ) { Text(stringResource(R.string.settings_increment_symbol)) }
    }
}

@Composable
internal fun BatteryHelpCard(onOpenBatterySettings: () -> Unit) {
    TaskBuddyCard(
        modifier = Modifier.fillMaxWidth(),
        colors = TaskBuddyCardDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Sm)) {
            Text(
                text = stringResource(R.string.settings_battery_help_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(R.string.settings_battery_help_body),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(
                onClick = onOpenBatterySettings,
                modifier = Modifier.sizeIn(minHeight = TaskBuddySpacing.TouchTargetMin),
            ) { Text(stringResource(R.string.settings_battery_help_action)) }
        }
    }
}

@Composable
internal fun SettingsSwitchRow(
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
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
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
