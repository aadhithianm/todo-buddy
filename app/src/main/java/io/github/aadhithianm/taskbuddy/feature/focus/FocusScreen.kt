package io.github.aadhithianm.taskbuddy.feature.focus

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.aadhithianm.taskbuddy.R
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddyRadius
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddySpacing
import io.github.aadhithianm.taskbuddy.core.designsystem.components.TaskBuddyCard
import io.github.aadhithianm.taskbuddy.engine.PomodoroPhase
import io.github.aadhithianm.taskbuddy.feature.pet.PetHost
import io.github.aadhithianm.taskbuddy.feature.pet.PetHostState
import io.github.aadhithianm.taskbuddy.feature.pet.SpeechBubble

private val FocusPetSize = 128.dp
private const val SECONDS_PER_MINUTE = 60

@Immutable
data class FocusActions(
    val onStart: () -> Unit,
    val onPause: () -> Unit,
    val onResume: () -> Unit,
    val onReset: () -> Unit,
    val onSkipBreak: () -> Unit,
    val onSelectTask: (Long?) -> Unit,
    val onBack: () -> Unit,
)

@Composable
fun FocusRoute(
    viewModel: FocusViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val actions = remember(viewModel, onBack) {
        FocusActions(
            onStart = viewModel::startFocus,
            onPause = viewModel::pause,
            onResume = viewModel::resume,
            onReset = viewModel::reset,
            onSkipBreak = viewModel::skipBreak,
            onSelectTask = viewModel::selectTask,
            onBack = onBack,
        )
    }
    FocusScreen(uiState = uiState, actions = actions, modifier = modifier)
}

@Composable
fun FocusScreen(
    uiState: FocusUiState,
    actions: FocusActions,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { FocusTopBar(onBack = actions.onBack) },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(TaskBuddySpacing.Lg),
            verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Md),
        ) {
            item(key = "pet_timer") {
                FocusTimerCard(uiState = uiState, actions = actions)
            }
            if (uiState.pendingTasks.isNotEmpty()) {
                item(key = "task_picker") {
                    FocusTaskPickerCard(uiState = uiState, onSelectTask = actions.onSelectTask)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FocusTopBar(onBack: () -> Unit) {
    TopAppBar(
        title = { Text(text = stringResource(R.string.focus_title)) },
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
private fun FocusTimerCard(
    uiState: FocusUiState,
    actions: FocusActions,
) {
    val timer = uiState.pomodoro
    val minutes = timer.remainingSeconds / SECONDS_PER_MINUTE
    val seconds = timer.remainingSeconds % SECONDS_PER_MINUTE
    val formatted = String.format(LocalLocale.current.platformLocale, "%02d:%02d", minutes, seconds)
    val phaseLabel = when {
        timer.phase == PomodoroPhase.IDLE -> stringResource(R.string.focus_phase_idle)
        !timer.isRunning -> stringResource(R.string.focus_phase_paused)
        timer.phase == PomodoroPhase.FOCUS -> stringResource(R.string.focus_phase_focus)
        timer.phase == PomodoroPhase.SHORT_BREAK -> stringResource(R.string.focus_phase_short_break)
        else -> stringResource(R.string.focus_phase_long_break)
    }
    val bubble = when (timer.phase) {
        PomodoroPhase.FOCUS -> if (timer.isRunning) stringResource(R.string.focus_pet_cheering) else null
        PomodoroPhase.SHORT_BREAK, PomodoroPhase.LONG_BREAK -> stringResource(R.string.focus_pet_break)
        PomodoroPhase.IDLE -> null
    }

    TaskBuddyCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Md),
        ) {
            SpeechBubble(message = bubble, petName = uiState.petName)
            PetHost(
                state = PetHostState(
                    petName = uiState.petName,
                    species = uiState.petSpecies,
                    emotion = timer.petEmotion(),
                    rivAssetPath = uiState.petRivAssetPath,
                ),
                size = FocusPetSize,
            )
            Text(
                text = phaseLabel,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = formatted,
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            LinearProgressIndicator(
                progress = { timer.progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(TaskBuddySpacing.Sm)
                    .clip(RoundedCornerShape(TaskBuddyRadius.Small)),
            )
            Text(
                text = stringResource(R.string.focus_sessions_format, timer.completedFocusSessions),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FocusControlsRow(timer = timer, actions = actions)
        }
    }
}

@Composable
private fun FocusControlsRow(
    timer: io.github.aadhithianm.taskbuddy.engine.PomodoroState,
    actions: FocusActions,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when {
            timer.phase == PomodoroPhase.IDLE -> Button(
                onClick = actions.onStart,
                modifier = Modifier.sizeIn(minHeight = TaskBuddySpacing.TouchTargetMin),
            ) { Text(text = stringResource(R.string.focus_start)) }
            timer.isRunning -> OutlinedButton(
                onClick = actions.onPause,
                modifier = Modifier.sizeIn(minHeight = TaskBuddySpacing.TouchTargetMin),
            ) { Text(text = stringResource(R.string.focus_pause)) }
            else -> Button(
                onClick = actions.onResume,
                modifier = Modifier.sizeIn(minHeight = TaskBuddySpacing.TouchTargetMin),
            ) { Text(text = stringResource(R.string.focus_resume)) }
        }
        if (timer.phase == PomodoroPhase.SHORT_BREAK || timer.phase == PomodoroPhase.LONG_BREAK) {
            OutlinedButton(
                onClick = actions.onSkipBreak,
                modifier = Modifier.sizeIn(minHeight = TaskBuddySpacing.TouchTargetMin),
            ) { Text(text = stringResource(R.string.focus_skip_break)) }
        } else if (timer.phase != PomodoroPhase.IDLE) {
            OutlinedButton(
                onClick = actions.onReset,
                modifier = Modifier.sizeIn(minHeight = TaskBuddySpacing.TouchTargetMin),
            ) { Text(text = stringResource(R.string.focus_reset)) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FocusTaskPickerCard(
    uiState: FocusUiState,
    onSelectTask: (Long?) -> Unit,
) {
    TaskBuddyCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Sm)) {
            Text(
                text = stringResource(R.string.focus_select_task_label),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Sm),
                verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Xs),
            ) {
                FilterChip(
                    selected = uiState.selectedTaskId == null,
                    onClick = { onSelectTask(null) },
                    modifier = Modifier.sizeIn(minHeight = TaskBuddySpacing.TouchTargetMin),
                    label = { Text(stringResource(R.string.focus_no_task_selected)) },
                )
                uiState.pendingTasks.take(MAX_PICKER_TASKS).forEach { task ->
                    FilterChip(
                        selected = uiState.selectedTaskId == task.id,
                        onClick = { onSelectTask(task.id) },
                        modifier = Modifier.sizeIn(minHeight = TaskBuddySpacing.TouchTargetMin),
                        label = { Text(task.title) },
                    )
                }
            }
        }
    }
}

private const val MAX_PICKER_TASKS = 8
