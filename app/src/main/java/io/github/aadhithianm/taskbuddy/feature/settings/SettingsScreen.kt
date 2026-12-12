package io.github.aadhithianm.taskbuddy.feature.settings

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.aadhithianm.taskbuddy.R
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddyRadius
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddySpacing
import io.github.aadhithianm.taskbuddy.core.designsystem.components.TaskBuddyCard
import io.github.aadhithianm.taskbuddy.core.designsystem.components.TaskBuddyTimePickerDialog
import io.github.aadhithianm.taskbuddy.data.repository.StreakMode
import io.github.aadhithianm.taskbuddy.notify.NotificationPermissionHelper
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle

private val ModeBorderWidth = 1.dp

internal enum class QuietHoursTarget {
    START,
    END,
}

@Immutable
data class SettingsActions(
    val onSelectStreakMode: (StreakMode) -> Unit,
    val onSelectRestWeekday: (DayOfWeek) -> Unit,
    val onSetRemindersEnabled: (Boolean) -> Unit,
    val onDecreaseCap: () -> Unit,
    val onIncreaseCap: () -> Unit,
    val onSetQuietHours: (LocalTime, LocalTime) -> Unit,
    val onSetQuietPet: (Boolean) -> Unit,
    val onSetReduceMotion: (Boolean) -> Unit,
    val onRequestNotificationPermission: () -> Unit = {},
    val onOpenBatterySettings: () -> Unit = {},
    val onOpenThemes: () -> Unit = {},
    val onOpenRewards: () -> Unit = {},
    val onOpenStats: () -> Unit = {},
    val onOpenFocus: () -> Unit = {},
    val onOpenTimetable: () -> Unit = {},
    val onExportBackup: () -> Unit = {},
    val onImportBackup: () -> Unit = {},
    val onConfirmImport: () -> Unit = {},
    val onDismissImportPreview: () -> Unit = {},
    val onDismissBackupMessage: () -> Unit = {},
)

@Composable
fun SettingsRoute(
    viewModel: SettingsViewModel,
    navCallbacks: SettingsNavCallbacks = SettingsNavCallbacks(),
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
    val (exportLauncher, importLauncher) = rememberSettingsBackupLaunchers(
        context = context,
        buildJson = viewModel.buildExportJson,
        onEvent = viewModel::onBackupEvent,
    )

    LaunchedEffect(uiState.pendingPermissionPrompt) {
        if (!uiState.pendingPermissionPrompt) return@LaunchedEffect
        viewModel.consumePermissionPrompt()
        val shouldPrompt = NotificationPermissionHelper.shouldShowContextualPrompt(
            context = context,
            remindersEnabled = uiState.remindersEnabled,
            hasCreatedReminder = true,
        )
        if (shouldPrompt) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            hasPermission = NotificationPermissionHelper.hasNotificationPermission(context)
        }
    }

    val actions = rememberSettingsActions(
        viewModel = viewModel,
        navCallbacks = navCallbacks,
        onRequestNotificationPermission = {
            if (NotificationPermissionHelper.isPermissionRequired()) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        },
        onExportBackup = { exportLauncher.launch("taskbuddy-backup-${LocalDate.now()}.json") },
        onImportBackup = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
    )

    SettingsScreen(uiState = uiState, hasNotificationPermission = hasPermission, actions = actions, modifier = modifier)
}

@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    hasNotificationPermission: Boolean,
    actions: SettingsActions,
    modifier: Modifier = Modifier,
) {
    var activeTimePicker by remember { mutableStateOf<QuietHoursTarget?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        SettingsSectionsList(
            uiState = uiState,
            hasNotificationPermission = hasNotificationPermission,
            actions = actions,
            onPickTime = { activeTimePicker = it },
            modifier = Modifier.padding(innerPadding),
        )
    }

    SettingsQuietHoursDialog(
        target = activeTimePicker,
        uiState = uiState,
        onDismiss = { activeTimePicker = null },
        onConfirm = { picked ->
            val current = activeTimePicker
            activeTimePicker = null
            if (current == QuietHoursTarget.START) {
                actions.onSetQuietHours(picked, uiState.quietHoursEnd)
            } else if (current == QuietHoursTarget.END) {
                actions.onSetQuietHours(uiState.quietHoursStart, picked)
            }
        },
    )

    uiState.backupPreview?.let { preview ->
        BackupPreviewDialog(
            preview = preview,
            isBusy = uiState.isBackupBusy,
            onConfirm = actions.onConfirmImport,
            onDismiss = actions.onDismissImportPreview,
        )
    }
}

@Composable
private fun SettingsSectionsList(
    uiState: SettingsUiState,
    hasNotificationPermission: Boolean,
    actions: SettingsActions,
    onPickTime: (QuietHoursTarget) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(TaskBuddySpacing.Lg),
        verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Lg),
    ) {
        item(key = "settings_header") {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.semantics { heading() },
            )
        }
        item(key = "settings_themes_section") { ThemesSettingsSection(onOpenThemes = actions.onOpenThemes) }
        item(key = "settings_rewards_section") {
            SettingsNavSection(
                stringResource(R.string.settings_rewards_title),
                stringResource(R.string.settings_rewards_subtitle),
                actions.onOpenRewards,
            )
        }
        item(key = "settings_stats_section") {
            SettingsNavSection(
                stringResource(R.string.settings_stats_title),
                stringResource(R.string.settings_stats_subtitle),
                actions.onOpenStats,
            )
        }
        item(key = "settings_focus_section") {
            SettingsNavSection(
                stringResource(R.string.settings_focus_title),
                stringResource(R.string.settings_focus_subtitle),
                actions.onOpenFocus,
            )
        }
        item(key = "settings_timetable_section") {
            SettingsNavSection(
                stringResource(R.string.settings_timetable_title),
                stringResource(R.string.settings_timetable_subtitle),
                actions.onOpenTimetable,
            )
        }
        item(key = "settings_streak_section") { StreakSettingsSection(uiState = uiState, actions = actions) }
        item(key = "settings_notifications_section") {
            NotificationsSettingsSection(uiState, hasNotificationPermission, actions, onPickTime)
        }
        item(key = "settings_battery_help") { BatteryHelpCard(onOpenBatterySettings = actions.onOpenBatterySettings) }
        item(key = "settings_pet_a11y_section") { PetAndMotionSection(uiState = uiState, actions = actions) }
        item(key = "settings_backup_section") { BackupSettingsSection(uiState = uiState, actions = actions) }
        item(key = "settings_about_section") { AboutSettingsSection() }
    }
}

@Composable
private fun SettingsQuietHoursDialog(
    target: QuietHoursTarget?,
    uiState: SettingsUiState,
    onDismiss: () -> Unit,
    onConfirm: (LocalTime) -> Unit,
) {
    if (target == null) return
    val initialTime = if (target == QuietHoursTarget.START) {
        uiState.quietHoursStart
    } else {
        uiState.quietHoursEnd
    }
    TaskBuddyTimePickerDialog(
        initialTime = initialTime,
        confirmLabel = stringResource(R.string.settings_time_confirm),
        dismissLabel = stringResource(R.string.settings_time_cancel),
        onDismiss = onDismiss,
        onConfirm = onConfirm,
    )
}

@Composable
private fun ThemesSettingsSection(onOpenThemes: () -> Unit) {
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
                    text = stringResource(R.string.settings_themes_section),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(R.string.settings_themes_title),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = stringResource(R.string.settings_themes_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Button(
                onClick = onOpenThemes,
                modifier = Modifier.sizeIn(minHeight = TaskBuddySpacing.TouchTargetMin),
            ) {
                Text(text = stringResource(R.string.settings_themes_action))
            }
        }
    }
}

@Composable
private fun StreakSettingsSection(
    uiState: SettingsUiState,
    actions: SettingsActions,
) {
    TaskBuddyCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Md)) {
            Text(
                text = stringResource(R.string.settings_streak_section),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = stringResource(R.string.settings_streak_mode_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            StreakMode.entries.forEach { mode ->
                StreakModeOptionRow(
                    mode = mode,
                    isSelected = uiState.streakMode == mode,
                    onClick = { actions.onSelectStreakMode(mode) },
                )
            }
            if (uiState.streakMode == StreakMode.REST_DAY) {
                RestWeekdayPicker(
                    selectedWeekday = uiState.pendingRestWeekday ?: uiState.restWeekday,
                    pendingWeekday = uiState.pendingRestWeekday,
                    pendingEffectiveDate = uiState.pendingRestWeekdayEffectiveDate,
                    onSelectWeekday = actions.onSelectRestWeekday,
                )
            }
        }
    }
}

@Composable
private fun StreakModeOptionRow(
    mode: StreakMode,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val (titleRes, descRes) = modeTextResources(mode)
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .sizeIn(minHeight = TaskBuddySpacing.TouchTargetMin)
            .semantics(mergeDescendants = true) { selected = isSelected },
        shape = RoundedCornerShape(TaskBuddyRadius.Small),
        color = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
        border = if (isSelected) {
            BorderStroke(ModeBorderWidth, MaterialTheme.colorScheme.primary)
        } else {
            null
        },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(TaskBuddySpacing.Md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Sm),
        ) {
            RadioButton(selected = isSelected, onClick = null)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Xs),
            ) {
                Text(text = stringResource(titleRes), style = MaterialTheme.typography.titleSmall)
                Text(
                    text = stringResource(descRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RestWeekdayPicker(
    selectedWeekday: DayOfWeek,
    pendingWeekday: DayOfWeek?,
    pendingEffectiveDate: LocalDate?,
    onSelectWeekday: (DayOfWeek) -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0]
    val dateFormatter = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM) }

    Column(verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Sm)) {
        Text(
            text = stringResource(R.string.settings_rest_weekday_label),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Xs),
            verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Xs),
        ) {
            DayOfWeek.entries.forEach { day ->
                FilterChip(
                    selected = selectedWeekday == day,
                    onClick = { onSelectWeekday(day) },
                    modifier = Modifier.sizeIn(minHeight = TaskBuddySpacing.TouchTargetMin),
                    shape = RoundedCornerShape(TaskBuddyRadius.Small),
                    label = { Text(day.getDisplayName(TextStyle.SHORT, locale), maxLines = 1) },
                )
            }
        }
        if (pendingWeekday != null && pendingEffectiveDate != null) {
            Text(
                text = stringResource(
                    R.string.settings_rest_pending_note,
                    pendingWeekday.getDisplayName(TextStyle.FULL, locale),
                    pendingEffectiveDate.format(dateFormatter),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun PetAndMotionSection(
    uiState: SettingsUiState,
    actions: SettingsActions,
) {
    TaskBuddyCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Md)) {
            Text(
                text = stringResource(R.string.settings_pet_a11y_section),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
            SettingsSwitchRow(
                title = stringResource(R.string.settings_quiet_pet_title),
                subtitle = stringResource(R.string.settings_quiet_pet_subtitle),
                checked = uiState.quietPet,
                onCheckedChange = actions.onSetQuietPet,
            )
            SettingsSwitchRow(
                title = stringResource(R.string.settings_reduce_motion_title),
                subtitle = stringResource(R.string.settings_reduce_motion_subtitle),
                checked = uiState.reduceMotion,
                onCheckedChange = actions.onSetReduceMotion,
            )
        }
    }
}

@StringRes
private fun modeTextResources(mode: StreakMode): Pair<Int, Int> = when (mode) {
    StreakMode.STRICT -> R.string.settings_streak_strict_title to R.string.settings_streak_strict_desc
    StreakMode.GENTLE -> R.string.settings_streak_gentle_title to R.string.settings_streak_gentle_desc
    StreakMode.REST_DAY -> R.string.settings_streak_rest_title to R.string.settings_streak_rest_desc
}
