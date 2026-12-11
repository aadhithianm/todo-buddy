package io.github.aadhithianm.taskbuddy.feature.tasks

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.aadhithianm.taskbuddy.core.time.TimeProvider
import io.github.aadhithianm.taskbuddy.data.local.TaskBuddyDatabase
import io.github.aadhithianm.taskbuddy.data.local.entity.TaskPriority
import io.github.aadhithianm.taskbuddy.data.repository.CategoryRepository
import io.github.aadhithianm.taskbuddy.data.repository.NewTaskInput
import io.github.aadhithianm.taskbuddy.data.repository.TaskRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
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
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TasksViewModelTest {
    private lateinit var database: TaskBuddyDatabase
    private lateinit var taskRepository: TaskRepository
    private lateinit var categoryRepository: CategoryRepository
    private val fixedInstant = Instant.parse("2026-12-11T10:00:00Z")
    private val timeProvider = TimeProvider(Clock.fixed(fixedInstant, ZoneOffset.UTC))
    private val today = LocalDate.of(2026, 12, 11)

    @Before
    fun setUp() {
        Dispatchers.setMain(Dispatchers.Unconfined)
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
        Dispatchers.resetMain()
    }

    private suspend fun awaitState(
        viewModel: TasksViewModel,
        predicate: (TasksUiState) -> Boolean,
    ): TasksUiState = withTimeout(TIMEOUT_MS) {
        viewModel.uiState.first(predicate)
    }

    @Test
    fun `groups tasks into Today Tomorrow Upcoming and Done`() = runBlocking {
        val viewModel = TasksViewModel(taskRepository, categoryRepository, timeProvider)
        val collectJob = launch { viewModel.uiState.collect {} }

        taskRepository.createTask(NewTaskInput(title = "Overdue", dueDate = today.minusDays(1)))
        taskRepository.createTask(NewTaskInput(title = "Due today", dueDate = today))
        taskRepository.createTask(NewTaskInput(title = "Due tomorrow", dueDate = today.plusDays(1)))
        taskRepository.createTask(NewTaskInput(title = "Next week", dueDate = today.plusDays(5)))
        taskRepository.createTask(NewTaskInput(title = "No date"))
        val doneId = taskRepository.createTask(NewTaskInput(title = "Finished", dueDate = today))
        taskRepository.toggleTaskDone(doneId)

        val state = awaitState(viewModel) { ui ->
            ui.sections.sumOf { it.tasks.size } == 6 &&
                ui.sections.any { it.group == TaskTimeGroup.DONE }
        }
        assertEquals(
            listOf(TaskTimeGroup.TODAY, TaskTimeGroup.TOMORROW, TaskTimeGroup.UPCOMING, TaskTimeGroup.DONE),
            state.sections.map { it.group },
        )
        assertEquals(2, state.sections[0].tasks.size)
        assertEquals(listOf("Due tomorrow"), state.sections[1].tasks.map { it.title })
        assertEquals(2, state.sections[2].tasks.size)
        assertEquals(listOf("Finished"), state.sections[3].tasks.map { it.title })

        collectJob.cancel()
    }

    @Test
    fun `filters by Priority tab Habits placeholder and Category chip`() = runBlocking {
        val studyId = categoryRepository.createCategory("Study", 0xFF6B5CE7, "star")
        val errandsId = categoryRepository.createCategory("Errands", 0xFFF4A261, "place")
        taskRepository.createTask(
            NewTaskInput(title = "Exam prep", categoryId = studyId, priority = TaskPriority.HIGH, dueDate = today),
        )
        taskRepository.createTask(
            NewTaskInput(title = "Buy milk", categoryId = errandsId, priority = TaskPriority.LOW, dueDate = today),
        )

        val viewModel = TasksViewModel(taskRepository, categoryRepository, timeProvider)
        val collectJob = launch { viewModel.uiState.collect {} }
        awaitState(viewModel) { it.sections.flatMap { s -> s.tasks }.size == 2 }

        viewModel.selectTab(TasksFilterTab.PRIORITY)
        val priorityState = awaitState(viewModel) { it.selectedTab == TasksFilterTab.PRIORITY }
        assertEquals(listOf("Exam prep"), priorityState.sections.flatMap { it.tasks }.map { it.title })

        viewModel.selectTab(TasksFilterTab.HABITS)
        val habitsState = awaitState(viewModel) { it.selectedTab == TasksFilterTab.HABITS }
        assertTrue(habitsState.sections.isEmpty())

        viewModel.selectTab(TasksFilterTab.ALL)
        viewModel.selectCategory(errandsId)
        val categoryState = awaitState(viewModel) {
            it.selectedTab == TasksFilterTab.ALL && it.selectedCategoryId == errandsId
        }
        assertEquals(listOf("Buy milk"), categoryState.sections.flatMap { it.tasks }.map { it.title })

        viewModel.selectCategory(errandsId)
        val clearedState = awaitState(viewModel) { it.selectedCategoryId == null }
        assertNull(clearedState.selectedCategoryId)
        assertEquals(2, clearedState.sections.flatMap { it.tasks }.size)

        collectJob.cancel()
    }

    @Test
    fun `creates edits toggles deletes and undoes tasks`() = runBlocking {
        val viewModel = TasksViewModel(taskRepository, categoryRepository, timeProvider)
        val collectJob = launch { viewModel.uiState.collect {} }

        viewModel.openNewTaskEditor()
        val opened = awaitState(viewModel) { it.isEditorOpen }
        assertTrue(opened.isEditorOpen)

        viewModel.saveTask(
            TaskDraft(
                title = "  Write lab report  ",
                notes = "  Section 2  ",
                categoryId = null,
                priority = TaskPriority.HIGH,
                dueDate = today,
                dueTime = LocalTime.of(16, 30),
            ),
        )

        val afterCreate = awaitState(viewModel) { !it.isEditorOpen && it.sections.isNotEmpty() }
        assertFalse(afterCreate.isEditorOpen)
        val created = afterCreate.sections.single().tasks.single()
        assertEquals("Write lab report", created.title)
        assertEquals("Section 2", created.notes)

        viewModel.openEditTaskEditor(created)
        viewModel.saveTask(
            TaskDraft(
                title = "Write final lab report",
                notes = "Updated",
                categoryId = null,
                priority = TaskPriority.MEDIUM,
                dueDate = today.plusDays(1),
                dueTime = null,
            ),
        )

        val afterUpdate = awaitState(viewModel) {
            it.sections.singleOrNull()?.tasks?.singleOrNull()?.title == "Write final lab report"
        }
        val updated = afterUpdate.sections.single().tasks.single()
        assertEquals(TaskPriority.MEDIUM, updated.priority)

        viewModel.toggleTaskDone(updated.id)
        val afterToggle = awaitState(viewModel) {
            it.sections.singleOrNull()?.group == TaskTimeGroup.DONE
        }
        assertEquals(TaskTimeGroup.DONE, afterToggle.sections.single().group)

        viewModel.deleteTask(updated.id)
        val afterDelete = awaitState(viewModel) {
            it.sections.isEmpty() && it.lastDeletedTaskTitle == "Write final lab report"
        }
        assertTrue(afterDelete.sections.isEmpty())

        viewModel.undoDelete()
        val afterUndo = awaitState(viewModel) {
            it.lastDeletedTaskTitle == null && it.sections.isNotEmpty()
        }
        assertNull(afterUndo.lastDeletedTaskTitle)
        assertEquals(1, afterUndo.sections.single().tasks.size)

        collectJob.cancel()
    }

    companion object {
        private const val TIMEOUT_MS = 10_000L
    }
}
