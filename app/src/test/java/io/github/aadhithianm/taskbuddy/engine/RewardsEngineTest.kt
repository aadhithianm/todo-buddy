package io.github.aadhithianm.taskbuddy.engine

import io.github.aadhithianm.taskbuddy.data.local.entity.TaskPriority
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RewardsEngineTest {
    private val engine = RewardsEngine()

    @Test
    fun `awards expected XP per priority and water goal`() {
        assertEquals(30, engine.xpForTask(TaskPriority.HIGH))
        assertEquals(20, engine.xpForTask(TaskPriority.MEDIUM))
        assertEquals(10, engine.xpForTask(TaskPriority.LOW))
        assertEquals(15, engine.xpForWaterGoal())
    }

    @Test
    fun `calculates level and progress fraction cleanly`() {
        val start = engine.levelProgress(0)
        assertEquals(1, start.level)
        assertEquals(0, start.xpIntoLevel)
        assertEquals(0f, start.progressFraction, 0.001f)

        val mid = engine.levelProgress(150)
        assertEquals(2, mid.level)
        assertEquals(50, mid.xpIntoLevel)
        assertEquals(0.5f, mid.progressFraction, 0.001f)

        assertEquals(1, engine.levelForXp(-10))
        assertEquals(5, engine.levelForXp(400))
    }

    @Test
    fun `evaluates newly unlocked achievements without duplicates`() {
        val firstPass = engine.evaluateNewlyUnlockedAchievements(
            input = RewardProgressInput(
                totalXp = 50,
                completedTasksCount = 1,
                bestStreak = 3,
                waterGoalsHit = 1,
            ),
            alreadyUnlockedIds = emptySet(),
        )
        assertEquals(
            setOf(
                RewardsEngine.ACHIEVEMENT_FIRST_TASK,
                RewardsEngine.ACHIEVEMENT_STREAK_THREE,
                RewardsEngine.ACHIEVEMENT_HYDRATED,
            ),
            firstPass.map { it.id }.toSet(),
        )

        val secondPass = engine.evaluateNewlyUnlockedAchievements(
            input = RewardProgressInput(
                totalXp = 450,
                completedTasksCount = 10,
                bestStreak = 3,
                waterGoalsHit = 1,
            ),
            alreadyUnlockedIds = firstPass.map { it.id }.toSet(),
        )
        assertEquals(
            setOf(
                RewardsEngine.ACHIEVEMENT_TASK_TEN,
                RewardsEngine.ACHIEVEMENT_LEVEL_FIVE,
            ),
            secondPass.map { it.id }.toSet(),
        )
    }

    @Test
    fun `unlocks accessories by level and achievement while keeping pets unlocked`() {
        val starterUnlocked = engine.unlockedAccessories(
            level = 1,
            unlockedAchievements = emptySet(),
        ).map { it.id }
        assertEquals(listOf(RewardsEngine.STARTER_ACCESSORY_ID), starterUnlocked)

        val levelFive = engine.unlockedAccessories(
            level = 5,
            unlockedAchievements = setOf(
                RewardsEngine.ACHIEVEMENT_STREAK_THREE,
                RewardsEngine.ACHIEVEMENT_TASK_TEN,
            ),
        ).map { it.id }.toSet()
        assertTrue("glasses" in levelFive)
        assertTrue("beret" in levelFive)
        assertTrue("scarf" in levelFive)
        assertTrue("headphones" in levelFive)
        assertTrue("crown" in levelFive)
        assertFalse("cape" in levelFive)
    }
}
