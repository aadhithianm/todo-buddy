package io.github.aadhithianm.taskbuddy.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.aadhithianm.taskbuddy.R
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddySpacing
import io.github.aadhithianm.taskbuddy.core.designsystem.components.TaskBuddyCard

@Composable
internal fun rememberSettingsActions(
    viewModel: SettingsViewModel,
    navCallbacks: SettingsNavCallbacks,
    onRequestNotificationPermission: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
): SettingsActions {
    val context = LocalContext.current
    return remember(
        viewModel,
        context,
        navCallbacks,
        onRequestNotificationPermission,
        onExportBackup,
        onImportBackup,
    ) {
        SettingsActions(
            onSelectStreakMode = viewModel::setStreakMode,
            onSelectRestWeekday = viewModel::selectRestWeekday,
            onSetRemindersEnabled = viewModel::setRemindersEnabled,
            onDecreaseCap = { viewModel.adjustDailyNotificationCap(-1) },
            onIncreaseCap = { viewModel.adjustDailyNotificationCap(1) },
            onSetQuietHours = viewModel::setQuietHours,
            onSetQuietPet = viewModel::setQuietPet,
            onSetReduceMotion = viewModel::setReduceMotion,
            onRequestNotificationPermission = onRequestNotificationPermission,
            onOpenBatterySettings = { openBatterySettings(context) },
            onOpenThemes = navCallbacks.onOpenThemes,
            onOpenRewards = navCallbacks.onOpenRewards,
            onOpenStats = navCallbacks.onOpenStats,
            onOpenFocus = navCallbacks.onOpenFocus,
            onOpenTimetable = navCallbacks.onOpenTimetable,
            onExportBackup = onExportBackup,
            onImportBackup = onImportBackup,
            onConfirmImport = { viewModel.onBackupEvent(SettingsBackupEvent.ConfirmImport) },
            onDismissImportPreview = { viewModel.onBackupEvent(SettingsBackupEvent.DismissPreview) },
            onDismissBackupMessage = { viewModel.onBackupEvent(SettingsBackupEvent.DismissMessage) },
        )
    }
}

@Composable
internal fun SettingsNavSection(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    TaskBuddyCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = TaskBuddySpacing.Md),
                verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Xs),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Button(
                onClick = onClick,
                modifier = Modifier.sizeIn(minHeight = TaskBuddySpacing.TouchTargetMin),
            ) {
                Text(text = stringResource(R.string.settings_themes_action))
            }
        }
    }
}
