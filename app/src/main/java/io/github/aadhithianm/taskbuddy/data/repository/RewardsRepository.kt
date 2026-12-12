package io.github.aadhithianm.taskbuddy.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.github.aadhithianm.taskbuddy.data.local.entity.TaskPriority
import io.github.aadhithianm.taskbuddy.engine.Achievement
import io.github.aadhithianm.taskbuddy.engine.PetAccessory
import io.github.aadhithianm.taskbuddy.engine.RewardProgressInput
import io.github.aadhithianm.taskbuddy.engine.RewardsEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.rewardsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "taskbuddy_rewards",
)

data class RewardsState(
    val totalXp: Int = 0,
    val completedTasksCount: Int = 0,
    val waterGoalsHit: Int = 0,
    val unlockedAchievements: Set<String> = emptySet(),
    val unlockedAccessories: Set<String> = setOf(RewardsEngine.STARTER_ACCESSORY_ID),
    val equippedAccessoryId: String? = null,
)

data class RewardAwardResult(
    val xpEarned: Int,
    val totalXp: Int,
    val level: Int,
    val newlyUnlockedAchievements: List<Achievement>,
    val newlyUnlockedAccessories: List<PetAccessory>,
)

class RewardsRepository(
    private val dataStore: DataStore<Preferences>,
    private val rewardsEngine: RewardsEngine = RewardsEngine(),
) {
    constructor(
        context: Context,
        rewardsEngine: RewardsEngine = RewardsEngine(),
    ) : this(context.applicationContext.rewardsDataStore, rewardsEngine)

    val state: Flow<RewardsState> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map(::mapState)

    suspend fun awardTaskCompletion(
        priority: TaskPriority,
        bestStreak: Int = 0,
    ): RewardAwardResult = applyXpAward(
        baseXp = rewardsEngine.xpForTask(priority),
        taskIncrement = 1,
        waterIncrement = 0,
        bestStreak = bestStreak,
    )

    suspend fun awardWaterGoal(
        bestStreak: Int = 0,
    ): RewardAwardResult = applyXpAward(
        baseXp = rewardsEngine.xpForWaterGoal(),
        taskIncrement = 0,
        waterIncrement = 1,
        bestStreak = bestStreak,
    )

    suspend fun equipAccessory(accessoryId: String?) {
        dataStore.edit { prefs ->
            val current = mapState(prefs)
            if (accessoryId == null) {
                prefs.remove(KEY_EQUIPPED_ACCESSORY_ID)
            } else {
                require(accessoryId in current.unlockedAccessories) {
                    "Accessory '$accessoryId' is not unlocked"
                }
                prefs[KEY_EQUIPPED_ACCESSORY_ID] = accessoryId
            }
        }
    }

    suspend fun reset() {
        dataStore.edit { prefs -> prefs.clear() }
    }

    private suspend fun applyXpAward(
        baseXp: Int,
        taskIncrement: Int,
        waterIncrement: Int,
        bestStreak: Int,
    ): RewardAwardResult {
        var result: RewardAwardResult? = null
        dataStore.edit { prefs ->
            val current = mapState(prefs)
            var nextXp = current.totalXp + baseXp
            val nextTasks = current.completedTasksCount + taskIncrement
            val nextWater = current.waterGoalsHit + waterIncrement
            val nextAchievements = current.unlockedAchievements.toMutableSet()
            val newlyUnlockedAchievements = mutableListOf<Achievement>()

            while (true) {
                val batch = rewardsEngine.evaluateNewlyUnlockedAchievements(
                    input = RewardProgressInput(
                        totalXp = nextXp,
                        completedTasksCount = nextTasks,
                        bestStreak = bestStreak,
                        waterGoalsHit = nextWater,
                    ),
                    alreadyUnlockedIds = nextAchievements,
                )
                if (batch.isEmpty()) break
                newlyUnlockedAchievements += batch
                batch.forEach { achievement ->
                    nextAchievements += achievement.id
                    nextXp += achievement.xpBonus
                }
            }

            val nextLevel = rewardsEngine.levelForXp(nextXp)
            val allUnlockedAccessories = rewardsEngine.unlockedAccessories(
                level = nextLevel,
                unlockedAchievements = nextAchievements,
            )
            val nextAccessoryIds = (current.unlockedAccessories + allUnlockedAccessories.map { it.id })
            val newlyUnlockedAccessories = allUnlockedAccessories.filter {
                it.id !in current.unlockedAccessories
            }

            prefs[KEY_TOTAL_XP] = nextXp
            prefs[KEY_COMPLETED_TASKS_COUNT] = nextTasks
            prefs[KEY_WATER_GOALS_HIT] = nextWater
            prefs[KEY_UNLOCKED_ACHIEVEMENTS] = nextAchievements
            prefs[KEY_UNLOCKED_ACCESSORIES] = nextAccessoryIds

            result = RewardAwardResult(
                xpEarned = nextXp - current.totalXp,
                totalXp = nextXp,
                level = nextLevel,
                newlyUnlockedAchievements = newlyUnlockedAchievements,
                newlyUnlockedAccessories = newlyUnlockedAccessories,
            )
        }
        return requireNotNull(result)
    }

    private fun mapState(prefs: Preferences): RewardsState = RewardsState(
        totalXp = prefs[KEY_TOTAL_XP] ?: 0,
        completedTasksCount = prefs[KEY_COMPLETED_TASKS_COUNT] ?: 0,
        waterGoalsHit = prefs[KEY_WATER_GOALS_HIT] ?: 0,
        unlockedAchievements = prefs[KEY_UNLOCKED_ACHIEVEMENTS] ?: emptySet(),
        unlockedAccessories = prefs[KEY_UNLOCKED_ACCESSORIES]
            ?: setOf(RewardsEngine.STARTER_ACCESSORY_ID),
        equippedAccessoryId = prefs[KEY_EQUIPPED_ACCESSORY_ID],
    )

    private companion object {
        val KEY_TOTAL_XP = intPreferencesKey("total_xp")
        val KEY_COMPLETED_TASKS_COUNT = intPreferencesKey("completed_tasks_count")
        val KEY_WATER_GOALS_HIT = intPreferencesKey("water_goals_hit")
        val KEY_UNLOCKED_ACHIEVEMENTS = stringSetPreferencesKey("unlocked_achievements")
        val KEY_UNLOCKED_ACCESSORIES = stringSetPreferencesKey("unlocked_accessories")
        val KEY_EQUIPPED_ACCESSORY_ID = stringPreferencesKey("equipped_accessory_id")
    }
}
