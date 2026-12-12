package io.github.aadhithianm.taskbuddy.data.local

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import io.github.aadhithianm.taskbuddy.data.local.entity.DayRecord
import io.github.aadhithianm.taskbuddy.data.local.entity.DayStatus
import io.github.aadhithianm.taskbuddy.data.local.entity.Habit
import io.github.aadhithianm.taskbuddy.data.local.entity.HabitKind
import io.github.aadhithianm.taskbuddy.data.local.entity.HabitLog
import io.github.aadhithianm.taskbuddy.data.local.entity.StreakState
import io.github.aadhithianm.taskbuddy.data.local.entity.SubtaskEntity
import io.github.aadhithianm.taskbuddy.data.local.entity.Task
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TaskBuddyDatabaseSchemaTest {
    private lateinit var context: Context
    private lateinit var database: TaskBuddyDatabase

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, TaskBuddyDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `exported schema v2 contains all expected tables including subtasks`() {
        val schemaFile = File("schemas/${TaskBuddyDatabase::class.java.name}/2.json")
        assertTrue("Expected exported schema at ${schemaFile.absolutePath}", schemaFile.exists())
        val schemaJson = schemaFile.readText()
        val root = JSONObject(schemaJson)
        val db = root.getJSONObject("database")
        assertEquals(2, db.getInt("version"))

        val entities = db.getJSONArray("entities")
        val tableNames = (0 until entities.length())
            .map { entities.getJSONObject(it).getString("tableName") }
            .toSet()

        assertEquals(
            setOf("categories", "tasks", "subtasks", "habits", "habit_logs", "day_records", "streak_state"),
            tableNames,
        )
    }

    @Test
    fun `migration 1 to 2 creates subtasks table with cascade foreign key`() = runTest {
        val dbName = "migration-test-1-2"
        context.deleteDatabase(dbName)
        val v1Schema = JSONObject(File("schemas/${TaskBuddyDatabase::class.java.name}/1.json").readText())
        val v1Entities = v1Schema.getJSONObject("database").getJSONArray("entities")
        val v1OpenHelper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(
                    object : SupportSQLiteOpenHelper.Callback(1) {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            for (i in 0 until v1Entities.length()) {
                                val entity = v1Entities.getJSONObject(i)
                                val tableName = entity.getString("tableName")
                                val createSql = entity.getString("createSql").replace("\${TABLE_NAME}", tableName)
                                db.execSQL(createSql)
                                val indices = entity.optJSONArray("indices") ?: continue
                                for (j in 0 until indices.length()) {
                                    val idxSql = indices.getJSONObject(j)
                                        .getString("createSql")
                                        .replace("\${TABLE_NAME}", tableName)
                                    db.execSQL(idxSql)
                                }
                            }
                            db.execSQL(
                                "INSERT INTO tasks (id, title, notes, categoryId, priority, dueDate, dueTime, " +
                                    "isDone, doneAt, createdAt, repeatRule) " +
                                    "VALUES (10, 'Migrated task', '', NULL, 'MEDIUM', NULL, NULL, 0, NULL, 1000, NULL)",
                            )
                        }

                        override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                    },
                )
                .build(),
        )
        v1OpenHelper.writableDatabase.close()
        v1OpenHelper.close()

        val migratedDb = Room.databaseBuilder(context, TaskBuddyDatabase::class.java, dbName)
            .addMigrations(TaskBuddyDatabase.MIGRATION_1_2)
            .allowMainThreadQueries()
            .build()
        try {
            val task = migratedDb.taskDao().getById(10L)
            assertNotNull(task)
            assertEquals("Migrated task", task?.title)

            val subId = migratedDb.subtaskDao().insert(
                SubtaskEntity(taskId = 10L, title = "Step 1", isDone = false, sortOrder = 0),
            )
            assertEquals(1, migratedDb.subtaskDao().getByTaskId(10L).size)
            assertNotNull(migratedDb.subtaskDao().getById(subId))

            migratedDb.taskDao().deleteById(10L)
            assertTrue(migratedDb.subtaskDao().getByTaskId(10L).isEmpty())
        } finally {
            migratedDb.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun `habit habitLog dayRecord and streakState round trip with converters`() = runTest {
        val habitId = database.habitDao().insert(
            Habit(
                name = "Drink water",
                kind = HabitKind.WATER,
                dailyGoal = 8,
                unit = "glasses",
                wakeStart = LocalTime.of(7, 30),
                wakeEnd = LocalTime.of(22, 0),
                isPriority = true,
                enabled = true,
            ),
        )
        val today = LocalDate.of(2026, 12, 11)
        database.habitLogDao().upsert(HabitLog(habitId = habitId, date = today, count = 5))

        val loadedHabit = database.habitDao().getById(habitId)
        assertNotNull(loadedHabit)
        assertEquals(HabitKind.WATER, loadedHabit?.kind)
        assertEquals(LocalTime.of(7, 30), loadedHabit?.wakeStart)

        val log = database.habitLogDao().getForHabitOnDate(habitId, today)
        assertEquals(5, log?.count)

        database.habitDao().delete(loadedHabit!!)
        assertNull(database.habitLogDao().getForHabitOnDate(habitId, today))

        val dayRecord = DayRecord(
            date = today,
            opened = true,
            prioritySatisfied = true,
            status = DayStatus.COMPLETED,
        )
        database.dayRecordDao().upsert(dayRecord)
        assertEquals(dayRecord, database.dayRecordDao().getByDate(today))

        val streakState = StreakState(
            id = 1,
            current = 4,
            best = 9,
            lastEvaluatedDate = today.minusDays(1),
            graceAvailable = false,
            graceProgress = 3,
        )
        database.streakStateDao().upsert(streakState)
        assertEquals(streakState, database.streakStateDao().observe().first())
        assertTrue(database.streakStateDao().get()?.current == 4)
    }
}
