package io.github.aadhithianm.taskbuddy.feature.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.pluralStringResource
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
import io.github.aadhithianm.taskbuddy.feature.pet.PetHost
import io.github.aadhithianm.taskbuddy.feature.pet.PetHostState
import io.github.aadhithianm.taskbuddy.feature.pet.SpeechBubble
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val CardBorderWidth = 1.dp
private val ProgressBarHeight = 8.dp
private val PetStageSize = 72.dp
private val StreakIconSize = 18.dp

@Immutable
internal data class HomePetStageCallbacks(
    val onPetTap: () -> Unit,
    val onPetLongPress: () -> Unit,
    val onStreakClick: () -> Unit = {},
    val onRewardsClick: () -> Unit = {},
)

@Composable
internal fun HomePetStageCard(
    uiState: HomeUiState,
    callbacks: HomePetStageCallbacks,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(TaskBuddyRadius.Large),
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(CardBorderWidth, MaterialTheme.colorScheme.outline),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(TaskBuddySpacing.Lg),
            verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Md),
        ) {
            HomeGreetingHeader(
                uiState = uiState,
                onStreakClick = callbacks.onStreakClick,
                onRewardsClick = callbacks.onRewardsClick,
            )
            HomePetBubbleRow(
                uiState = uiState,
                onPetTap = callbacks.onPetTap,
                onPetLongPress = callbacks.onPetLongPress,
            )
            if (uiState.progress.totalCount > 0) {
                HomeProgressBar(progress = uiState.progress)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HomeGreetingHeader(
    uiState: HomeUiState,
    onStreakClick: () -> Unit,
    onRewardsClick: () -> Unit,
) {
    val greeting = when (uiState.greetingPeriod) {
        HomeGreetingPeriod.MORNING -> stringResource(R.string.home_greeting_morning)
        HomeGreetingPeriod.AFTERNOON -> stringResource(R.string.home_greeting_afternoon)
        HomeGreetingPeriod.EVENING -> stringResource(R.string.home_greeting_evening)
    }
    val dateLabel = remember(uiState.today) {
        if (uiState.today == LocalDate.MIN) {
            ""
        } else {
            uiState.today.format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault()))
        }
    }

    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Sm),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Xs)) {
            Text(
                text = greeting,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() },
            )
            if (dateLabel.isNotEmpty()) {
                Text(
                    text = dateLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            XpChip(level = uiState.level, totalXp = uiState.totalXp, onClick = onRewardsClick)
            StreakChip(streakDays = uiState.streakDays, onClick = onStreakClick)
        }
    }
}

@Composable
private fun XpChip(
    level: Int,
    totalXp: Int,
    onClick: () -> Unit,
) {
    val label = stringResource(R.string.home_xp_chip_format, level, totalXp)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(TaskBuddyRadius.Small),
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier
            .sizeIn(minHeight = TaskBuddySpacing.TouchTargetMin)
            .semantics { contentDescription = label },
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(
                horizontal = TaskBuddySpacing.Md,
                vertical = TaskBuddySpacing.Sm,
            ),
        )
    }
}

@Composable
private fun HomePetBubbleRow(
    uiState: HomeUiState,
    onPetTap: () -> Unit,
    onPetLongPress: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Md),
    ) {
        PetHost(
            state = PetHostState(
                petName = uiState.petName,
                species = uiState.petSpecies,
                emotion = uiState.petEmotion,
                rivAssetPath = uiState.petRivAssetPath,
                reactionSignal = uiState.petReactionSignal,
                isTalking = !uiState.petBubbleMessage.isNullOrBlank(),
            ),
            size = PetStageSize,
            onTap = onPetTap,
            onLongPress = onPetLongPress,
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Xs),
        ) {
            SpeechBubble(
                message = uiState.petBubbleMessage,
                petName = uiState.petName,
                modifier = Modifier.fillMaxWidth(),
            )
            if (uiState.petBubbleMessage.isNullOrBlank()) {
                TaskBuddyCard(
                    modifier = Modifier.fillMaxWidth(),
                    colors = TaskBuddyCardDefaults.colors(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ),
                    contentPadding = PaddingValues(TaskBuddySpacing.Md),
                ) {
                    Text(
                        text = uiState.petName,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = petPromptText(uiState.petPrompt),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun StreakChip(
    streakDays: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extendedColors = TaskBuddyThemeTokens.colors
    val streakText = pluralStringResource(R.plurals.home_streak_days, streakDays, streakDays)
    val a11yText = stringResource(R.string.a11y_home_streak_chip, streakText)

    Surface(
        onClick = onClick,
        modifier = modifier
            .sizeIn(minHeight = TaskBuddySpacing.TouchTargetMin)
            .semantics(mergeDescendants = true) { contentDescription = a11yText },
        shape = RoundedCornerShape(TaskBuddyRadius.Small),
        color = extendedColors.accentContainer,
        contentColor = extendedColors.onAccentContainer,
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = TaskBuddySpacing.Md,
                vertical = TaskBuddySpacing.Sm,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Xs),
        ) {
            Icon(
                imageVector = Icons.Default.Star,
                contentDescription = null,
                modifier = Modifier.size(StreakIconSize),
            )
            Text(
                text = streakText,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun HomeProgressBar(
    progress: HomeProgress,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = TaskBuddyThemeTokens.reduceMotion
    val animatedFraction by animateFloatAsState(
        targetValue = progress.fraction,
        animationSpec = tween(
            durationMillis = if (reduceMotion) TaskBuddyMotion.InstantMs else TaskBuddyMotion.EmphasizedMs,
            easing = TaskBuddyMotion.StandardEasing,
        ),
        label = "homeProgressFraction",
    )
    val summaryText = stringResource(
        R.string.home_progress_summary,
        progress.completedCount,
        progress.totalCount,
    )
    val a11ySummary = stringResource(
        R.string.a11y_home_progress,
        progress.completedCount,
        progress.totalCount,
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { contentDescription = a11ySummary },
        verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Xs),
    ) {
        Text(
            text = summaryText,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LinearProgressIndicator(
            progress = { animatedFraction },
            modifier = Modifier
                .fillMaxWidth()
                .height(ProgressBarHeight)
                .clip(RoundedCornerShape(TaskBuddyRadius.Small)),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surface,
            strokeCap = StrokeCap.Round,
        )
    }
}

@Composable
private fun petPromptText(prompt: HomePetPrompt): String = when (prompt) {
    HomePetPrompt.Empty -> stringResource(R.string.home_pet_prompt_empty)
    HomePetPrompt.AllDone -> stringResource(R.string.home_pet_prompt_all_done)
    is HomePetPrompt.PriorityRemaining -> pluralStringResource(
        R.plurals.home_pet_prompt_priority,
        prompt.count,
        prompt.count,
    )
    is HomePetPrompt.TasksRemaining -> pluralStringResource(
        R.plurals.home_pet_prompt_remaining,
        prompt.count,
        prompt.count,
    )
}
