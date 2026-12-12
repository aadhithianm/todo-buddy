package io.github.aadhithianm.taskbuddy.feature.rewards

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.aadhithianm.taskbuddy.R
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddyRadius
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddySpacing
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddyThemeTokens
import io.github.aadhithianm.taskbuddy.core.designsystem.components.TaskBuddyCard
import io.github.aadhithianm.taskbuddy.engine.AccessoryUnlock

@Composable
fun RewardsRoute(
    viewModel: RewardsViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    RewardsScreen(
        uiState = uiState,
        onToggleEquip = viewModel::toggleEquipAccessory,
        onBack = onBack,
        modifier = modifier,
    )
}

@Composable
fun RewardsScreen(
    uiState: RewardsUiState,
    onToggleEquip: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { RewardsTopBar(onBack = onBack) },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(TaskBuddySpacing.Lg),
            verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Md),
        ) {
            item(key = "level_card") { LevelProgressCard(uiState = uiState) }
            item(key = "accessories_header") {
                SectionHeader(text = stringResource(R.string.rewards_accessories_section))
            }
            items(items = uiState.accessories, key = { "acc_${it.accessory.id}" }) { item ->
                AccessoryRowCard(item = item, onToggleEquip = { onToggleEquip(item.accessory.id) })
            }
            item(key = "achievements_header") {
                SectionHeader(text = stringResource(R.string.rewards_achievements_section))
            }
            items(items = uiState.achievements, key = { "ach_${it.achievement.id}" }) { item ->
                AchievementRowCard(item = item)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RewardsTopBar(onBack: () -> Unit) {
    TopAppBar(
        title = { Text(text = stringResource(R.string.rewards_title)) },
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
private fun SectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier
            .padding(top = TaskBuddySpacing.Sm)
            .semantics { heading() },
    )
}

@Composable
private fun LevelProgressCard(uiState: RewardsUiState) {
    val progress = uiState.levelProgress
    TaskBuddyCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(TaskBuddySpacing.Lg),
            verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Sm),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.rewards_level_format, progress.level),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = stringResource(R.string.rewards_total_xp_format, progress.totalXp),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            LinearProgressIndicator(
                progress = { progress.progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(TaskBuddySpacing.Sm)
                    .clip(RoundedCornerShape(TaskBuddyRadius.Small)),
            )
            Text(
                text = stringResource(
                    R.string.rewards_xp_progress_format,
                    progress.xpIntoLevel,
                    progress.xpForNextLevel,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AccessoryRowCard(
    item: AccessoryItem,
    onToggleEquip: () -> Unit,
) {
    val subtitle = accessorySubtitle(item)
    TaskBuddyCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(TaskBuddySpacing.Md),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Xs),
            ) {
                Text(
                    text = item.accessory.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.padding(horizontal = TaskBuddySpacing.Sm))
            AccessoryActionControl(item = item, onToggleEquip = onToggleEquip)
        }
    }
}

@Composable
private fun accessorySubtitle(item: AccessoryItem): String = when {
    item.equipped -> stringResource(R.string.pet_accessory_equipped)
    item.unlocked -> stringResource(R.string.rewards_unlocked_label)
    else -> when (val req = item.accessory.unlockRequirement) {
        is AccessoryUnlock.Level -> stringResource(R.string.rewards_unlock_level_format, req.minLevel)
        is AccessoryUnlock.Achievement -> stringResource(
            R.string.rewards_unlock_achievement_format,
            item.unlockHintTitle ?: req.achievementId,
        )
    }
}

@Composable
private fun AccessoryActionControl(
    item: AccessoryItem,
    onToggleEquip: () -> Unit,
) {
    when {
        !item.unlocked -> Surface(
            shape = RoundedCornerShape(TaskBuddyRadius.Small),
            color = MaterialTheme.colorScheme.surfaceVariant,
        ) {
            Text(
                text = stringResource(R.string.pet_accessory_locked),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = TaskBuddySpacing.Md, vertical = TaskBuddySpacing.Sm),
            )
        }
        item.equipped -> OutlinedButton(
            onClick = onToggleEquip,
            modifier = Modifier.sizeIn(minHeight = TaskBuddySpacing.TouchTargetMin),
        ) { Text(text = stringResource(R.string.rewards_unequip)) }
        else -> Button(
            onClick = onToggleEquip,
            modifier = Modifier.sizeIn(minHeight = TaskBuddySpacing.TouchTargetMin),
        ) { Text(text = stringResource(R.string.rewards_equip)) }
    }
}

@Composable
private fun AchievementRowCard(item: AchievementItem) {
    val colors = TaskBuddyThemeTokens.colors
    TaskBuddyCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(TaskBuddySpacing.Md),
            horizontalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (item.unlocked) Icons.Rounded.CheckCircle else Icons.Rounded.Star,
                contentDescription = if (item.unlocked) {
                    stringResource(R.string.rewards_unlocked_label)
                } else {
                    stringResource(R.string.pet_accessory_locked)
                },
                tint = if (item.unlocked) colors.success else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Xs),
            ) {
                Text(
                    text = item.achievement.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = item.achievement.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = stringResource(R.string.rewards_xp_bonus_format, item.achievement.xpBonus),
                style = MaterialTheme.typography.labelMedium,
                color = if (item.unlocked) colors.success else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
