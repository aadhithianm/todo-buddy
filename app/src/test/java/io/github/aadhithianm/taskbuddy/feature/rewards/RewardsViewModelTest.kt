package io.github.aadhithianm.taskbuddy.feature.rewards

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import io.github.aadhithianm.taskbuddy.data.local.entity.TaskPriority
import io.github.aadhithianm.taskbuddy.data.repository.RewardsRepository
import io.github.aadhithianm.taskbuddy.engine.RewardsEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RewardsViewModelTest {
    private class InMemoryDataStore : DataStore<Preferences> {
        private val state = MutableStateFlow(emptyPreferences())
        private val mutex = Mutex()

        override val data: Flow<Preferences> = state

        override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
            mutex.withLock {
                val updated = transform(state.value)
                state.value = updated
                updated
            }
    }

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `completing task updates XP level and toggles accessory equip`() = runTest(testDispatcher) {
        val repository = RewardsRepository(dataStore = InMemoryDataStore(), rewardsEngine = RewardsEngine())
        val viewModelStore = ViewModelStore()
        val viewModel = ViewModelProvider(
            viewModelStore,
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    RewardsViewModel(rewardsRepository = repository, rewardsEngine = RewardsEngine()) as T
            },
        )[RewardsViewModel::class.java]

        val collector = backgroundScope.launch { viewModel.uiState.collect() }

        try {
            repository.awardTaskCompletion(TaskPriority.HIGH, bestStreak = 1)
            val state = viewModel.uiState.first { it.levelProgress.totalXp == 45 }
            assertEquals(45, state.levelProgress.totalXp)
            assertTrue(state.achievements.first { it.achievement.id == RewardsEngine.ACHIEVEMENT_FIRST_TASK }.unlocked)

            viewModel.toggleEquipAccessory(RewardsEngine.STARTER_ACCESSORY_ID)
            val equipped = viewModel.uiState.first { ui ->
                ui.accessories.any { it.accessory.id == RewardsEngine.STARTER_ACCESSORY_ID && it.equipped }
            }
            assertTrue(equipped.accessories.first { it.accessory.id == RewardsEngine.STARTER_ACCESSORY_ID }.equipped)

            viewModel.toggleEquipAccessory(RewardsEngine.STARTER_ACCESSORY_ID)
            val unequipped = viewModel.uiState.first { ui -> ui.accessories.none { it.equipped } }
            assertTrue(unequipped.accessories.none { it.equipped })
        } finally {
            collector.cancel()
            viewModelStore.clear()
            advanceUntilIdle()
        }
    }
}
