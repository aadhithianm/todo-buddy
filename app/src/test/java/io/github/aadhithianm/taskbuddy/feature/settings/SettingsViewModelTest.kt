package io.github.aadhithianm.taskbuddy.feature.settings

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
import androidx.work.WorkManager
import androidx.work.testing.WorkManagerTestInitHelper
import io.github.aadhithianm.taskbuddy.core.time.TimeProvider
import io.github.aadhithianm.taskbuddy.data.backup.BackupRepository
import io.github.aadhithianm.taskbuddy.data.local.TaskBuddyDatabase
import io.github.aadhithianm.taskbuddy.data.repository.HabitRepository
import io.github.aadhithianm.taskbuddy.data.repository.PreferencesRepository
import io.github.aadhithianm.taskbuddy.data.repository.StreakMode
import io.github.aadhithianm.taskbuddy.data.repository.StreakRepository
import io.github.aadhithianm.taskbuddy.data.repository.TaskRepository
import io.github.aadhithianm.taskbuddy.engine.ReminderPlanner
import io.github.aadhithianm.taskbuddy.engine.StreakEngine
import io.github.aadhithianm.taskbuddy.notify.ReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneOffset
import kotlin.random.Random

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SettingsViewModelTest {
    private lateinit var database: TaskBuddyDatabase
    private lateinit var preferencesRepository: PreferencesRepository
    private lateinit var streakRepository: StreakRepository
    private lateinit var taskRepository: TaskRepository
    private lateinit var habitRepository: HabitRepository
    private lateinit var reminderScheduler: ReminderScheduler
    private lateinit var backupRepository: BackupRepository
    private lateinit var testDispatcher: TestDispatcher
    private lateinit var viewModelStore: ViewModelStore

    private val fixedInstant = Instant.parse("2026-12-11T10:00:00Z")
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
        val workManager = WorkManager.getInstance(context)
        database = Room.inMemoryDatabaseBuilder(context, TaskBuddyDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        preferencesRepository = PreferencesRepository(InMemoryPreferencesDataStore())
        streakRepository = StreakRepository(
            database = database,
            preferencesRepository = preferencesRepository,
            streakEngine = StreakEngine(clock = timeProvider.clock, zoneId = timeProvider.zone()),
        )
        taskRepository = TaskRepository(database.taskDao(), timeProvider)
        habitRepository = HabitRepository(database.habitDao(), database.habitLogDao(), timeProvider)
        reminderScheduler = ReminderScheduler(
            workManager = workManager,
            reminderPlanner = ReminderPlanner(zoneId = timeProvider.zone(), random = Random(0)),
            timeProvider = timeProvider,
        )
        backupRepository = BackupRepository(
            database = database,
            preferencesRepository = preferencesRepository,
            timeProvider = timeProvider,
        )
    }

    @After
    fun tearDown() {
        viewModelStore.clear()
        database.close()
        Dispatchers.resetMain()
    }

    private fun createViewModel(): SettingsViewModel = ViewModelProvider(
        viewModelStore,
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = SettingsViewModel(
                preferencesRepository = preferencesRepository,
                streakRepository = streakRepository,
                taskRepository = taskRepository,
                habitRepository = habitRepository,
                reminderScheduler = reminderScheduler,
                backupRepository = backupRepository,
            ) as T
        },
    )[SettingsViewModel::class.java]

    @Test
    fun `streak mode and rest weekday scheduling update preferences`() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        val collectJob = backgroundScope.launch(testDispatcher) { viewModel.uiState.collect {} }

        viewModel.setStreakMode(StreakMode.REST_DAY)
        val restState = viewModel.uiState.first { it.streakMode == StreakMode.REST_DAY }
        assertEquals(StreakMode.REST_DAY, restState.streakMode)

        viewModel.selectRestWeekday(DayOfWeek.WEDNESDAY)
        val pendingState = viewModel.uiState.first { it.pendingRestWeekday == DayOfWeek.WEDNESDAY }
        assertEquals(DayOfWeek.WEDNESDAY, pendingState.pendingRestWeekday)
        assertNotNull(pendingState.pendingRestWeekdayEffectiveDate)

        viewModel.setStreakMode(StreakMode.STRICT)
        val strictState = viewModel.uiState.first { it.streakMode == StreakMode.STRICT }
        assertEquals(StreakMode.STRICT, strictState.streakMode)
        collectJob.cancel()
    }

    @Test
    fun `notification cap, quiet hours, quiet pet, and reduce motion update preferences`() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        val collectJob = backgroundScope.launch(testDispatcher) { viewModel.uiState.collect {} }

        viewModel.adjustDailyNotificationCap(2)
        val capUp = viewModel.uiState.first { it.maxPetNotificationsPerDay == 5 }
        assertEquals(5, capUp.maxPetNotificationsPerDay)

        viewModel.adjustDailyNotificationCap(-10)
        val capClamped = viewModel.uiState.first { it.maxPetNotificationsPerDay == 0 }
        assertEquals(0, capClamped.maxPetNotificationsPerDay)

        val start = LocalTime.of(23, 0)
        val end = LocalTime.of(6, 30)
        viewModel.setQuietHours(start, end)
        val quietState = viewModel.uiState.first { it.quietHoursStart == start && it.quietHoursEnd == end }
        assertEquals(start, quietState.quietHoursStart)
        assertEquals(end, quietState.quietHoursEnd)

        viewModel.setQuietPet(true)
        viewModel.setReduceMotion(true)
        val toggles = viewModel.uiState.first { it.quietPet && it.reduceMotion }
        assertTrue(toggles.quietPet)
        assertTrue(toggles.reduceMotion)

        viewModel.setRemindersEnabled(false)
        val disabled = viewModel.uiState.first { !it.remindersEnabled }
        assertFalse(disabled.remindersEnabled)
        collectJob.cancel()
    }

    @Test
    fun `backup inspect shows preview and confirm restores data`() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        val collectJob = backgroundScope.launch(testDispatcher) { viewModel.uiState.collect {} }

        val exported = viewModel.buildExportJson()
        viewModel.onBackupEvent(
            SettingsBackupEvent.InspectStream(exported.byteInputStream(Charsets.UTF_8)),
        )

        val previewState = viewModel.uiState.first { it.backupPreview != null }
        assertEquals(0, previewState.backupPreview?.taskCount)

        viewModel.onBackupEvent(SettingsBackupEvent.ConfirmImport)
        val restoredState = viewModel.uiState.first {
            it.backupPreview == null && it.backupMessage == BackupStatusMessage.ImportSuccess
        }
        assertEquals(BackupStatusMessage.ImportSuccess, restoredState.backupMessage)
        collectJob.cancel()
    }
}
