package io.github.aadhithianm.taskbuddy.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import io.github.aadhithianm.taskbuddy.data.local.entity.TaskPriority
import io.github.aadhithianm.taskbuddy.engine.RewardsEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class RewardsRepositoryTest {
    private class InMemoryDataStore : DataStore<Preferences> {
        private val state = MutableStateFlow(emptyPreferences())
        private val mutex = Mutex()

        override val data: Flow<Preferences> = state

        override suspend fun updateData(
            transform: suspend (t: Preferences) -> Preferences,
        ): Preferences = mutex.withLock {
            val updated = transform(state.value)
            state.value = updated
            updated
        }
    }

    @Test
    fun `emits default state and handles IOException`() = runTest {
        val repo = RewardsRepository(InMemoryDataStore())
        val initial = repo.state.first()
        assertEquals(0, initial.totalXp)
        assertEquals(setOf(RewardsEngine.STARTER_ACCESSORY_ID), initial.unlockedAccessories)
        assertNull(initial.equippedAccessoryId)

        val failingStore = object : DataStore<Preferences> {
            override val data: Flow<Preferences> = flow { throw IOException("Disk failed") }
            override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences) =
                emptyPreferences()
        }
        assertEquals(RewardsState(), RewardsRepository(failingStore).state.first())
    }

    @Test
    fun `awards XP for tasks and water goal and unlocks achievements and accessories`() = runTest {
        val repo = RewardsRepository(InMemoryDataStore())

        val firstTask = repo.awardTaskCompletion(TaskPriority.HIGH, bestStreak = 3)
        // 30 (HIGH) + 15 (FIRST_TASK) + 25 (STREAK_THREE) = 70 XP
        assertEquals(70, firstTask.totalXp)
        assertEquals(1, firstTask.level)
        assertTrue(firstTask.newlyUnlockedAchievements.any { it.id == RewardsEngine.ACHIEVEMENT_FIRST_TASK })
        assertTrue(firstTask.newlyUnlockedAccessories.any { it.id == "scarf" })

        val water = repo.awardWaterGoal(bestStreak = 3)
        // 70 + 15 (water) + 15 (HYDRATED) = 100 XP -> Level 2 -> unlocks "glasses"
        assertEquals(100, water.totalXp)
        assertEquals(2, water.level)
        assertTrue(water.newlyUnlockedAccessories.any { it.id == "glasses" })

        repo.equipAccessory("glasses")
        assertEquals("glasses", repo.state.first().equippedAccessoryId)

        val lockedResult = runCatching { repo.equipAccessory("crown") }
        assertTrue(lockedResult.exceptionOrNull() is IllegalArgumentException)

        repo.equipAccessory(null)
        assertNull(repo.state.first().equippedAccessoryId)
    }
}
