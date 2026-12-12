package io.github.aadhithianm.taskbuddy.feature.onboarding

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.aadhithianm.taskbuddy.R
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddyRadius
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddySpacing
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddyThemeTokens
import io.github.aadhithianm.taskbuddy.core.designsystem.components.TaskBuddyCard
import io.github.aadhithianm.taskbuddy.core.designsystem.components.TaskBuddyCardDefaults
import io.github.aadhithianm.taskbuddy.engine.PetEmotion
import io.github.aadhithianm.taskbuddy.engine.PetRosterEntry
import io.github.aadhithianm.taskbuddy.feature.pet.PetHost
import io.github.aadhithianm.taskbuddy.feature.pet.PetHostState
import kotlinx.coroutines.launch

private const val INFO_PAGE_COUNT = 3
private const val TOTAL_PAGE_COUNT = INFO_PAGE_COUNT + 1
private const val PET_SELECTION_PAGE_INDEX = INFO_PAGE_COUNT
private val HeroPetSize = 156.dp
private val PickerPetSize = 84.dp
private val ActiveDotWidth = 24.dp
private val InactiveDotSize = 8.dp
private val SelectedBorderWidth = 2.dp

private data class OnboardingInfoPage(
    @param:StringRes val titleRes: Int,
    @param:StringRes val bodyRes: Int,
    val previewEmotion: PetEmotion,
)

private val InfoPages = listOf(
    OnboardingInfoPage(
        titleRes = R.string.onboarding_page_1_title,
        bodyRes = R.string.onboarding_page_1_body,
        previewEmotion = PetEmotion.HAPPY,
    ),
    OnboardingInfoPage(
        titleRes = R.string.onboarding_page_2_title,
        bodyRes = R.string.onboarding_page_2_body,
        previewEmotion = PetEmotion.PROUD,
    ),
    OnboardingInfoPage(
        titleRes = R.string.onboarding_page_3_title,
        bodyRes = R.string.onboarding_page_3_body,
        previewEmotion = PetEmotion.IDLE,
    ),
)

@Composable
fun OnboardingRoute(
    petRoster: List<PetRosterEntry>,
    onComplete: (selectedPetId: String, petName: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    OnboardingScreen(
        petRoster = petRoster,
        onComplete = onComplete,
        modifier = modifier,
    )
}

@Composable
fun OnboardingScreen(
    petRoster: List<PetRosterEntry>,
    onComplete: (selectedPetId: String, petName: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pagerState = rememberPagerState(pageCount = { TOTAL_PAGE_COUNT })
    val coroutineScope = rememberCoroutineScope()
    val reduceMotion = TaskBuddyThemeTokens.reduceMotion

    val defaultPet = petRoster.firstOrNull()
    var selectedPetId by remember(defaultPet?.id) { mutableStateOf(defaultPet?.id ?: "mochi") }
    var customPetName by remember(defaultPet?.defaultName) {
        mutableStateOf(defaultPet?.defaultName ?: "Mochi")
    }
    var userEditedName by remember { mutableStateOf(false) }
    val selectedPet = petRoster.firstOrNull { it.id == selectedPetId } ?: defaultPet

    fun scrollTo(targetPage: Int) {
        coroutineScope.launch {
            if (reduceMotion) pagerState.scrollToPage(targetPage) else pagerState.animateScrollToPage(targetPage)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            OnboardingTopBar(
                showSkip = pagerState.currentPage < PET_SELECTION_PAGE_INDEX,
                onSkip = { scrollTo(PET_SELECTION_PAGE_INDEX) },
            )
        },
        bottomBar = {
            OnboardingBottomBar(
                currentPage = pagerState.currentPage,
                totalPages = TOTAL_PAGE_COUNT,
                onNext = { scrollTo((pagerState.currentPage + 1).coerceAtMost(PET_SELECTION_PAGE_INDEX)) },
                onFinish = {
                    val petId = selectedPet?.id ?: selectedPetId
                    val fallbackName = selectedPet?.defaultName ?: "Mochi"
                    onComplete(petId, customPetName.trim().ifEmpty { fallbackName })
                },
            )
        },
    ) { innerPadding ->
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) { page ->
            if (page < INFO_PAGE_COUNT) {
                OnboardingInfoPageContent(page = InfoPages[page], pet = selectedPet)
            } else {
                PetSelectionPageContent(
                    petRoster = petRoster,
                    selectedPetId = selectedPetId,
                    petName = customPetName,
                    onSelectPet = { entry ->
                        selectedPetId = entry.id
                        if (!userEditedName) customPetName = entry.defaultName
                    },
                    onPetNameChange = { value ->
                        userEditedName = true
                        customPetName = value
                    },
                )
            }
        }
    }
}

@Composable
private fun OnboardingTopBar(
    showSkip: Boolean,
    onSkip: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = TaskBuddySpacing.Lg, vertical = TaskBuddySpacing.Sm),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showSkip) {
            TextButton(
                onClick = onSkip,
                modifier = Modifier.sizeIn(minHeight = TaskBuddySpacing.TouchTargetMin),
            ) {
                Text(text = stringResource(R.string.onboarding_skip))
            }
        } else {
            Spacer(modifier = Modifier.height(TaskBuddySpacing.TouchTargetMin))
        }
    }
}

@Composable
private fun OnboardingBottomBar(
    currentPage: Int,
    totalPages: Int,
    onNext: () -> Unit,
    onFinish: () -> Unit,
) {
    val isLastPage = currentPage >= totalPages - 1
    val indicatorDesc = stringResource(
        R.string.onboarding_page_indicator_a11y,
        currentPage + 1,
        totalPages,
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = TaskBuddySpacing.Lg, vertical = TaskBuddySpacing.Lg),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.semantics { contentDescription = indicatorDesc },
            horizontalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(totalPages) { index ->
                val isSelected = index == currentPage
                Box(
                    modifier = Modifier
                        .height(InactiveDotSize)
                        .width(if (isSelected) ActiveDotWidth else InactiveDotSize)
                        .clip(CircleShape)
                        .background(
                            if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            },
                        ),
                )
            }
        }
        Button(
            onClick = if (isLastPage) onFinish else onNext,
            modifier = Modifier.sizeIn(minHeight = TaskBuddySpacing.TouchTargetMin),
        ) {
            Text(
                text = stringResource(
                    if (isLastPage) R.string.onboarding_get_started else R.string.onboarding_next,
                ),
            )
        }
    }
}

@Composable
private fun OnboardingInfoPageContent(
    page: OnboardingInfoPage,
    pet: PetRosterEntry?,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = TaskBuddySpacing.Lg, vertical = TaskBuddySpacing.Md),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        TaskBuddyCard(
            modifier = Modifier.fillMaxWidth(),
            colors = TaskBuddyCardDefaults.colors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
            ),
            contentPadding = PaddingValues(TaskBuddySpacing.Xl),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Lg),
            ) {
                if (pet != null) {
                    PetHost(
                        state = PetHostState(
                            petName = pet.defaultName,
                            species = pet.species,
                            emotion = page.previewEmotion,
                            rivAssetPath = pet.riveAssetPath,
                        ),
                        size = HeroPetSize,
                    )
                }
                Text(
                    text = stringResource(page.titleRes),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = stringResource(page.bodyRes),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun PetSelectionPageContent(
    petRoster: List<PetRosterEntry>,
    selectedPetId: String,
    petName: String,
    onSelectPet: (PetRosterEntry) -> Unit,
    onPetNameChange: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = TaskBuddySpacing.Lg, vertical = TaskBuddySpacing.Md),
        verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Lg),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Xs)) {
            Text(
                text = stringResource(R.string.onboarding_pet_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = stringResource(R.string.onboarding_pet_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Sm),
        ) {
            petRoster.forEach { entry ->
                PetOptionCard(
                    entry = entry,
                    isSelected = entry.id == selectedPetId,
                    onSelect = { onSelectPet(entry) },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        OutlinedTextField(
            value = petName,
            onValueChange = onPetNameChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.onboarding_pet_name_label)) },
            placeholder = { Text(stringResource(R.string.onboarding_pet_name_placeholder)) },
            singleLine = true,
            shape = RoundedCornerShape(TaskBuddyRadius.Small),
        )
    }
}

@Composable
private fun PetOptionCard(
    entry: PetRosterEntry,
    isSelected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cardA11y = stringResource(
        R.string.a11y_onboarding_pet_card,
        entry.displayName,
        entry.species,
    )
    Surface(
        onClick = onSelect,
        modifier = modifier
            .sizeIn(minHeight = TaskBuddySpacing.TouchTargetMin)
            .semantics(mergeDescendants = true) {
                selected = isSelected
                contentDescription = cardA11y
            },
        shape = RoundedCornerShape(TaskBuddyRadius.Medium),
        color = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
        border = if (isSelected) {
            BorderStroke(SelectedBorderWidth, MaterialTheme.colorScheme.primary)
        } else {
            null
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(TaskBuddySpacing.Md),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Xs),
        ) {
            PetHost(
                state = PetHostState(
                    petName = entry.defaultName,
                    species = entry.species,
                    emotion = if (isSelected) PetEmotion.HAPPY else PetEmotion.IDLE,
                    rivAssetPath = entry.riveAssetPath,
                ),
                size = PickerPetSize,
            )
            Text(
                text = entry.displayName,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            Text(
                text = entry.species,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}
