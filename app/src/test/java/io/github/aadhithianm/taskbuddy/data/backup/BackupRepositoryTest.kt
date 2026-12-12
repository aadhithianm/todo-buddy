package io.github.aadhithianm.taskbuddy.data.backup

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.aadhithianm.taskbuddy.core.time.TimeProvider
import io.github.aadhithianm.taskbuddy.data.local.TaskBuddyDatabase
import io.github.aadhithianm.taskbuddy.data.local.entity.Category
import io.github.aadhithianm.taskbuddy.data.local.entity.DayRecord
import io.github.aadhithianm.taskbuddy.data.local.entity.DayStatus
import io.github.aadhithianm.taskbuddy.data.local.entity.Habit
import io.github.aadhithianm.taskbuddy.data.local.entity.HabitKind
import io.github.aadhithianm.taskbuddy.data.local.entity.HabitLog
import io.github.aadhithianm.taskbuddy.data.local.entity.StreakState
import io.github.aadhithianm.taskbuddy.data.local.entity.Task
import io.github.aadhithianm.taskbuddy.data.local.entity.TaskPriority
import io.github.aadhithianm.taskbuddy.data.repository.DarkModePreference
import io.github.aadhithianm.taskbuddy.data.repository.PreferencesRepository
import io.github.aadhithianm.taskbuddy.data.repository.StreakMode
import io.github.aadhithianm.taskbuddy.data.repository.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BackupRepositoryTest {
    private lateinit var database: TaskBuddyDatabase
    private lateinit var preferencesRepository: PreferencesRepository
    private lateinit var backupRepository: BackupRepository
    private var restoredCallbackCount = 0

    private val fixedInstant = Instant.parse("2026-12-11T10:15:30Z")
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
        val context: Context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, TaskBuddyDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        preferencesRepository = PreferencesRepository(InMemoryPreferencesDataStore())
        restoredCallbackCount = 0
        backupRepository = BackupRepository(
            database = database,
            preferencesRepository = preferencesRepository,
            timeProvider = timeProvider,
            onRestored = { restoredCallbackCount++ },
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    private data class SeededData(
        val category: Category,
        val task: Task,
        val habit: Habit,
        val habitLog: HabitLog,
        val dayRecord: DayRecord,
        val streakState: StreakState,
        val prefs: UserPreferences,
    )

    private suspend fun seedSampleData(): SeededData {
        val category = Category(1L, "Study", 0xFF6B5CE7, "book", sortOrder = 0, archived = false)
        val task = Task(
            id = 10L,
            title = "Lab report",
            notes = "Section 3",
            categoryId = 1L,
            priority = TaskPriority.HIGH,
            dueDate = LocalDate.of(2026, 12, 12),
            dueTime = LocalTime.of(14, 30),
            createdAt = fixedInstant,
        )
        val habit = Habit(
            id = 2L,
            name = "Drink Water",
            kind = HabitKind.WATER,
            dailyGoal = 8,
            unit = "glasses",
            wakeStart = LocalTime.of(8, 0),
            wakeEnd = LocalTime.of(21, 0),
            isPriority = true,
            enabled = true,
        )
        val habitLog = HabitLog(5L, 2L, LocalDate.of(2026, 12, 11), 5)
        val dayRecord = DayRecord(LocalDate.of(2026, 12, 10), true, true, DayStatus.COMPLETED)
        val streakState = StreakState(1, 7, 12, LocalDate.of(2026, 12, 10), true, 3)
        val prefs = UserPreferences(
            selectedPetId = "clover",
            petName = "Clover",
            streakMode = StreakMode.REST_DAY,
            restWeekday = DayOfWeek.SATURDAY,
            themeSeedColor = 0xFF9B72CF,
            fontKey = "nunito",
            darkMode = DarkModePreference.DARK,
            dynamicColorEnabled = false,
            maxPetNotificationsPerDay = 2,
            quietHoursStart = LocalTime.of(22, 30),
            quietHoursEnd = LocalTime.of(7, 30),
            dayStartHour = 4,
            reduceMotion = true,
            quietPet = true,
            onboardingCompleted = true,
        )
        database.categoryDao().insert(category)
        database.taskDao().insert(task)
        database.habitDao().insert(habit)
        database.habitLogDao().upsert(habitLog)
        database.dayRecordDao().upsert(dayRecord)
        database.streakStateDao().upsert(streakState)
        preferencesRepository.update { prefs }
        return SeededData(category, task, habit, habitLog, dayRecord, streakState, prefs)
    }

    @Test
    fun `export and import round-trip restores all tables and preferences`() = runTest {
        val seeded = seedSampleData()
        val exportedJson = backupRepository.exportJson()

        database.taskDao().observeAll().first().forEach { database.taskDao().deleteById(it.id) }
        database.categoryDao().deleteAll()
        database.categoryDao().insert(Category(99L, "Temp", 0xFF000000, "tag"))
        preferencesRepository.update { UserPreferences(selectedPetId = "pip", onboardingCompleted = false) }

        val parsed = backupRepository.parseAndValidate(exportedJson.toByteArray(Charsets.UTF_8))
        assertEquals(BACKUP_SCHEMA_VERSION, parsed.preview.schemaVersion)
        assertEquals(fixedInstant, parsed.preview.exportedAt)
        assertEquals(1, parsed.preview.categoryCount)
        assertEquals(1, parsed.preview.taskCount)
        assertEquals(1, parsed.preview.habitCount)
        assertEquals(1, parsed.preview.dayRecordCount)

        backupRepository.restore(parsed)

        assertEquals(listOf(seeded.category), database.categoryDao().getAll())
        assertEquals(listOf(seeded.task), database.taskDao().observeAll().first())
        assertEquals(listOf(seeded.habit), database.habitDao().getAll())
        assertEquals(listOf(seeded.habitLog), database.habitLogDao().getAll())
        assertEquals(listOf(seeded.dayRecord), database.dayRecordDao().getAll())
        assertEquals(seeded.streakState, database.streakStateDao().get())
        assertEquals(seeded.prefs, preferencesRepository.preferences.first())
        assertEquals(1, restoredCallbackCount)
    }

    @Test(expected = BackupValidationException::class)
    fun `rejects unsupported schemaVersion`() = runTest {
        val validJson = backupRepository.exportJson()
        val mutated = JSONObject(validJson).put("schemaVersion", 99).toString()
        backupRepository.parseAndValidate(mutated.toByteArray(Charsets.UTF_8))
    }

    @Test(expected = BackupValidationException::class)
    fun `rejects backup exceeding 10 MB size cap`() {
        val oversized = ByteArray(MAX_BACKUP_SIZE_BYTES + 1) { ' '.code.toByte() }
        backupRepository.readAndValidate(ByteArrayInputStream(oversized))
    }

    @Test
    fun `rejects invalid foreign key reference without modifying database`() = runTest {
        val existingCategory = Category(
            id = 1L,
            name = "Existing",
            colorArgb = 0xFF6B5CE7,
            iconKey = "star",
        )
        database.categoryDao().insert(existingCategory)

        val validJson = backupRepository.exportJson()
        val root = JSONObject(validJson)
        root.getJSONArray("tasks").put(
            JSONObject().apply {
                put("id", 42L)
                put("title", "Orphan task")
                put("notes", "")
                put("categoryId", 999L)
                put("priority", "MEDIUM")
                put("dueDate", JSONObject.NULL)
                put("dueTime", JSONObject.NULL)
                put("isDone", false)
                put("doneAt", JSONObject.NULL)
                put("createdAt", fixedInstant.toString())
                put("repeatRule", JSONObject.NULL)
            },
        )

        val thrown = runCatching {
            backupRepository.parseAndValidate(root.toString().toByteArray(Charsets.UTF_8))
        }.exceptionOrNull()

        assertTrue(thrown is BackupValidationException)
        assertEquals(listOf(existingCategory), database.categoryDao().getAll())
    }
}
