package io.github.aadhithianm.taskbuddy.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.aadhithianm.taskbuddy.core.time.TimeProvider
import io.github.aadhithianm.taskbuddy.data.local.TaskBuddyDatabase
import io.github.aadhithianm.taskbuddy.data.local.entity.DayStatus
import io.github.aadhithianm.taskbuddy.data.local.entity.Habit
import io.github.aadhithianm.taskbuddy.data.local.entity.HabitKind
import io.github.aadhithianm.taskbuddy.data.local.entity.TaskPriority
import io.github.aadhithianm.taskbuddy.engine.StreakEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class StreakRepositoryTest {
    private class MutableClock(
        private var currentInstant: Instant,
        private val zoneId: ZoneId = ZoneOffset.UTC,
    ) : Clock() {
        fun setInstant(instant: Instant) {
            currentInstant = instant
        }

        override fun getZone(): ZoneId = zoneId
        override fun withZone(zone: ZoneId): Clock = MutableClock(currentInstant, zone)
        override fun instant(): Instant = currentInstant
    }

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

    private lateinit var database: TaskBuddyDatabase
    private lateinit var mutableClock: MutableClock
    private lateinit var preferencesRepository: PreferencesRepository
    private lateinit var taskRepository: TaskRepository
    private lateinit var habitRepository: HabitRepository
    private lateinit var streakRepository: StreakRepository

    @Before
    fun setUp() {
        val context: Context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, TaskBuddyDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        mutableClock = MutableClock(Instant.parse("2026-12-10T10:00:00Z"))
        val timeProvider = TimeProvider(mutableClock)
        preferencesRepository = PreferencesRepository(InMemoryPreferencesDataStore())
        taskRepository = TaskRepository(database.taskDao(), timeProvider)
        habitRepository = HabitRepository(database.habitDao(), database.habitLogDao(), timeProvider)
        streakRepository = StreakRepository(
            database = database,
            preferencesRepository = preferencesRepository,
            streakEngine = StreakEngine(mutableClock, ZoneOffset.UTC),
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `first open marks today pending and next day evaluates yesterday as completed`() = runTest {
        streakRepository.recordAppOpened()
        val dec10Record = streakRepository.observeTodayRecord().first()
        assertEquals(DayStatus.PENDING, dec10Record?.status)
        assertTrue(dec10Record?.opened == true)
        assertTrue(dec10Record?.prioritySatisfied == true)

        // Advance to Dec 11
        mutableClock.setInstant(Instant.parse("2026-12-11T09:00:00Z"))
        val summary = streakRepository.recordAppOpened()
        assertEquals(1, summary.state.current)
        assertEquals(1, summary.state.best)
        assertEquals(LocalDate.of(2026, 12, 10), summary.state.lastEvaluatedDate)
        assertEquals(DayStatus.COMPLETED, summary.evaluatedDays.single().status)
    }

    @Test
    fun `task completed after midnight does not satisfy previous day`() = runTest {
        val dec10 = LocalDate.of(2026, 12, 10)
        val taskId = taskRepository.createTask(
            NewTaskInput(
                title = "Submit lab report",
                priority = TaskPriority.HIGH,
                dueDate = dec10,
            ),
        )
        streakRepository.recordAppOpened()
        assertFalse(streakRepository.observeTodayRecord().first()?.prioritySatisfied == true)

        // Advance past midnight to Dec 11 00:05 and complete the task
        mutableClock.setInstant(Instant.parse("2026-12-11T00:05:00Z"))
        taskRepository.toggleTaskDone(taskId)

        // Evaluate Dec 10 in STRICT mode
        preferencesRepository.update { it.copy(streakMode = StreakMode.STRICT) }
        val summary = streakRepository.evaluatePendingDays()
        assertEquals(DayStatus.BROKEN, summary.evaluatedDays.single().status)
        assertEquals(0, summary.state.current)
    }

    @Test
    fun `priority habit must meet goal for day to be completed`() = runTest {
        val dec10 = LocalDate.of(2026, 12, 10)
        val habitId = habitRepository.createHabit(
            Habit(
                name = "Study block",
                kind = HabitKind.CUSTOM,
                dailyGoal = 2,
                unit = "sessions",
                wakeStart = LocalTime.of(8, 0),
                wakeEnd = LocalTime.of(22, 0),
                isPriority = true,
            ),
        )
        streakRepository.recordAppOpened()
        assertFalse(streakRepository.observeTodayRecord().first()?.prioritySatisfied == true)

        habitRepository.setHabitCount(habitId, count = 2, date = dec10)
        val refreshed = streakRepository.refreshTodayProgress()
        assertTrue(refreshed.prioritySatisfied)
        assertEquals(DayStatus.PENDING, refreshed.status)

        mutableClock.setInstant(Instant.parse("2026-12-11T09:00:00Z"))
        val summary = streakRepository.evaluatePendingDays()
        assertEquals(DayStatus.COMPLETED, summary.evaluatedDays.single().status)
        assertEquals(1, summary.state.current)
    }

    @Test
    fun `scheduleRestWeekdayChange takes effect next Monday and promotes after effective date`() = runTest {
        // 2026-12-10 is Thursday; next Monday is 2026-12-14
        streakRepository.scheduleRestWeekdayChange(DayOfWeek.WEDNESDAY)
        val prefsBefore = preferencesRepository.preferences.first()
        assertEquals(DayOfWeek.SUNDAY, prefsBefore.restWeekday)
        assertEquals(DayOfWeek.WEDNESDAY, prefsBefore.pendingRestWeekday)
        assertEquals(LocalDate.of(2026, 12, 14), prefsBefore.pendingRestWeekdayEffectiveDate)

        // Advance to Monday 2026-12-14 and evaluate
        mutableClock.setInstant(Instant.parse("2026-12-14T08:00:00Z"))
        streakRepository.evaluatePendingDays()
        val prefsAfter = preferencesRepository.preferences.first()
        assertEquals(DayOfWeek.WEDNESDAY, prefsAfter.restWeekday)
        assertNull(prefsAfter.pendingRestWeekday)
        assertNull(prefsAfter.pendingRestWeekdayEffectiveDate)
    }
}
