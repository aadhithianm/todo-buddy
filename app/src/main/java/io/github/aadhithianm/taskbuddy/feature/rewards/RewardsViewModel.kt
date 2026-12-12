package io.github.aadhithianm.taskbuddy.feature.rewards

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.github.aadhithianm.taskbuddy.AppContainer
import io.github.aadhithianm.taskbuddy.data.repository.RewardsRepository
import io.github.aadhithianm.taskbuddy.data.repository.RewardsState
import io.github.aadhithianm.taskbuddy.engine.Achievement
import io.github.aadhithianm.taskbuddy.engine.LevelProgress
import io.github.aadhithianm.taskbuddy.engine.PetAccessory
import io.github.aadhithianm.taskbuddy.engine.RewardsEngine
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val STOP_TIMEOUT_MS = 5_000L

@Immutable
data class AchievementItem(
    val achievement: Achievement,
    val unlocked: Boolean,
)

@Immutable
data class AccessoryItem(
    val accessory: PetAccessory,
    val unlocked: Boolean,
    val equipped: Boolean,
    val unlockHintTitle: String?,
)

@Immutable
data class RewardsUiState(
    val levelProgress: LevelProgress = LevelProgress(
        level = 1,
        totalXp = 0,
        xpIntoLevel = 0,
        xpForNextLevel = RewardsEngine.XP_PER_LEVEL,
        progressFraction = 0f,
    ),
    val achievements: List<AchievementItem> = emptyList(),
    val accessories: List<AccessoryItem> = emptyList(),
)

class RewardsViewModel(
    private val rewardsRepository: RewardsRepository,
    private val rewardsEngine: RewardsEngine = RewardsEngine(),
) : ViewModel() {

    val uiState: StateFlow<RewardsUiState> = rewardsRepository.state
        .map(::mapUiState)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = mapUiState(RewardsState()),
        )

    fun toggleEquipAccessory(accessoryId: String) {
        val currentEquipped = uiState.value.accessories
            .firstOrNull { it.equipped }
            ?.accessory
            ?.id
        val nextId = if (currentEquipped == accessoryId) null else accessoryId
        viewModelScope.launch {
            rewardsRepository.equipAccessory(nextId)
        }
    }

    private fun mapUiState(state: RewardsState): RewardsUiState {
        val progress = rewardsEngine.levelProgress(state.totalXp)
        val achievementsById = rewardsEngine.allAchievements().associateBy { it.id }
        val achievementItems = rewardsEngine.allAchievements().map { achievement ->
            AchievementItem(
                achievement = achievement,
                unlocked = achievement.id in state.unlockedAchievements,
            )
        }
        val accessoryItems = rewardsEngine.allAccessories().map { accessory ->
            val hintTitle = when (val req = accessory.unlockRequirement) {
                is io.github.aadhithianm.taskbuddy.engine.AccessoryUnlock.Achievement ->
                    achievementsById[req.achievementId]?.title
                is io.github.aadhithianm.taskbuddy.engine.AccessoryUnlock.Level -> null
            }
            AccessoryItem(
                accessory = accessory,
                unlocked = accessory.id in state.unlockedAccessories,
                equipped = state.equippedAccessoryId == accessory.id,
                unlockHintTitle = hintTitle,
            )
        }
        return RewardsUiState(
            levelProgress = progress,
            achievements = achievementItems,
            accessories = accessoryItems,
        )
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    RewardsViewModel(
                        rewardsRepository = container.rewardsRepository,
                        rewardsEngine = container.rewardsEngine,
                    ) as T
            }
    }
}
