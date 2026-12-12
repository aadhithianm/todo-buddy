package io.github.aadhithianm.taskbuddy.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.aadhithianm.taskbuddy.core.time.TimeProvider
import io.github.aadhithianm.taskbuddy.data.local.TaskBuddyDatabase
import io.github.aadhithianm.taskbuddy.data.local.entity.Habit
import io.github.aadhithianm.taskbuddy.data.local.entity.HabitKind
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HabitRepositoryTest {
    private lateinit var database: TaskBuddyDatabase
    private lateinit var repository: HabitRepository
    private val fixedInstant = Instant.parse("2026-12-11T10:00:00Z")
    private val timeProvider = TimeProvider(Clock.fixed(fixedInstant, ZoneOffset.UTC))

    @Before
    fun setUp() {
        val context: Context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, TaskBuddyDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = HabitRepository(
            habitDao = database.habitDao(),
            habitLogDao = database.habitLogDao(),
            timeProvider = timeProvider,
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `ensureDefaultWaterHabit seeds once and is idempotent`() = runTest {
        val firstSeed = repository.ensureDefaultWaterHabit()
        val secondSeed = repository.ensureDefaultWaterHabit()

        assertEquals(firstSeed.id, secondSeed.id)
        assertEquals(HabitKind.WATER, firstSeed.kind)
        assertEquals(HabitRepository.DEFAULT_WATER_GOAL, firstSeed.dailyGoal)
        assertEquals(1, repository.observeAllHabits().first().size)
    }

    @Test
    fun `logWater increments and clamps at zero`() = runTest {
        val log1 = repository.logWater(delta = 2)
        assertEquals(2, log1.count)

        val log2 = repository.logWater(delta = 1)
        assertEquals(3, log2.count)

        val log3 = repository.logWater(delta = -10)
        assertEquals(0, log3.count)

        val observed = repository.observeTodayWaterLog().first()
        assertNotNull(observed)
        assertEquals(0, observed?.count)
    }

    @Test
    fun `supports custom habits and setHabitCount`() = runTest {
        val customId = repository.createHabit(
            Habit(
                name = "Read 20 pages",
                kind = HabitKind.CUSTOM,
                dailyGoal = 1,
                unit = "session",
                wakeStart = LocalTime.of(9, 0),
                wakeEnd = LocalTime.of(21, 0),
                isPriority = true,
            ),
        )
        val date = LocalDate.of(2026, 12, 11)
        val log = repository.setHabitCount(customId, count = 1, date = date)
        assertEquals(1, log.count)
        assertEquals(1, repository.observeLogForHabitOnDate(customId, date).first()?.count)
    }
}
