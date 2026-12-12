package io.github.aadhithianm.taskbuddy.feature.pet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.aadhithianm.taskbuddy.R
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddySpacing
import io.github.aadhithianm.taskbuddy.core.designsystem.components.TaskBuddyCard
import io.github.aadhithianm.taskbuddy.core.designsystem.components.TaskBuddyCardDefaults
import io.github.aadhithianm.taskbuddy.engine.PetAccessory

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PetAccessoriesCard(
    accessories: List<PetAccessory>,
    equippedAccessoryId: String?,
    onEquipAccessory: (String?) -> Unit,
) {
    if (accessories.isEmpty()) return
    TaskBuddyCard(
        modifier = Modifier.fillMaxWidth(),
        colors = TaskBuddyCardDefaults.colors(containerColor = MaterialTheme.colorScheme.surface),
        contentPadding = PaddingValues(TaskBuddySpacing.Lg),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Sm)) {
            Text(
                text = stringResource(R.string.pet_accessories_title),
                style = MaterialTheme.typography.titleMedium,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Sm),
                verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Xs),
            ) {
                FilterChip(
                    selected = equippedAccessoryId == null,
                    onClick = { onEquipAccessory(null) },
                    modifier = Modifier.sizeIn(minHeight = TaskBuddySpacing.TouchTargetMin),
                    label = { Text(stringResource(R.string.pet_accessory_none)) },
                )
                accessories.forEach { accessory ->
                    FilterChip(
                        selected = equippedAccessoryId == accessory.id,
                        onClick = { onEquipAccessory(accessory.id) },
                        modifier = Modifier.sizeIn(minHeight = TaskBuddySpacing.TouchTargetMin),
                        label = { Text(accessory.name) },
                    )
                }
            }
        }
    }
}

@Composable
internal fun PetOfTheDayCard(
    enabled: Boolean,
    onEnabledChange: (Boolean) -> Unit,
) {
    TaskBuddyCard(
        modifier = Modifier.fillMaxWidth(),
        colors = TaskBuddyCardDefaults.colors(containerColor = MaterialTheme.colorScheme.surface),
        contentPadding = PaddingValues(TaskBuddySpacing.Lg),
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
                Text(
                    text = stringResource(R.string.pet_of_the_day_title),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stringResource(R.string.pet_of_the_day_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = enabled,
                onCheckedChange = onEnabledChange,
                modifier = Modifier.sizeIn(
                    minWidth = TaskBuddySpacing.TouchTargetMin,
                    minHeight = TaskBuddySpacing.TouchTargetMin,
                ),
            )
        }
    }
}
