package io.github.aadhithianm.taskbuddy.feature.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.aadhithianm.taskbuddy.BuildConfig
import io.github.aadhithianm.taskbuddy.R
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddyRadius
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddySpacing
import io.github.aadhithianm.taskbuddy.core.designsystem.components.TaskBuddyCard
import io.github.aadhithianm.taskbuddy.data.backup.BackupPreview
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
internal fun rememberSettingsBackupLaunchers(
    context: Context,
    buildJson: suspend () -> String,
    onEvent: (SettingsBackupEvent) -> Unit,
): Pair<ActivityResultLauncher<String>, ActivityResultLauncher<Array<String>>> {
    val coroutineScope = rememberCoroutineScope()
    val openFailedMessage = stringResource(R.string.settings_backup_open_failed)
    val writeFailedMessage = stringResource(R.string.settings_backup_write_failed)
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                exportBackupToUri(context, uri, buildJson, writeFailedMessage, onEvent)
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            val stream = context.contentResolver.openInputStream(uri)
            if (stream == null) {
                onEvent(SettingsBackupEvent.ReportError(openFailedMessage))
            } else {
                onEvent(SettingsBackupEvent.InspectStream(stream))
            }
        }
    }
    return remember(exportLauncher, importLauncher) { exportLauncher to importLauncher }
}

internal fun openBatterySettings(context: Context) {
    val batteryIntent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
    val fallbackIntent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.fromParts("package", context.packageName, null)
    }
    val target = if (batteryIntent.resolveActivity(context.packageManager) != null) {
        batteryIntent
    } else {
        fallbackIntent
    }
    context.startActivity(target)
}

internal suspend fun exportBackupToUri(
    context: Context,
    uri: Uri,
    buildJson: suspend () -> String,
    writeFailedMessage: String,
    onEvent: (SettingsBackupEvent) -> Unit,
) {
    runCatching {
        val json = buildJson()
        withContext(Dispatchers.IO) {
            val stream = context.contentResolver.openOutputStream(uri)
                ?: throw IOException(writeFailedMessage)
            stream.use { output -> output.write(json.toByteArray(Charsets.UTF_8)) }
        }
    }.onSuccess {
        onEvent(SettingsBackupEvent.ReportExportSuccess)
    }.onFailure { error ->
        onEvent(SettingsBackupEvent.ReportError(error.message ?: writeFailedMessage))
    }
}

@Composable
internal fun BackupSettingsSection(
    uiState: SettingsUiState,
    actions: SettingsActions,
) {
    TaskBuddyCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Md)) {
            Text(
                text = stringResource(R.string.settings_backup_section),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = stringResource(R.string.settings_backup_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Sm),
            ) {
                Button(
                    onClick = actions.onExportBackup,
                    enabled = !uiState.isBackupBusy,
                    modifier = Modifier
                        .weight(1f)
                        .sizeIn(minHeight = TaskBuddySpacing.TouchTargetMin),
                ) {
                    Text(text = stringResource(R.string.settings_backup_export))
                }
                OutlinedButton(
                    onClick = actions.onImportBackup,
                    enabled = !uiState.isBackupBusy,
                    modifier = Modifier
                        .weight(1f)
                        .sizeIn(minHeight = TaskBuddySpacing.TouchTargetMin),
                ) {
                    Text(text = stringResource(R.string.settings_backup_import))
                }
            }
            uiState.backupMessage?.let { status ->
                BackupStatusBanner(status = status, onDismiss = actions.onDismissBackupMessage)
            }
        }
    }
}

@Composable
private fun BackupStatusBanner(
    status: BackupStatusMessage,
    onDismiss: () -> Unit,
) {
    val messageText = when (status) {
        BackupStatusMessage.ExportSuccess -> stringResource(R.string.settings_backup_export_success)
        BackupStatusMessage.ImportSuccess -> stringResource(R.string.settings_backup_import_success)
        is BackupStatusMessage.Error -> stringResource(R.string.settings_backup_error, status.detail)
    }
    val isError = status is BackupStatusMessage.Error
    Surface(
        shape = RoundedCornerShape(TaskBuddyRadius.Small),
        color = if (isError) {
            MaterialTheme.colorScheme.errorContainer
        } else {
            MaterialTheme.colorScheme.primaryContainer
        },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = TaskBuddySpacing.Md, vertical = TaskBuddySpacing.Sm),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = messageText,
                style = MaterialTheme.typography.bodySmall,
                color = if (isError) {
                    MaterialTheme.colorScheme.onErrorContainer
                } else {
                    MaterialTheme.colorScheme.onPrimaryContainer
                },
                modifier = Modifier
                    .weight(1f)
                    .padding(end = TaskBuddySpacing.Sm),
            )
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.sizeIn(minHeight = TaskBuddySpacing.TouchTargetMin),
            ) {
                Text(text = stringResource(R.string.settings_backup_dismiss))
            }
        }
    }
}

@Composable
internal fun BackupPreviewDialog(
    preview: BackupPreview,
    isBusy: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val formatter = remember {
        DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
            .withZone(ZoneId.systemDefault())
    }
    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = { Text(text = stringResource(R.string.settings_backup_preview_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Sm)) {
                Text(
                    text = stringResource(
                        R.string.settings_backup_preview_exported_at,
                        formatter.format(preview.exportedAt),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(
                        R.string.settings_backup_preview_counts,
                        preview.categoryCount,
                        preview.taskCount,
                        preview.habitCount,
                        preview.dayRecordCount,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = stringResource(R.string.settings_backup_preview_warning),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = !isBusy,
                modifier = Modifier.sizeIn(minHeight = TaskBuddySpacing.TouchTargetMin),
            ) {
                Text(text = stringResource(R.string.settings_backup_preview_confirm))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isBusy,
                modifier = Modifier.sizeIn(minHeight = TaskBuddySpacing.TouchTargetMin),
            ) {
                Text(text = stringResource(R.string.settings_backup_preview_cancel))
            }
        },
    )
}

@Composable
internal fun AboutSettingsSection() {
    TaskBuddyCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Sm)) {
            Text(
                text = stringResource(R.string.settings_about_section),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = stringResource(R.string.settings_about_version, BuildConfig.VERSION_NAME),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.settings_about_privacy),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
