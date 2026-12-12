package io.github.aadhithianm.taskbuddy.data.repository

import io.github.aadhithianm.taskbuddy.core.time.TimeProvider
import io.github.aadhithianm.taskbuddy.data.local.dao.SubtaskDao
import io.github.aadhithianm.taskbuddy.data.local.dao.TaskDao
import io.github.aadhithianm.taskbuddy.data.local.entity.RepeatRule
import io.github.aadhithianm.taskbuddy.data.local.entity.SubtaskEntity
import io.github.aadhithianm.taskbuddy.data.local.entity.Task
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.emptyFlow
import java.time.LocalDate

@Suppress("TooManyFunctions")
class TaskRepository(
    private val taskDao: TaskDao,
    private val timeProvider: TimeProvider,
    private val onTasksChanged: suspend () -> Unit = {},
    private val subtaskDao: SubtaskDao? = null,
) {
    private val _lastDeletedTask = MutableStateFlow<Task?>(null)
    val lastDeletedTask: StateFlow<Task?> = _lastDeletedTask.asStateFlow()

    fun observeAllTasks(): Flow<List<Task>> = taskDao.observeAll()

    fun observeTasksByCategory(categoryId: Long): Flow<List<Task>> =
        taskDao.observeByCategory(categoryId)

    fun observeTasksDueOn(date: LocalDate): Flow<List<Task>> = taskDao.observeDueOn(date)

    suspend fun getTaskById(id: Long): Task? = taskDao.getById(id)

    suspend fun createTask(input: NewTaskInput): Long {
        val trimmedTitle = input.title.trim()
        require(trimmedTitle.isNotEmpty()) { "Task title must not be blank" }
        val task = Task(
            title = trimmedTitle,
            notes = input.notes.trim(),
            categoryId = input.categoryId,
            priority = input.priority,
            dueDate = input.dueDate,
            dueTime = input.dueTime,
            isDone = false,
            doneAt = null,
            createdAt = timeProvider.now(),
            repeatRule = input.repeatRule,
        )
        val id = taskDao.insert(task)
        onTasksChanged()
        return id
    }

    suspend fun updateTask(task: Task) {
        val trimmedTitle = task.title.trim()
        require(trimmedTitle.isNotEmpty()) { "Task title must not be blank" }
        taskDao.update(task.copy(title = trimmedTitle, notes = task.notes.trim()))
        onTasksChanged()
    }

    suspend fun toggleTaskDone(taskId: Long): Boolean {
        val existing = taskDao.getById(taskId) ?: return false
        val nextDone = !existing.isDone
        val doneAt = if (nextDone) timeProvider.now() else null
        taskDao.setDone(id = taskId, isDone = nextDone, doneAt = doneAt)
        if (nextDone) {
            spawnNextRepeatOccurrence(existing)
        }
        onTasksChanged()
        return true
    }

    fun observeSubtasks(taskId: Long): Flow<List<SubtaskEntity>> =
        subtaskDao?.observeByTaskId(taskId) ?: emptyFlow()

    suspend fun addSubtask(taskId: Long, title: String): Long {
        val dao = requireNotNull(subtaskDao) { "SubtaskDao is not configured" }
        val trimmedTitle = title.trim()
        require(trimmedTitle.isNotEmpty()) { "Subtask title must not be blank" }
        val nextOrder = (dao.getByTaskId(taskId).maxOfOrNull { it.sortOrder } ?: -1) + 1
        val id = dao.insert(
            SubtaskEntity(
                taskId = taskId,
                title = trimmedTitle,
                isDone = false,
                sortOrder = nextOrder,
            ),
        )
        onTasksChanged()
        return id
    }

    suspend fun toggleSubtask(subtaskId: Long): Boolean {
        val dao = requireNotNull(subtaskDao) { "SubtaskDao is not configured" }
        val existing = dao.getById(subtaskId) ?: return false
        dao.setDone(id = subtaskId, isDone = !existing.isDone)
        onTasksChanged()
        return true
    }

    suspend fun deleteSubtask(subtaskId: Long): Boolean {
        val dao = requireNotNull(subtaskDao) { "SubtaskDao is not configured" }
        val deleted = dao.deleteById(subtaskId) > 0
        if (deleted) {
            onTasksChanged()
        }
        return deleted
    }

    private suspend fun spawnNextRepeatOccurrence(completedTask: Task) {
        val rule = RepeatRule.fromStorage(completedTask.repeatRule)
        if (rule == RepeatRule.NONE) return
        val baseDate = completedTask.dueDate ?: timeProvider.today()
        val nextDueDate = rule.nextDueDate(baseDate) ?: return
        taskDao.insert(
            Task(
                title = completedTask.title,
                notes = completedTask.notes,
                categoryId = completedTask.categoryId,
                priority = completedTask.priority,
                dueDate = nextDueDate,
                dueTime = completedTask.dueTime,
                isDone = false,
                doneAt = null,
                createdAt = timeProvider.now(),
                repeatRule = rule.toStorageValue(),
            ),
        )
    }

    suspend fun deleteTask(taskId: Long): Task? {
        val existing = taskDao.getById(taskId)
        val deleted = if (existing != null && taskDao.deleteById(taskId) > 0) {
            _lastDeletedTask.value = existing
            onTasksChanged()
            existing
        } else {
            null
        }
        return deleted
    }

    suspend fun undoLastDelete(): Long? {
        val deleted = _lastDeletedTask.value ?: return null
        _lastDeletedTask.value = null
        val restoredId = taskDao.insert(deleted)
        onTasksChanged()
        return restoredId
    }

    fun clearUndo() {
        _lastDeletedTask.value = null
    }
}
