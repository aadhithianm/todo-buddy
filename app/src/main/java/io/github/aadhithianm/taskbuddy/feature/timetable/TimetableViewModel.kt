package io.github.aadhithianm.taskbuddy.feature.timetable

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.github.aadhithianm.taskbuddy.AppContainer
import io.github.aadhithianm.taskbuddy.core.time.TimeProvider
import io.github.aadhithianm.taskbuddy.data.local.entity.Category
import io.github.aadhithianm.taskbuddy.data.local.entity.Task
import io.github.aadhithianm.taskbuddy.data.repository.CategoryRepository
import io.github.aadhithianm.taskbuddy.data.repository.StreakRepository
import io.github.aadhithianm.taskbuddy.data.repository.TaskRepository
import io.github.aadhithianm.taskbuddy.notify.ReminderScheduler
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

private const val STOP_TIMEOUT_MS = 5_000L

@Immutable
data class TimetableDayGroup(
    val date: LocalDate?,
    val isOverdue: Boolean,
    val tasks: List<Task>,
)

@Immutable
data class TimetableUiState(
    val today: LocalDate = LocalDate.MIN,
    val groups: List<TimetableDayGroup> = emptyList(),
    val categoriesById: Map<Long, Category> = emptyMap(),
)

class TimetableViewModel(
    private val taskRepository: TaskRepository,
    categoryRepository: CategoryRepository,
    private val timeProvider: TimeProvider,
    private val reminderScheduler: ReminderScheduler? = null,
    private val streakRepository: StreakRepository? = null,
) : ViewModel() {

    val uiState: StateFlow<TimetableUiState> = combine(
        taskRepository.observeAllTasks(),
        categoryRepository.observeAllCategories(),
    ) { tasks, categories ->
        val today = timeProvider.today()
        TimetableUiState(
            today = today,
            groups = buildTimetableGroups(tasks = tasks, today = today),
            categoriesById = categories.associateBy { it.id },
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = TimetableUiState(today = timeProvider.today()),
    )

    fun toggleTaskDone(taskId: Long) {
        viewModelScope.launch {
            taskRepository.toggleTaskDone(taskId)
            taskRepository.getTaskById(taskId)?.let { updated ->
                reminderScheduler?.scheduleTaskReminder(updated)
            }
            streakRepository?.refreshTodayProgress()
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    TimetableViewModel(
                        taskRepository = container.taskRepository,
                        categoryRepository = container.categoryRepository,
                        timeProvider = container.timeProvider,
                        reminderScheduler = container.reminderScheduler,
                        streakRepository = container.streakRepository,
                    ) as T
            }
    }
}

internal fun buildTimetableGroups(
    tasks: List<Task>,
    today: LocalDate,
): List<TimetableDayGroup> {
    val openTasks = tasks.filter { !it.isDone }
    if (openTasks.isEmpty()) return emptyList()

    val overdue = openTasks.filter { it.dueDate != null && it.dueDate.isBefore(today) }
        .sortedWith(compareBy<Task> { it.dueDate }.thenBy { it.dueTime })
    val scheduled = openTasks.filter { it.dueDate != null && !it.dueDate.isBefore(today) }
        .groupBy { it.dueDate }
        .toSortedMap(compareBy { it })
    val unscheduled = openTasks.filter { it.dueDate == null }

    return buildList {
        if (overdue.isNotEmpty()) {
            add(TimetableDayGroup(date = null, isOverdue = true, tasks = overdue))
        }
        scheduled.forEach { (date, items) ->
            add(
                TimetableDayGroup(
                    date = date,
                    isOverdue = false,
                    tasks = items.sortedBy { it.dueTime },
                ),
            )
        }
        if (unscheduled.isNotEmpty()) {
            add(TimetableDayGroup(date = null, isOverdue = false, tasks = unscheduled))
        }
    }
}
