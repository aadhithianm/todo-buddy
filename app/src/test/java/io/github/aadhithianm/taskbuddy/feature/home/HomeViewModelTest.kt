package io.github.aadhithianm.taskbuddy.feature.home

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.aadhithianm.taskbuddy.core.time.TimeProvider
import io.github.aadhithianm.taskbuddy.data.local.TaskBuddyDatabase
import io.github.aadhithianm.taskbuddy.data.local.entity.DayRecord
import io.github.aadhithianm.taskbuddy.data.local.entity.DayStatus
import io.github.aadhithianm.taskbuddy.data.local.entity.StreakState
import io.github.aadhithianm.taskbuddy.data.local.entity.TaskPriority
import io.github.aadhithianm.taskbuddy.data.repository.CategoryRepository
import io.github.aadhithianm.taskbuddy.data.repository.NewTaskInput
import io.github.aadhithianm.taskbuddy.data.repository.PreferencesRepository
import io.github.aadhithianm.taskbuddy.data.repository.StreakRepository
import io.github.aadhithianm.taskbuddy.data.repository.TaskRepository
import io.github.aadhithianm.taskbuddy.engine.PetEmotion
import io.github.aadhithianm.taskbuddy.engine.PetEvent
import io.github.aadhithianm.taskbuddy.engine.PetMessageEngine
import io.github.aadhithianm.taskbuddy.engine.PetMessageKey
import io.github.aadhithianm.taskbuddy.engine.PetMoodEngine
import io.github.aadhithianm.taskbuddy.engine.PetPersonality
import io.github.aadhithianm.taskbuddy.engine.PetRosterEntry
import io.github.aadhithianm.taskbuddy.engine.StreakEngine
import io.github.aadhithianm.taskbuddy.feature.pet.PetDependencies
import io.github.aadhithianm.taskbuddy.feature.pet.PetReactionType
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HomeViewModelTest {
    private lateinit var database: TaskBuddyDatabase
    private lateinit var taskRepository: TaskRepository
    private lateinit var categoryRepository: CategoryRepository
    private lateinit var preferencesRepository: PreferencesRepository
    private lateinit var streakRepository: StreakRepository
    private lateinit var testDispatcher: TestDispatcher
    private lateinit var viewModelStore: ViewModelStore

    private val fixedInstant = Instant.parse("2026-12-11T09:30:00Z")
    private val fixedToday = LocalDate.of(2026, 12, 11)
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
        database = Room.inMemoryDatabaseBuilder(context, TaskBuddyDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        taskRepository = TaskRepository(database.taskDao(), timeProvider)
        categoryRepository = CategoryRepository(database.categoryDao())
        preferencesRepository = PreferencesRepository(InMemoryPreferencesDataStore())
        streakRepository = StreakRepository(
            database = database,
            preferencesRepository = preferencesRepository,
            streakEngine = StreakEngine(clock = timeProvider.clock, zoneId = timeProvider.zone()),
        )
    }

    @After
    fun tearDown() {
        viewModelStore.clear()
        database.close()
        Dispatchers.resetMain()
    }

    private fun createViewModel(provider: TimeProvider = timeProvider): HomeViewModel {
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = HomeViewModel(
                repositories = HomeRepositories(
                    tasks = taskRepository,
                    categories = categoryRepository,
                    preferences = preferencesRepository,
                    streaks = streakRepository,
                ),
                timeProvider = provider,
            ) as T
        }
        return ViewModelProvider(viewModelStore, factory)[HomeViewModel::class.java]
    }

    @Test
    fun `greetingPeriodFor maps morning afternoon and evening hours`() {
        assertEquals(HomeGreetingPeriod.MORNING, greetingPeriodFor(LocalTime.of(5, 0)))
        assertEquals(HomeGreetingPeriod.MORNING, greetingPeriodFor(LocalTime.of(11, 59)))
        assertEquals(HomeGreetingPeriod.AFTERNOON, greetingPeriodFor(LocalTime.of(12, 0)))
        assertEquals(HomeGreetingPeriod.AFTERNOON, greetingPeriodFor(LocalTime.of(16, 59)))
        assertEquals(HomeGreetingPeriod.EVENING, greetingPeriodFor(LocalTime.of(17, 0)))
        assertEquals(HomeGreetingPeriod.EVENING, greetingPeriodFor(LocalTime.of(2, 0)))
    }

    @Test
    fun `empty state exposes greeting streak placeholder and pet name`() = runTest {
        preferencesRepository.update { it.copy(petName = "Mochi") }
        val viewModel = createViewModel()
        val collectJob = backgroundScope.launch(testDispatcher) {
            viewModel.uiState.collect {}
        }

        val state = viewModel.uiState.first { it.petName == "Mochi" }
        assertEquals(HomeGreetingPeriod.MORNING, state.greetingPeriod)
        assertEquals(0, state.streakDays)
        assertEquals(0, state.progress.totalCount)
        assertEquals(0, state.progress.completedCount)
        assertEquals(HomePetPrompt.Empty, state.petPrompt)
        assertTrue(state.isEmpty)
        collectJob.cancel()
    }

    @Test
    fun `pins high priority tasks and groups remaining today tasks by category`() = runTest {
        val studyId = categoryRepository.createCategory("Study", 0xFF6B5CE7, "book", sortOrder = 0)
        val lifeId = categoryRepository.createCategory("Life", 0xFFF4A261, "home", sortOrder = 1)

        val priorityId = taskRepository.createTask(
            NewTaskInput("Lab report", categoryId = studyId, priority = TaskPriority.HIGH, dueDate = fixedToday),
        )
        val studyTaskId = taskRepository.createTask(
            NewTaskInput("Read chapter 4", categoryId = studyId, priority = TaskPriority.MEDIUM, dueDate = fixedToday),
        )
        val overdueTaskId = taskRepository.createTask(
            NewTaskInput(
                title = "Pay dorm fee",
                categoryId = lifeId,
                priority = TaskPriority.LOW,
                dueDate = fixedToday.minusDays(1),
            ),
        )
        val uncategorizedId = taskRepository.createTask(NewTaskInput("Stretch", priority = TaskPriority.LOW))
        taskRepository.createTask(
            NewTaskInput(
                title = "Next week exam",
                categoryId = studyId,
                priority = TaskPriority.HIGH,
                dueDate = fixedToday.plusDays(3),
            ),
        )

        val viewModel = createViewModel()
        val collectJob = backgroundScope.launch(testDispatcher) { viewModel.uiState.collect {} }

        val state = viewModel.uiState.first { it.progress.totalCount == 4 }
        assertFalse(state.isEmpty)
        assertEquals(listOf(priorityId), state.priorityTasks.map { it.task.id })
        assertEquals(HomePetPrompt.PriorityRemaining(1), state.petPrompt)
        assertEquals(3, state.categoryGroups.size)
        assertEquals(listOf(studyTaskId), state.categoryGroups[0].tasks.map { it.task.id })
        assertEquals(listOf(overdueTaskId), state.categoryGroups[1].tasks.map { it.task.id })
        assertTrue(state.categoryGroups[1].tasks.first().isOverdue)
        assertNull(state.categoryGroups[2].categoryName)
        assertEquals(listOf(uncategorizedId), state.categoryGroups[2].tasks.map { it.task.id })
        collectJob.cancel()
    }

    @Test
    fun `toggleTaskDone updates progress and pet prompt`() = runTest {
        val taskId = taskRepository.createTask(
            NewTaskInput(
                title = "Submit assignment",
                priority = TaskPriority.MEDIUM,
                dueDate = fixedToday,
            ),
        )
        val viewModel = createViewModel()
        val collectJob = backgroundScope.launch(testDispatcher) {
            viewModel.uiState.collect {}
        }

        val beforeToggle = viewModel.uiState.first { it.progress.totalCount == 1 }
        assertEquals(0, beforeToggle.progress.completedCount)
        assertEquals(HomePetPrompt.TasksRemaining(1), beforeToggle.petPrompt)

        viewModel.toggleTaskDone(taskId)
        val afterToggle = viewModel.uiState.first { it.progress.completedCount == 1 }
        assertEquals(1f, afterToggle.progress.fraction)
        assertEquals(HomePetPrompt.AllDone, afterToggle.petPrompt)
        collectJob.cancel()
    }

    @Test
    fun `deleteTask and undoDelete restore task and clear undo state`() = runTest {
        val taskId = taskRepository.createTask(
            NewTaskInput(
                title = "Buy notebooks",
                priority = TaskPriority.MEDIUM,
                dueDate = fixedToday,
            ),
        )
        val viewModel = createViewModel()
        val collectJob = backgroundScope.launch(testDispatcher) {
            viewModel.uiState.collect {}
        }

        viewModel.uiState.first { it.progress.totalCount == 1 }

        viewModel.deleteTask(taskId)
        val afterDelete = viewModel.uiState.first { it.isEmpty }
        assertNotNull(afterDelete.deletedTaskForUndo)
        assertEquals("Buy notebooks", afterDelete.deletedTaskForUndo?.title)

        viewModel.undoDelete()
        val afterUndo = viewModel.uiState.first { !it.isEmpty }
        assertNull(afterUndo.deletedTaskForUndo)
        assertEquals(1, afterUndo.progress.totalCount)
        collectJob.cancel()
    }

    @Test
    fun `completing task and tapping pet trigger pet reactions and enforce 90s bubble cap`() = runTest {
        val roster = listOf(
            PetRosterEntry(
                id = "mochi",
                displayName = "Mochi",
                species = "Cat",
                defaultName = "Mochi",
                personality = PetPersonality.CHEERY,
                riveAssetPath = "pets/mochi.riv",
            ),
        )
        val messages = mapOf(
            PetMessageKey(PetEvent.TaskCompleted().key, PetEmotion.PROUD, PetPersonality.CHEERY) to listOf(
                "Nice work on {taskTitle}!",
            ),
            PetMessageKey(PetEvent.PetTapped.key, PetEmotion.HAPPY, PetPersonality.CHEERY) to listOf(
                "Hi there!",
            ),
            PetMessageKey(PetEvent.PetLongPressed.key, PetEmotion.PROUD, PetPersonality.CHEERY) to listOf(
                "Purr!",
            ),
        )
        val viewModel = HomeViewModel(
            repositories = HomeRepositories(
                tasks = taskRepository,
                categories = categoryRepository,
                preferences = preferencesRepository,
                streaks = streakRepository,
            ),
            timeProvider = timeProvider,
            petDeps = PetDependencies(
                roster = roster,
                moodEngine = PetMoodEngine(clock = timeProvider.clock),
                messageEngine = PetMessageEngine(messagesByKey = messages, clock = timeProvider.clock),
            ),
        )
        val taskId = taskRepository.createTask(
            NewTaskInput(title = "Read notes", priority = TaskPriority.MEDIUM, dueDate = fixedToday),
        )
        val collectJob = backgroundScope.launch(testDispatcher) { viewModel.uiState.collect {} }
        viewModel.uiState.first { state ->
            state.progress.totalCount == 1 && state.dayRecords.any { it.date == fixedToday }
        }

        viewModel.toggleTaskDone(taskId)
        val afterComplete = viewModel.uiState.first { it.petReactionSignal?.type == PetReactionType.CELEBRATE }
        assertEquals("Nice work on Read notes!", afterComplete.petBubbleMessage)
        assertEquals(PetEmotion.EXCITED, afterComplete.petEmotion)

        // Within 90s cooldown, tapping still reacts but preserves existing bubble instead of replacing
        viewModel.onPetTapped()
        val afterTap = viewModel.uiState.first { it.petReactionSignal?.type == PetReactionType.TAP }
        assertEquals(PetEmotion.HAPPY, afterTap.petEmotion)
        assertEquals("Nice work on Read notes!", afterTap.petBubbleMessage)

        viewModel.onPetLongPressed()
        val afterLongPress = viewModel.uiState.first { it.petReactionSignal?.type == PetReactionType.LONG_PRESS }
        assertEquals(PetEmotion.PROUD, afterLongPress.petEmotion)
        collectJob.cancel()
    }

    @Test
    fun `init records app open and exposes real streak days and graced mood`() = runTest {
        val twoDaysAgo = fixedToday.minusDays(2)
        database.streakStateDao().upsert(
            StreakState(
                current = 4,
                best = 4,
                lastEvaluatedDate = twoDaysAgo,
                graceAvailable = true,
            ),
        )
        database.dayRecordDao().upsert(
            DayRecord(date = twoDaysAgo, opened = true, prioritySatisfied = true, status = DayStatus.COMPLETED),
        )

        val viewModel = createViewModel()
        val collectJob = backgroundScope.launch(testDispatcher) { viewModel.uiState.collect {} }

        val state = viewModel.uiState.first {
            it.streakDays == 4 && it.petEmotion == PetEmotion.SAD && !it.streakState.graceAvailable
        }
        assertEquals(4, state.streakDays)
        assertEquals(PetEmotion.SAD, state.petEmotion)
        assertFalse(state.streakState.graceAvailable)
        collectJob.cancel()
    }
}
