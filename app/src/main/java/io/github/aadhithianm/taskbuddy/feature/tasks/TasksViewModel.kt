package io.github.aadhithianm.taskbuddy.feature.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.github.aadhithianm.taskbuddy.AppContainer
import io.github.aadhithianm.taskbuddy.core.time.TimeProvider
import io.github.aadhithianm.taskbuddy.data.local.entity.Category
import io.github.aadhithianm.taskbuddy.data.local.entity.RepeatRule
import io.github.aadhithianm.taskbuddy.data.local.entity.SubtaskEntity
import io.github.aadhithianm.taskbuddy.data.local.entity.Task
import io.github.aadhithianm.taskbuddy.data.local.entity.TaskPriority
import io.github.aadhithianm.taskbuddy.data.repository.CategoryRepository
import io.github.aadhithianm.taskbuddy.data.repository.NewTaskInput
import io.github.aadhithianm.taskbuddy.data.repository.StreakRepository
import io.github.aadhithianm.taskbuddy.data.repository.TaskRepository
import io.github.aadhithianm.taskbuddy.notify.ReminderScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime

enum class TasksFilterTab {
    ALL,
    PRIORITY,
    HABITS,
}

enum class TaskTimeGroup {
    TODAY,
    TOMORROW,
    UPCOMING,
    DONE,
}

data class TaskSection(
    val group: TaskTimeGroup,
    val tasks: List<Task>,
)

data class TaskDraft(
    val title: String,
    val notes: String = "",
    val categoryId: Long? = null,
    val priority: TaskPriority = TaskPriority.MEDIUM,
    val dueDate: LocalDate? = null,
    val dueTime: LocalTime? = null,
    val repeatRule: RepeatRule = RepeatRule.NONE,
    val pendingSubtasks: List<String> = emptyList(),
)

data class TasksUiState(
    val selectedTab: TasksFilterTab = TasksFilterTab.ALL,
    val selectedCategoryId: Long? = null,
    val categories: List<Category> = emptyList(),
    val allCategoriesById: Map<Long, Category> = emptyMap(),
    val sections: List<TaskSection> = emptyList(),
    val isEditorOpen: Boolean = false,
    val editingTask: Task? = null,
    val lastDeletedTaskTitle: String? = null,
)

private data class TasksFilterState(
    val selectedTab: TasksFilterTab = TasksFilterTab.ALL,
    val selectedCategoryId: Long? = null,
    val isEditorOpen: Boolean = false,
    val editingTask: Task? = null,
)

@Suppress("TooManyFunctions")
class TasksViewModel(
    private val taskRepository: TaskRepository,
    private val categoryRepository: CategoryRepository,
    private val timeProvider: TimeProvider,
    private val reminderScheduler: ReminderScheduler? = null,
    private val streakRepository: StreakRepository? = null,
) : ViewModel() {

    private val filterState = MutableStateFlow(TasksFilterState())

    val uiState: StateFlow<TasksUiState> = combine(
        taskRepository.observeAllTasks(),
        categoryRepository.observeAllCategories(),
        taskRepository.lastDeletedTask,
        filterState,
    ) { tasks, allCategories, lastDeletedTask, filter ->
        val activeCategories = allCategories.filterNot { it.archived }
        val activeCategoryId = filter.selectedCategoryId?.takeIf { selectedId ->
            activeCategories.any { it.id == selectedId }
        }
        val sections = groupTasksForDisplay(
            tasks = tasks,
            today = timeProvider.today(),
            selectedTab = filter.selectedTab,
            selectedCategoryId = activeCategoryId,
        )
        TasksUiState(
            selectedTab = filter.selectedTab,
            selectedCategoryId = activeCategoryId,
            categories = activeCategories,
            allCategoriesById = allCategories.associateBy { it.id },
            sections = sections,
            isEditorOpen = filter.isEditorOpen,
            editingTask = filter.editingTask,
            lastDeletedTaskTitle = lastDeletedTask?.title,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = TasksUiState(),
    )

    fun selectTab(tab: TasksFilterTab) {
        filterState.update { it.copy(selectedTab = tab) }
    }

    fun selectCategory(categoryId: Long?) {
        filterState.update { current ->
            val nextId = if (current.selectedCategoryId == categoryId) null else categoryId
            current.copy(selectedCategoryId = nextId)
        }
    }

    fun openNewTaskEditor() {
        filterState.update { it.copy(isEditorOpen = true, editingTask = null) }
    }

    fun openEditTaskEditor(task: Task) {
        filterState.update { it.copy(isEditorOpen = true, editingTask = task) }
    }

    fun closeEditor() {
        filterState.update { it.copy(isEditorOpen = false, editingTask = null) }
    }

    fun saveTask(draft: TaskDraft) {
        val trimmedTitle = draft.title.trim()
        if (trimmedTitle.isEmpty()) return

        val editing = filterState.value.editingTask
        filterState.update { it.copy(isEditorOpen = false, editingTask = null) }

        viewModelScope.launch {
            if (editing == null) {
                val createdId = taskRepository.createTask(
                    NewTaskInput(
                        title = trimmedTitle,
                        notes = draft.notes.trim(),
                        categoryId = draft.categoryId,
                        priority = draft.priority,
                        dueDate = draft.dueDate,
                        dueTime = draft.dueTime,
                        repeatRule = draft.repeatRule.toStorageValue(),
                    ),
                )
                draft.pendingSubtasks.forEach { subtaskTitle ->
                    if (subtaskTitle.isNotBlank()) {
                        taskRepository.addSubtask(createdId, subtaskTitle)
                    }
                }
                taskRepository.getTaskById(createdId)?.let { created ->
                    reminderScheduler?.scheduleTaskReminder(created)
                }
            } else {
                val updated = editing.copy(
                    title = trimmedTitle,
                    notes = draft.notes.trim(),
                    categoryId = draft.categoryId,
                    priority = draft.priority,
                    dueDate = draft.dueDate,
                    dueTime = draft.dueTime,
                    repeatRule = draft.repeatRule.toStorageValue(),
                )
                taskRepository.updateTask(updated)
                reminderScheduler?.scheduleTaskReminder(updated)
            }
            streakRepository?.refreshTodayProgress()
        }
    }

    fun toggleTaskDone(taskId: Long) {
        viewModelScope.launch {
            taskRepository.toggleTaskDone(taskId)
            taskRepository.getTaskById(taskId)?.let { updated ->
                reminderScheduler?.scheduleTaskReminder(updated)
            }
            streakRepository?.refreshTodayProgress()
        }
    }

    fun deleteTask(taskId: Long) {
        if (filterState.value.editingTask?.id == taskId) {
            filterState.update { it.copy(isEditorOpen = false, editingTask = null) }
        }
        viewModelScope.launch {
            taskRepository.deleteTask(taskId)
            reminderScheduler?.cancelTaskReminder(taskId)
            streakRepository?.refreshTodayProgress()
        }
    }

    fun undoDelete() {
        viewModelScope.launch {
            val restoredId = taskRepository.undoLastDelete()
            if (restoredId != null) {
                taskRepository.getTaskById(restoredId)?.let { restored ->
                    reminderScheduler?.scheduleTaskReminder(restored)
                }
                streakRepository?.refreshTodayProgress()
            }
        }
    }

    fun clearUndoBanner() {
        taskRepository.clearUndo()
    }

    fun observeSubtasks(taskId: Long) = taskRepository.observeSubtasks(taskId)

    fun addSubtask(taskId: Long, title: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            taskRepository.addSubtask(taskId, title)
        }
    }

    fun toggleSubtask(subtaskId: Long) {
        viewModelScope.launch {
            taskRepository.toggleSubtask(subtaskId)
        }
    }

    fun deleteSubtask(subtaskId: Long) {
        viewModelScope.launch {
            taskRepository.deleteSubtask(subtaskId)
        }
    }

    companion object {
        private const val STOP_TIMEOUT_MS = 5_000L

        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    TasksViewModel(
                        taskRepository = container.taskRepository,
                        categoryRepository = container.categoryRepository,
                        timeProvider = container.timeProvider,
                        reminderScheduler = container.reminderScheduler,
                        streakRepository = container.streakRepository,
                    ) as T
            }
    }
}

internal fun groupTasksForDisplay(
    tasks: List<Task>,
    today: LocalDate,
    selectedTab: TasksFilterTab,
    selectedCategoryId: Long?,
): List<TaskSection> {
    if (selectedTab == TasksFilterTab.HABITS) {
        return emptyList()
    }

    val tomorrow = today.plusDays(1)
    val filtered = tasks.filter { task ->
        val matchesTab = when (selectedTab) {
            TasksFilterTab.ALL -> true
            TasksFilterTab.PRIORITY -> task.priority == TaskPriority.HIGH
            TasksFilterTab.HABITS -> false
        }
        val matchesCategory = selectedCategoryId == null || task.categoryId == selectedCategoryId
        matchesTab && matchesCategory
    }

    val grouped = filtered.groupBy { task ->
        when {
            task.isDone -> TaskTimeGroup.DONE
            task.dueDate != null && !task.dueDate.isAfter(today) -> TaskTimeGroup.TODAY
            task.dueDate == tomorrow -> TaskTimeGroup.TOMORROW
            else -> TaskTimeGroup.UPCOMING
        }
    }

    return TaskTimeGroup.entries.mapNotNull { group ->
        val items = grouped[group].orEmpty()
        if (items.isEmpty()) null else TaskSection(group = group, tasks = items)
    }
}
