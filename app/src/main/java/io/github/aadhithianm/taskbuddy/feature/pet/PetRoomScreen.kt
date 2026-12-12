package io.github.aadhithianm.taskbuddy.feature.pet

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.aadhithianm.taskbuddy.R
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddyRadius
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddySpacing
import io.github.aadhithianm.taskbuddy.core.designsystem.components.TaskBuddyCard
import io.github.aadhithianm.taskbuddy.core.designsystem.components.TaskBuddyCardDefaults
import io.github.aadhithianm.taskbuddy.engine.PetEmotion
import io.github.aadhithianm.taskbuddy.engine.PetPersonality
import io.github.aadhithianm.taskbuddy.engine.PetRosterEntry

private val StageCardBorderWidth = 1.dp
private val SelectedCardBorderWidth = 2.dp
private val StagePetSize = 160.dp
private val RosterPetSize = 76.dp
private val RosterPetTallSize = 92.dp

@Immutable
data class PetRoomActions(
    val onSelectPet: (String) -> Unit,
    val onRenamePet: (String) -> Unit,
    val onSetQuietPet: (Boolean) -> Unit,
    val onSetPetOfTheDay: (Boolean) -> Unit = {},
    val onEquipAccessory: (String?) -> Unit = {},
    val onPetTap: () -> Unit,
    val onPetLongPress: () -> Unit,
)

@Composable
fun PetRoomRoute(
    viewModel: PetRoomViewModel,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val actions = remember(viewModel) {
        PetRoomActions(
            onSelectPet = viewModel::selectPet,
            onRenamePet = viewModel::renamePet,
            onSetQuietPet = viewModel::setQuietPet,
            onSetPetOfTheDay = viewModel::setPetOfTheDay,
            onEquipAccessory = viewModel::equipAccessory,
            onPetTap = viewModel::onPetTapped,
            onPetLongPress = viewModel::onPetLongPressed,
        )
    }
    PetRoomScreen(
        uiState = uiState,
        actions = actions,
        modifier = modifier,
    )
}

@Composable
fun PetRoomScreen(
    uiState: PetRoomUiState,
    actions: PetRoomActions,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        PetRoomGrid(
            uiState = uiState,
            actions = actions,
            modifier = Modifier.padding(innerPadding),
        )
    }
}

@Composable
private fun PetRoomGrid(
    uiState: PetRoomUiState,
    actions: PetRoomActions,
    modifier: Modifier = Modifier,
) {
    LazyVerticalStaggeredGrid(
        columns = StaggeredGridCells.Fixed(2),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(TaskBuddySpacing.Lg),
        horizontalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Md),
        verticalItemSpacing = TaskBuddySpacing.Md,
    ) {
        item(span = StaggeredGridItemSpan.FullLine, key = "header") {
            Text(
                text = stringResource(R.string.pet_room_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.semantics { heading() },
            )
        }
        item(span = StaggeredGridItemSpan.FullLine, key = "stage") {
            PetRoomStageCard(uiState = uiState, actions = actions)
        }
        item(span = StaggeredGridItemSpan.FullLine, key = "roster_heading") {
            Text(
                text = stringResource(R.string.pet_room_choose_companion),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier
                    .padding(top = TaskBuddySpacing.Xs)
                    .semantics { heading() },
            )
        }
        itemsIndexed(
            items = uiState.roster,
            key = { _, entry -> entry.id },
        ) { index, entry ->
            PetRosterCard(
                entry = entry,
                isSelected = entry.id == uiState.selectedPet?.id,
                isTallVariant = index % 2 == 0,
                onClick = { actions.onSelectPet(entry.id) },
            )
        }
        item(span = StaggeredGridItemSpan.FullLine, key = "accessories") {
            PetAccessoriesCard(uiState.unlockedAccessories, uiState.equippedAccessoryId, actions.onEquipAccessory)
        }
        item(span = StaggeredGridItemSpan.FullLine, key = "rename") {
            PetRenameCard(currentName = uiState.petName, onSaveName = actions.onRenamePet)
        }
        item(span = StaggeredGridItemSpan.FullLine, key = "pet_of_the_day") {
            PetOfTheDayCard(enabled = uiState.petOfTheDayEnabled, onEnabledChange = actions.onSetPetOfTheDay)
        }
        item(span = StaggeredGridItemSpan.FullLine, key = "quiet") {
            QuietPetCard(quietPet = uiState.quietPet, onQuietPetChange = actions.onSetQuietPet)
        }
    }
}

@Composable
private fun PetRoomStageCard(
    uiState: PetRoomUiState,
    actions: PetRoomActions,
) {
    val selectedPet = uiState.selectedPet
    val speciesLabel = selectedPet?.species.orEmpty()
    val personalityLabel = selectedPet?.personality?.let { stringResource(it.labelRes()) }.orEmpty()

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(TaskBuddyRadius.Large),
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(StageCardBorderWidth, MaterialTheme.colorScheme.outline),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(TaskBuddySpacing.Lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Md),
        ) {
            SpeechBubble(
                message = uiState.bubbleMessage,
                petName = uiState.petName,
                modifier = Modifier.fillMaxWidth(),
            )
            PetHost(
                state = PetHostState(
                    petName = uiState.petName,
                    species = speciesLabel,
                    emotion = uiState.emotion,
                    rivAssetPath = selectedPet?.riveAssetPath,
                    reactionSignal = uiState.reactionSignal,
                    isTalking = !uiState.bubbleMessage.isNullOrBlank(),
                ),
                size = StagePetSize,
                onTap = actions.onPetTap,
                onLongPress = actions.onPetLongPress,
            )
            PetStageCaption(
                petName = uiState.petName,
                speciesLabel = speciesLabel,
                personalityLabel = personalityLabel,
            )
        }
    }
}

@Composable
private fun PetStageCaption(
    petName: String,
    speciesLabel: String,
    personalityLabel: String,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Xs),
    ) {
        Text(
            text = petName,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (speciesLabel.isNotEmpty() && personalityLabel.isNotEmpty()) {
            Text(
                text = stringResource(R.string.pet_room_species_personality, speciesLabel, personalityLabel),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = stringResource(R.string.pet_room_tap_hint),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PetRosterCard(
    entry: PetRosterEntry,
    isSelected: Boolean,
    isTallVariant: Boolean,
    onClick: () -> Unit,
) {
    val selectA11y = stringResource(R.string.a11y_pet_select_card, entry.displayName, entry.species)
    val border = if (isSelected) {
        BorderStroke(SelectedCardBorderWidth, MaterialTheme.colorScheme.primary)
    } else {
        BorderStroke(StageCardBorderWidth, MaterialTheme.colorScheme.outline)
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(TaskBuddyRadius.Medium),
        color = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = border,
        modifier = Modifier
            .fillMaxWidth()
            .sizeIn(minHeight = TaskBuddySpacing.TouchTargetMin)
            .semantics(mergeDescendants = true) {
                selected = isSelected
                contentDescription = selectA11y
            },
    ) {
        PetRosterCardBody(
            entry = entry,
            isSelected = isSelected,
            isTallVariant = isTallVariant,
            onClick = onClick,
        )
    }
}

@Composable
private fun PetRosterCardBody(
    entry: PetRosterEntry,
    isSelected: Boolean,
    isTallVariant: Boolean,
    onClick: () -> Unit,
) {
    val personalityLabel = stringResource(entry.personality.labelRes())
    val petSize = if (isTallVariant) RosterPetTallSize else RosterPetSize
    Column(
        modifier = Modifier.padding(TaskBuddySpacing.Md),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Xs),
    ) {
        if (isTallVariant) {
            Spacer(modifier = Modifier.height(TaskBuddySpacing.Xs))
        }
        PetHost(
            state = PetHostState(
                petName = entry.displayName,
                species = entry.species,
                emotion = if (isSelected) PetEmotion.HAPPY else PetEmotion.IDLE,
                rivAssetPath = entry.riveAssetPath,
            ),
            size = petSize,
            onTap = onClick,
        )
        Text(
            text = entry.displayName,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = stringResource(R.string.pet_room_species_personality, entry.species, personalityLabel),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun PetRenameCard(
    currentName: String,
    onSaveName: (String) -> Unit,
) {
    var draftName by remember(currentName) { mutableStateOf(currentName) }
    val focusManager = LocalFocusManager.current
    val submit = {
        focusManager.clearFocus()
        onSaveName(draftName)
    }

    TaskBuddyCard(
        modifier = Modifier.fillMaxWidth(),
        colors = TaskBuddyCardDefaults.colors(containerColor = MaterialTheme.colorScheme.surface),
        contentPadding = PaddingValues(TaskBuddySpacing.Lg),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Sm)) {
            Text(
                text = stringResource(R.string.pet_room_name_label),
                style = MaterialTheme.typography.titleMedium,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = draftName,
                    onValueChange = { draftName = it },
                    placeholder = { Text(stringResource(R.string.pet_room_name_placeholder)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = submit,
                    modifier = Modifier.sizeIn(minHeight = TaskBuddySpacing.TouchTargetMin),
                ) {
                    Text(text = stringResource(R.string.pet_room_save_name))
                }
            }
        }
    }
}

@Composable
private fun QuietPetCard(
    quietPet: Boolean,
    onQuietPetChange: (Boolean) -> Unit,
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
                    text = stringResource(R.string.pet_room_quiet_title),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stringResource(R.string.pet_room_quiet_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = quietPet,
                onCheckedChange = onQuietPetChange,
                modifier = Modifier.sizeIn(
                    minWidth = TaskBuddySpacing.TouchTargetMin,
                    minHeight = TaskBuddySpacing.TouchTargetMin,
                ),
            )
        }
    }
}

@StringRes
private fun PetPersonality.labelRes(): Int = when (this) {
    PetPersonality.CHEERY -> R.string.pet_room_personality_cheery
    PetPersonality.CALM -> R.string.pet_room_personality_calm
    PetPersonality.CHEEKY -> R.string.pet_room_personality_cheeky
}
