package io.github.aadhithianm.taskbuddy.feature.pet

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.github.aadhithianm.taskbuddy.AppContainer
import io.github.aadhithianm.taskbuddy.data.repository.PreferencesRepository
import io.github.aadhithianm.taskbuddy.data.repository.RewardsRepository
import io.github.aadhithianm.taskbuddy.data.repository.RewardsState
import io.github.aadhithianm.taskbuddy.data.repository.UserPreferences
import io.github.aadhithianm.taskbuddy.engine.PetAccessory
import io.github.aadhithianm.taskbuddy.engine.PetEmotion
import io.github.aadhithianm.taskbuddy.engine.PetEvent
import io.github.aadhithianm.taskbuddy.engine.PetMessageEngine
import io.github.aadhithianm.taskbuddy.engine.PetMoodEngine
import io.github.aadhithianm.taskbuddy.engine.PetMoodInput
import io.github.aadhithianm.taskbuddy.engine.PetOfTheDayEngine
import io.github.aadhithianm.taskbuddy.engine.PetPersonality
import io.github.aadhithianm.taskbuddy.engine.PetRosterEntry
import io.github.aadhithianm.taskbuddy.engine.RewardsEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val STATE_STOP_TIMEOUT_MS = 5_000L

@Immutable
data class PetRoomUiState(
    val roster: List<PetRosterEntry> = emptyList(),
    val selectedPet: PetRosterEntry? = null,
    val petName: String = UserPreferences.DEFAULT_PET_NAME,
    val quietPet: Boolean = false,
    val petOfTheDayEnabled: Boolean = false,
    val unlockedAccessories: List<PetAccessory> = emptyList(),
    val equippedAccessoryId: String? = null,
    val emotion: PetEmotion = PetEmotion.IDLE,
    val bubbleMessage: String? = null,
    val reactionSignal: PetReactionSignal? = null,
)

private data class PetInteractionState(
    val emotionOverride: PetEmotion? = null,
    val bubbleMessage: String? = null,
    val reactionSignal: PetReactionSignal? = null,
    val nextReactionId: Long = 1L,
)

data class PetRoomP1Config(
    val rewardsRepository: RewardsRepository? = null,
    val petOfTheDayEngine: PetOfTheDayEngine? = null,
    val rewardsEngine: RewardsEngine = RewardsEngine(),
)

class PetRoomViewModel(
    private val preferencesRepository: PreferencesRepository,
    private val petRoster: List<PetRosterEntry>,
    private val petMoodEngine: PetMoodEngine,
    private val petMessageEngine: PetMessageEngine,
    private val p1Config: PetRoomP1Config = PetRoomP1Config(),
) : ViewModel() {

    private val rewardsRepository = p1Config.rewardsRepository
    private val petOfTheDayEngine = p1Config.petOfTheDayEngine
    private val rewardsEngine = p1Config.rewardsEngine

    private val interactionState = MutableStateFlow(PetInteractionState())
    private var latestPrefs: UserPreferences = UserPreferences()
    private val rewardsStateFlow: Flow<RewardsState> =
        rewardsRepository?.state ?: flowOf(RewardsState())

    val uiState: StateFlow<PetRoomUiState> = combine(
        preferencesRepository.preferences,
        interactionState,
        rewardsStateFlow,
    ) { prefs, interaction, rewards ->
        latestPrefs = prefs
        val activePetId = petOfTheDayEngine?.resolveActivePetId(
            selectedPetId = prefs.selectedPetId,
            petOfTheDayEnabled = prefs.petOfTheDayEnabled,
            roster = petRoster,
        ) ?: prefs.selectedPetId
        val selected = resolvePetEntry(petRoster, activePetId)
        val resolvedName = if (prefs.petOfTheDayEnabled && selected != null) {
            selected.defaultName
        } else {
            resolvePetDisplayName(prefs.petName, selected)
        }
        val baseEmotion = petMoodEngine.deriveMood(PetMoodInput(), PetEvent.AppOpened)
        val unlockedAccessories = rewardsEngine.allAccessories().filter {
            it.id in rewards.unlockedAccessories
        }
        PetRoomUiState(
            roster = petRoster,
            selectedPet = selected,
            petName = resolvedName,
            quietPet = prefs.quietPet,
            petOfTheDayEnabled = prefs.petOfTheDayEnabled,
            unlockedAccessories = unlockedAccessories,
            equippedAccessoryId = rewards.equippedAccessoryId,
            emotion = interaction.emotionOverride ?: baseEmotion,
            bubbleMessage = if (prefs.quietPet) null else interaction.bubbleMessage,
            reactionSignal = interaction.reactionSignal,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STATE_STOP_TIMEOUT_MS),
        initialValue = PetRoomUiState(
            roster = petRoster,
            selectedPet = petRoster.firstOrNull(),
            petName = petRoster.firstOrNull()?.defaultName ?: UserPreferences.DEFAULT_PET_NAME,
        ),
    )

    fun selectPet(petId: String) {
        val entry = petRoster.firstOrNull { it.id == petId } ?: return
        viewModelScope.launch {
            preferencesRepository.update { prefs ->
                val isUsingDefaultName = prefs.petName.isBlank() ||
                    prefs.petName == UserPreferences.DEFAULT_PET_NAME ||
                    petRoster.any { it.defaultName.equals(prefs.petName, ignoreCase = true) }
                prefs.copy(
                    selectedPetId = entry.id,
                    petName = if (isUsingDefaultName) entry.defaultName else prefs.petName,
                )
            }
            interactionState.update { state ->
                state.copy(
                    emotionOverride = PetEmotion.HAPPY,
                    reactionSignal = PetReactionSignal(PetReactionType.CELEBRATE, state.nextReactionId),
                    nextReactionId = state.nextReactionId + 1L,
                )
            }
        }
    }

    fun renamePet(newName: String) {
        val selected = resolvePetEntry(petRoster, latestPrefs.selectedPetId)
        val trimmed = newName.trim()
        val finalName = trimmed.ifEmpty {
            selected?.defaultName ?: UserPreferences.DEFAULT_PET_NAME
        }
        viewModelScope.launch {
            preferencesRepository.update { prefs ->
                prefs.copy(petName = finalName)
            }
        }
    }

    fun setQuietPet(quiet: Boolean) {
        viewModelScope.launch {
            preferencesRepository.update { prefs ->
                prefs.copy(quietPet = quiet)
            }
            if (quiet) {
                interactionState.update { it.copy(bubbleMessage = null) }
            }
        }
    }

    fun setPetOfTheDay(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.update { prefs ->
                prefs.copy(petOfTheDayEnabled = enabled)
            }
        }
    }

    fun equipAccessory(accessoryId: String?) {
        val repo = rewardsRepository ?: return
        viewModelScope.launch {
            repo.equipAccessory(accessoryId)
        }
    }

    fun onPetTapped() {
        triggerPetReaction(PetEvent.PetTapped, PetReactionType.TAP)
    }

    fun onPetLongPressed() {
        triggerPetReaction(PetEvent.PetLongPressed, PetReactionType.LONG_PRESS)
    }

    private fun triggerPetReaction(
        event: PetEvent,
        reactionType: PetReactionType,
    ) {
        val selected = resolvePetEntry(petRoster, latestPrefs.selectedPetId)
        val personality = selected?.personality ?: PetPersonality.CHEERY
        val emotion = petMoodEngine.deriveMood(PetMoodInput(), event)
        val message = petMessageEngine.nextMessage(
            event = event,
            mood = emotion,
            personality = personality,
            quietPet = latestPrefs.quietPet,
        )
        interactionState.update { state ->
            state.copy(
                emotionOverride = emotion,
                bubbleMessage = message ?: state.bubbleMessage,
                reactionSignal = PetReactionSignal(reactionType, state.nextReactionId),
                nextReactionId = state.nextReactionId + 1L,
            )
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    require(modelClass.isAssignableFrom(PetRoomViewModel::class.java)) {
                        "Unknown ViewModel class: ${modelClass.name}"
                    }
                    return PetRoomViewModel(
                        preferencesRepository = container.preferencesRepository,
                        petRoster = container.petRoster,
                        petMoodEngine = container.petMoodEngine,
                        petMessageEngine = container.petMessageEngine,
                        p1Config = PetRoomP1Config(
                            rewardsRepository = container.rewardsRepository,
                            petOfTheDayEngine = container.petOfTheDayEngine,
                            rewardsEngine = container.rewardsEngine,
                        ),
                    ) as T
                }
            }
    }
}
