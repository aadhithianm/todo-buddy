package io.github.aadhithianm.taskbuddy.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.aadhithianm.taskbuddy.core.time.TimeProvider
import io.github.aadhithianm.taskbuddy.data.local.TaskBuddyDatabase
import io.github.aadhithianm.taskbuddy.data.local.entity.TaskPriority
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TaskRepositoryTest {
    private lateinit var database: TaskBuddyDatabase
    private lateinit var taskRepository: TaskRepository
    private lateinit var categoryRepository: CategoryRepository
    private val fixedInstant = Instant.parse("2026-12-11T10:00:00Z")
    private val timeProvider = TimeProvider(Clock.fixed(fixedInstant, ZoneOffset.UTC))

    @Before
    fun setUp() {
        val context: Context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, TaskBuddyDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        taskRepository = TaskRepository(database.taskDao(), timeProvider)
        categoryRepository = CategoryRepository(database.categoryDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `supports unlimited tasks without cap`() = runTest {
        repeat(150) { index ->
            taskRepository.createTask(NewTaskInput(title = "Task $index"))
        }

        val allTasks = taskRepository.observeAllTasks().first()
        assertEquals(150, allTasks.size)
    }

    @Test
    fun `orders tasks by completion priority and due date time`() = runTest {
        val today = LocalDate.of(2026, 12, 11)
        val lowId = taskRepository.createTask(
            NewTaskInput(
                title = "Low",
                priority = TaskPriority.LOW,
                dueDate = today,
            ),
        )
        val highId = taskRepository.createTask(
            NewTaskInput(
                title = "High",
                priority = TaskPriority.HIGH,
                dueDate = today,
                dueTime = LocalTime.of(14, 0),
            ),
        )
        val medId = taskRepository.createTask(
            NewTaskInput(
                title = "Medium",
                priority = TaskPriority.MEDIUM,
                dueDate = today,
            ),
        )

        val orderedBeforeDone = taskRepository.observeAllTasks().first()
        assertEquals(listOf(highId, medId, lowId), orderedBeforeDone.map { it.id })

        assertTrue(taskRepository.toggleTaskDone(highId))
        val orderedAfterDone = taskRepository.observeAllTasks().first()
        assertEquals(listOf(medId, lowId, highId), orderedAfterDone.map { it.id })
        assertEquals(fixedInstant, orderedAfterDone.last().doneAt)

        assertTrue(taskRepository.toggleTaskDone(highId))
        assertNull(taskRepository.getTaskById(highId)?.doneAt)
        assertFalse(taskRepository.toggleTaskDone(9999L))
    }

    @Test
    fun `filters by category and due date and clears categoryId on category delete`() = runTest {
        val catId = categoryRepository.createCategory(
            name = "Study",
            colorArgb = 0xFF3366FF,
            iconKey = "book",
        )
        val dueToday = LocalDate.of(2026, 12, 11)
        val taskId = taskRepository.createTask(
            NewTaskInput(
                title = "Read chapter 4",
                notes = "Pages 40-60",
                categoryId = catId,
                priority = TaskPriority.HIGH,
                dueDate = dueToday,
                dueTime = LocalTime.of(18, 30),
            ),
        )
        taskRepository.createTask(NewTaskInput(title = "Unscheduled task"))

        assertEquals(1, taskRepository.observeTasksByCategory(catId).first().size)
        assertEquals(1, taskRepository.observeTasksDueOn(dueToday).first().size)

        val category = categoryRepository.getCategoryById(catId)!!
        categoryRepository.deleteCategory(category)

        val updatedTask = taskRepository.getTaskById(taskId)
        assertNotNull(updatedTask)
        assertNull(updatedTask?.categoryId)
    }

    @Test
    fun `delete and undo restores task intact`() = runTest {
        val catId = categoryRepository.createCategory("Exams", 0xFFFF5500, "school")
        val taskId = taskRepository.createTask(
            NewTaskInput(
                title = "Submit lab report",
                notes = "PDF upload",
                categoryId = catId,
                priority = TaskPriority.HIGH,
                dueDate = LocalDate.of(2026, 12, 12),
                dueTime = LocalTime.of(23, 59),
                repeatRule = "WEEKLY",
            ),
        )
        val original = taskRepository.getTaskById(taskId)!!

        val deleted = taskRepository.deleteTask(taskId)
        assertEquals(original, deleted)
        assertNull(taskRepository.getTaskById(taskId))
        assertEquals(original, taskRepository.lastDeletedTask.value)

        val restoredId = taskRepository.undoLastDelete()
        assertEquals(taskId, restoredId)
        assertNull(taskRepository.lastDeletedTask.value)
        assertEquals(original, taskRepository.getTaskById(taskId))
    }

    @Test
    fun `delete missing task and undo when empty return null`() = runTest {
        assertNull(taskRepository.deleteTask(404L))
        assertNull(taskRepository.undoLastDelete())

        val id = taskRepository.createTask(NewTaskInput("Temp"))
        taskRepository.deleteTask(id)
        taskRepository.clearUndo()
        assertNull(taskRepository.lastDeletedTask.value)
        assertNull(taskRepository.undoLastDelete())
    }

    @Test
    fun `updateTask persists changes and blank title throws`() = runTest {
        val id = taskRepository.createTask(NewTaskInput("  Draft essay  "))
        val created = taskRepository.getTaskById(id)!!
        assertEquals("Draft essay", created.title)

        taskRepository.updateTask(created.copy(title = "  Final essay  ", priority = TaskPriority.HIGH))
        val updated = taskRepository.getTaskById(id)!!
        assertEquals("Final essay", updated.title)
        assertEquals(TaskPriority.HIGH, updated.priority)

        val blankCreate = runCatching { taskRepository.createTask(NewTaskInput("   ")) }
        assertTrue(blankCreate.exceptionOrNull() is IllegalArgumentException)

        val blankUpdate = runCatching { taskRepository.updateTask(updated.copy(title = " ")) }
        assertTrue(blankUpdate.exceptionOrNull() is IllegalArgumentException)
    }
}
