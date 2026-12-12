package io.github.aadhithianm.taskbuddy.feature.habits

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.aadhithianm.taskbuddy.R
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddyMotion
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddyRadius
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddySpacing
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddyThemeTokens
import io.github.aadhithianm.taskbuddy.core.designsystem.components.TaskBuddyCard
import io.github.aadhithianm.taskbuddy.core.designsystem.components.TaskBuddyCardDefaults

private val ProgressBarHeight = 10.dp

@Composable
internal fun WaterProgressCard(
    uiState: HabitTrackerUiState,
    actions: HabitTrackerActions,
) {
    val reduceMotion = TaskBuddyThemeTokens.reduceMotion
    val animatedFraction by animateFloatAsState(
        targetValue = uiState.progressFraction,
        animationSpec = tween(
            durationMillis = if (reduceMotion) TaskBuddyMotion.InstantMs else TaskBuddyMotion.EmphasizedMs,
            easing = TaskBuddyMotion.StandardEasing,
        ),
        label = "waterProgressFraction",
    )
    val statusText = if (uiState.remainingCount == 0) {
        stringResource(R.string.habits_water_goal_reached)
    } else {
        stringResource(R.string.habits_water_remaining, uiState.remainingCount, uiState.unit)
    }

    TaskBuddyCard(
        modifier = Modifier.fillMaxWidth(),
        colors = TaskBuddyCardDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Md)) {
            WaterProgressHeader(uiState = uiState)
            WaterProgressBar(uiState = uiState, animatedFraction = animatedFraction)
            Text(
                text = statusText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            WaterLogControls(
                loggedToday = uiState.loggedToday,
                unit = uiState.unit,
                onDecrement = actions.onDecrementWater,
                onIncrement = actions.onIncrementWater,
            )
        }
    }
}

@Composable
private fun WaterProgressHeader(uiState: HabitTrackerUiState) {
    val progressText = stringResource(
        R.string.habits_water_progress,
        uiState.loggedToday,
        uiState.dailyGoal,
        uiState.unit,
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.habits_water_title),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = progressText,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun WaterProgressBar(
    uiState: HabitTrackerUiState,
    animatedFraction: Float,
) {
    val progressA11y = stringResource(
        R.string.a11y_habits_progress,
        uiState.loggedToday,
        uiState.dailyGoal,
        uiState.unit,
    )
    LinearProgressIndicator(
        progress = { animatedFraction },
        modifier = Modifier
            .fillMaxWidth()
            .height(ProgressBarHeight)
            .clip(RoundedCornerShape(TaskBuddyRadius.Small))
            .semantics { contentDescription = progressA11y },
        color = MaterialTheme.colorScheme.primary,
        trackColor = MaterialTheme.colorScheme.surface,
        strokeCap = StrokeCap.Round,
    )
}

@Composable
private fun WaterLogControls(
    loggedToday: Int,
    unit: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
) {
    val decA11y = stringResource(R.string.a11y_habits_decrement, unit)
    val incA11y = stringResource(R.string.a11y_habits_increment, unit)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Md),
    ) {
        OutlinedButton(
            onClick = onDecrement,
            enabled = loggedToday > 0,
            modifier = Modifier
                .weight(1f)
                .sizeIn(minHeight = TaskBuddySpacing.TouchTargetMin)
                .semantics { contentDescription = decA11y },
        ) {
            Text(
                text = stringResource(R.string.habits_decrement_symbol),
                style = MaterialTheme.typography.titleLarge,
            )
        }
        Button(
            onClick = onIncrement,
            modifier = Modifier
                .weight(1f)
                .sizeIn(minHeight = TaskBuddySpacing.TouchTargetMin)
                .semantics { contentDescription = incA11y },
        ) {
            Text(
                text = stringResource(R.string.habits_increment_symbol),
                style = MaterialTheme.typography.titleLarge,
            )
        }
    }
}
