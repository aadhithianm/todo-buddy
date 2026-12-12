package io.github.aadhithianm.taskbuddy.engine

import io.github.aadhithianm.taskbuddy.data.local.entity.TaskPriority

data class LevelProgress(
    val level: Int,
    val totalXp: Int,
    val xpIntoLevel: Int,
    val xpForNextLevel: Int,
    val progressFraction: Float,
)

data class Achievement(
    val id: String,
    val title: String,
    val description: String,
    val xpBonus: Int,
)

sealed interface AccessoryUnlock {
    data class Level(val minLevel: Int) : AccessoryUnlock
    data class Achievement(val achievementId: String) : AccessoryUnlock
}

data class PetAccessory(
    val id: String,
    val name: String,
    val emoji: String,
    val unlockRequirement: AccessoryUnlock,
)

data class RewardProgressInput(
    val totalXp: Int,
    val completedTasksCount: Int,
    val bestStreak: Int,
    val waterGoalsHit: Int,
)

class RewardsEngine {
    fun xpForTask(priority: TaskPriority): Int = when (priority) {
        TaskPriority.HIGH -> XP_TASK_HIGH
        TaskPriority.MEDIUM -> XP_TASK_MEDIUM
        TaskPriority.LOW -> XP_TASK_LOW
    }

    fun xpForWaterGoal(): Int = XP_WATER_GOAL

    fun levelForXp(totalXp: Int): Int {
        val safeXp = totalXp.coerceAtLeast(0)
        return (safeXp / XP_PER_LEVEL) + 1
    }

    fun levelProgress(totalXp: Int): LevelProgress {
        val safeXp = totalXp.coerceAtLeast(0)
        val level = levelForXp(safeXp)
        val xpIntoLevel = safeXp % XP_PER_LEVEL
        return LevelProgress(
            level = level,
            totalXp = safeXp,
            xpIntoLevel = xpIntoLevel,
            xpForNextLevel = XP_PER_LEVEL,
            progressFraction = xpIntoLevel.toFloat() / XP_PER_LEVEL.toFloat(),
        )
    }

    fun allAchievements(): List<Achievement> = ACHIEVEMENTS

    fun allAccessories(): List<PetAccessory> = ACCESSORIES

    fun evaluateNewlyUnlockedAchievements(
        input: RewardProgressInput,
        alreadyUnlockedIds: Set<String>,
    ): List<Achievement> {
        val currentLevel = levelForXp(input.totalXp)
        return ACHIEVEMENTS.filter { achievement ->
            achievement.id !in alreadyUnlockedIds &&
                isAchievementSatisfied(achievement.id, input, currentLevel)
        }
    }

    fun isAccessoryUnlocked(
        accessory: PetAccessory,
        level: Int,
        unlockedAchievements: Set<String>,
    ): Boolean = when (val req = accessory.unlockRequirement) {
        is AccessoryUnlock.Level -> level >= req.minLevel
        is AccessoryUnlock.Achievement -> req.achievementId in unlockedAchievements
    }

    fun unlockedAccessories(
        level: Int,
        unlockedAchievements: Set<String>,
    ): List<PetAccessory> = ACCESSORIES.filter { accessory ->
        isAccessoryUnlocked(accessory, level, unlockedAchievements)
    }

    private fun isAchievementSatisfied(
        achievementId: String,
        input: RewardProgressInput,
        level: Int,
    ): Boolean = when (achievementId) {
        ACHIEVEMENT_FIRST_TASK -> input.completedTasksCount >= 1
        ACHIEVEMENT_TASK_TEN -> input.completedTasksCount >= TEN_TASKS_TARGET
        ACHIEVEMENT_TASK_FIFTY -> input.completedTasksCount >= FIFTY_TASKS_TARGET
        ACHIEVEMENT_STREAK_THREE -> input.bestStreak >= THREE_DAY_STREAK
        ACHIEVEMENT_STREAK_SEVEN -> input.bestStreak >= SEVEN_DAY_STREAK
        ACHIEVEMENT_STREAK_THIRTY -> input.bestStreak >= THIRTY_DAY_STREAK
        ACHIEVEMENT_HYDRATED -> input.waterGoalsHit >= 1
        ACHIEVEMENT_LEVEL_FIVE -> level >= LEVEL_FIVE_TARGET
        else -> false
    }

    companion object {
        const val XP_TASK_HIGH = 30
        const val XP_TASK_MEDIUM = 20
        const val XP_TASK_LOW = 10
        const val XP_WATER_GOAL = 15
        const val XP_PER_LEVEL = 100

        const val STARTER_ACCESSORY_ID = "ribbon"

        const val ACHIEVEMENT_FIRST_TASK = "FIRST_TASK"
        const val ACHIEVEMENT_TASK_TEN = "TASK_TEN"
        const val ACHIEVEMENT_TASK_FIFTY = "TASK_FIFTY"
        const val ACHIEVEMENT_STREAK_THREE = "STREAK_THREE"
        const val ACHIEVEMENT_STREAK_SEVEN = "STREAK_SEVEN"
        const val ACHIEVEMENT_STREAK_THIRTY = "STREAK_THIRTY"
        const val ACHIEVEMENT_HYDRATED = "HYDRATED"
        const val ACHIEVEMENT_LEVEL_FIVE = "LEVEL_FIVE"

        private const val TEN_TASKS_TARGET = 10
        private const val FIFTY_TASKS_TARGET = 50
        private const val THREE_DAY_STREAK = 3
        private const val SEVEN_DAY_STREAK = 7
        private const val THIRTY_DAY_STREAK = 30
        private const val LEVEL_TWO = 2
        private const val LEVEL_THREE = 3
        private const val LEVEL_FIVE_TARGET = 5

        private const val BONUS_SMALL = 15
        private const val BONUS_MEDIUM = 25
        private const val BONUS_LARGE = 50
        private const val BONUS_EPIC = 100

        val ACHIEVEMENTS: List<Achievement> = listOf(
            Achievement(
                id = ACHIEVEMENT_FIRST_TASK,
                title = "First Step",
                description = "Complete your first task.",
                xpBonus = BONUS_SMALL,
            ),
            Achievement(
                id = ACHIEVEMENT_TASK_TEN,
                title = "Getting Rolling",
                description = "Complete 10 tasks.",
                xpBonus = BONUS_MEDIUM,
            ),
            Achievement(
                id = ACHIEVEMENT_TASK_FIFTY,
                title = "Study Pro",
                description = "Complete 50 tasks.",
                xpBonus = BONUS_LARGE,
            ),
            Achievement(
                id = ACHIEVEMENT_STREAK_THREE,
                title = "3-Day Spark",
                description = "Reach a 3-day streak.",
                xpBonus = BONUS_MEDIUM,
            ),
            Achievement(
                id = ACHIEVEMENT_STREAK_SEVEN,
                title = "Week Warrior",
                description = "Reach a 7-day streak.",
                xpBonus = BONUS_LARGE,
            ),
            Achievement(
                id = ACHIEVEMENT_STREAK_THIRTY,
                title = "Monthly Master",
                description = "Reach a 30-day streak.",
                xpBonus = BONUS_EPIC,
            ),
            Achievement(
                id = ACHIEVEMENT_HYDRATED,
                title = "Hydration Hero",
                description = "Hit your daily water goal.",
                xpBonus = BONUS_SMALL,
            ),
            Achievement(
                id = ACHIEVEMENT_LEVEL_FIVE,
                title = "Rising Star",
                description = "Reach Level 5.",
                xpBonus = BONUS_LARGE,
            ),
        )

        val ACCESSORIES: List<PetAccessory> = listOf(
            PetAccessory(
                id = STARTER_ACCESSORY_ID,
                name = "Lavender Ribbon",
                emoji = "\uD83C\uDF80",
                unlockRequirement = AccessoryUnlock.Level(1),
            ),
            PetAccessory(
                id = "glasses",
                name = "Study Glasses",
                emoji = "\uD83D\uDC53",
                unlockRequirement = AccessoryUnlock.Level(LEVEL_TWO),
            ),
            PetAccessory(
                id = "beret",
                name = "Cozy Beret",
                emoji = "\uD83E\uDDE2",
                unlockRequirement = AccessoryUnlock.Level(LEVEL_THREE),
            ),
            PetAccessory(
                id = "scarf",
                name = "Winter Scarf",
                emoji = "\uD83E\uDDE3",
                unlockRequirement = AccessoryUnlock.Achievement(ACHIEVEMENT_STREAK_THREE),
            ),
            PetAccessory(
                id = "headphones",
                name = "Lo-fi Headphones",
                emoji = "\uD83C\uDFA7",
                unlockRequirement = AccessoryUnlock.Achievement(ACHIEVEMENT_TASK_TEN),
            ),
            PetAccessory(
                id = "crown",
                name = "Star Crown",
                emoji = "\uD83D\uDC51",
                unlockRequirement = AccessoryUnlock.Level(LEVEL_FIVE_TARGET),
            ),
            PetAccessory(
                id = "cape",
                name = "Hero Cape",
                emoji = "\uD83E\uDDB8",
                unlockRequirement = AccessoryUnlock.Achievement(ACHIEVEMENT_STREAK_SEVEN),
            ),
        )
    }
}
