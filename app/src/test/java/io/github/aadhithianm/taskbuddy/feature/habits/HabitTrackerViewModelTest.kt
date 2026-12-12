package io.github.aadhithianm.taskbuddy.feature.habits

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.WorkManagerTestInitHelper
import io.github.aadhithianm.taskbuddy.core.time.TimeProvider
import io.github.aadhithianm.taskbuddy.data.local.TaskBuddyDatabase
import io.github.aadhithianm.taskbuddy.data.repository.HabitRepository
import io.github.aadhithianm.taskbuddy.data.repository.PreferencesRepository
import io.github.aadhithianm.taskbuddy.data.repository.StreakRepository
import io.github.aadhithianm.taskbuddy.engine.ReminderPlanner
import io.github.aadhithianm.taskbuddy.engine.StreakEngine
import io.github.aadhithianm.taskbuddy.notify.ReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Clock
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneOffset
import kotlin.random.Random

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HabitTrackerViewModelTest {
    private lateinit var database: TaskBuddyDatabase
    private lateinit var habitRepository: HabitRepository
    private lateinit var streakRepository: StreakRepository
    private lateinit var preferencesRepository: PreferencesRepository
    private lateinit var workManager: WorkManager
    private lateinit var reminderScheduler: ReminderScheduler
    private lateinit var testDispatcher: TestDispatcher
    private lateinit var viewModelStore: ViewModelStore

    private val fixedInstant = Instant.parse("2026-12-11T09:00:00Z")
    private val timeProvider = TimeProvider(Clock.fixed(fixedInstant, ZoneOffset.UTC))

    private class InMemoryPreferencesDataStore : DataStore<Preferences> {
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

    @Before
    fun setUp() {
        testDispatcher = UnconfinedTestDispatcher()
        Dispatchers.setMain(testDispatcher)
        viewModelStore = ViewModelStore()
        val context: Context = ApplicationProvider.getApplicationContext()
        WorkManagerTestInitHelper.initializeTestWorkManager(context, Configuration.Builder().build())
        workManager = WorkManager.getInstance(context)
        database = Room.inMemoryDatabaseBuilder(context, TaskBuddyDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        habitRepository = HabitRepository(database.habitDao(), database.habitLogDao(), timeProvider)
        preferencesRepository = PreferencesRepository(InMemoryPreferencesDataStore())
        streakRepository = StreakRepository(
            database = database,
            preferencesRepository = preferencesRepository,
            streakEngine = StreakEngine(clock = timeProvider.clock, zoneId = timeProvider.zone()),
        )
        reminderScheduler = ReminderScheduler(
            workManager = workManager,
            reminderPlanner = ReminderPlanner(zoneId = timeProvider.zone(), random = Random(0)),
            timeProvider = timeProvider,
        )
    }

    @After
    fun tearDown() {
        viewModelStore.clear()
        database.close()
        Dispatchers.resetMain()
    }

    private fun createViewModel(): HabitTrackerViewModel {
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = HabitTrackerViewModel(
                habitRepository = habitRepository,
                streakRepository = streakRepository,
                preferencesRepository = preferencesRepository,
                reminderScheduler = reminderScheduler,
                timeProvider = timeProvider,
            ) as T
        }
        return ViewModelProvider(viewModelStore, factory)[HabitTrackerViewModel::class.java]
    }

    @Test
    fun `increment and decrement water updates logged count and replans reminders`() = runBlocking {
        val viewModel = createViewModel()
        val collectJob = launch { viewModel.uiState.collect {} }

        withTimeout(5_000L) { viewModel.uiState.first { it.habit != null } }

        viewModel.incrementWater()
        val afterInc = withTimeout(5_000L) { viewModel.uiState.first { it.loggedToday == 1 } }
        assertEquals(1, afterInc.loggedToday)
        val waterWork = withTimeout(5_000L) {
            workManager.getWorkInfosByTagFlow(ReminderScheduler.TAG_WATER_REMINDER)
                .first { infos -> infos.any { it.state == WorkInfo.State.ENQUEUED } }
        }
        assertTrue(waterWork.any { it.state == WorkInfo.State.ENQUEUED })

        viewModel.decrementWater()
        val afterDec = withTimeout(5_000L) { viewModel.uiState.first { it.loggedToday == 0 } }
        assertEquals(0, afterDec.loggedToday)
        collectJob.cancel()
    }

    @Test
    fun `toggle smart reminders and update wake window persists and triggers permission prompt`() = runTest {
        val viewModel = createViewModel()
        val collectJob = backgroundScope.launch(testDispatcher) { viewModel.uiState.collect {} }
        viewModel.uiState.first { it.habit != null }

        viewModel.toggleSmartReminders(false)
        val disabled = viewModel.uiState.first { !it.smartRemindersEnabled }
        assertFalse(disabled.smartRemindersEnabled)
        assertFalse(disabled.pendingPermissionPrompt)

        viewModel.toggleSmartReminders(true)
        val enabled = viewModel.uiState.first { it.smartRemindersEnabled && it.pendingPermissionPrompt }
        assertTrue(enabled.smartRemindersEnabled)
        assertTrue(enabled.pendingPermissionPrompt)

        viewModel.consumePermissionPrompt()
        val consumed = viewModel.uiState.first { !it.pendingPermissionPrompt }
        assertFalse(consumed.pendingPermissionPrompt)

        val newStart = LocalTime.of(9, 30)
        val newEnd = LocalTime.of(21, 0)
        viewModel.updateWakeWindow(newStart, newEnd)
        val updatedWindow = viewModel.uiState.first { it.wakeStart == newStart && it.wakeEnd == newEnd }
        assertEquals(newStart, updatedWindow.wakeStart)
        assertEquals(newEnd, updatedWindow.wakeEnd)
        collectJob.cancel()
    }
}
