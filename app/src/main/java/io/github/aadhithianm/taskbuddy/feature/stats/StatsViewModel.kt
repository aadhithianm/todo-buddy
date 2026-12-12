package io.github.aadhithianm.taskbuddy.feature.stats

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.github.aadhithianm.taskbuddy.AppContainer
import io.github.aadhithianm.taskbuddy.core.time.TimeProvider
import io.github.aadhithianm.taskbuddy.data.local.entity.DayRecord
import io.github.aadhithianm.taskbuddy.data.local.entity.DayStatus
import io.github.aadhithianm.taskbuddy.data.local.entity.StreakState
import io.github.aadhithianm.taskbuddy.data.local.entity.TaskPriority
import io.github.aadhithianm.taskbuddy.data.repository.PreferencesRepository
import io.github.aadhithianm.taskbuddy.data.repository.RewardsRepository
import io.github.aadhithianm.taskbuddy.data.repository.StreakMode
import io.github.aadhithianm.taskbuddy.data.repository.StreakRepository
import io.github.aadhithianm.taskbuddy.data.repository.TaskRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.DayOfWeek
import java.time.LocalDate

private const val STOP_TIMEOUT_MS = 5_000L
private const val CALENDAR_LOOKBACK_DAYS = 41L
private const val WEEK_LOOKBACK_DAYS = 6L
private const val PERCENT_MAX = 100

@Immutable
data class StatsUiState(
    val today: LocalDate = LocalDate.MIN,
    val streakState: StreakState = StreakState(),
    val streakMode: StreakMode = StreakMode.GENTLE,
    val restWeekday: DayOfWeek = DayOfWeek.SUNDAY,
    val pendingRestWeekday: DayOfWeek? = null,
    val pendingRestEffectiveDate: LocalDate? = null,
    val dayRecords: List<DayRecord> = emptyList(),
    val completedTasksCount: Int = 0,
    val highPriorityDoneCount: Int = 0,
    val waterGoalDaysCount: Int = 0,
    val weeklyCompletionPercent: Int = 0,
)

class StatsViewModel(
    taskRepository: TaskRepository,
    streakRepository: StreakRepository,
    preferencesRepository: PreferencesRepository,
    rewardsRepository: RewardsRepository,
    timeProvider: TimeProvider,
) : ViewModel() {

    private val today: LocalDate = timeProvider.today()

    val uiState: StateFlow<StatsUiState> = combine(
        taskRepository.observeAllTasks(),
        streakRepository.observeStreakState(),
        streakRepository.observeDayRecords(
            start = today.minusDays(CALENDAR_LOOKBACK_DAYS),
            end = today,
        ),
        preferencesRepository.preferences,
        rewardsRepository.state,
    ) { tasks, streakState, dayRecords, prefs, rewards ->
        val completedTasks = tasks.filter { it.isDone }
        val highPriorityDone = completedTasks.count { it.priority == TaskPriority.HIGH }
        val weekStart = today.minusDays(WEEK_LOOKBACK_DAYS)
        val weekRecords = dayRecords.filter { !it.date.isBefore(weekStart) && !it.date.isAfter(today) }
        val completedDaysInWeek = weekRecords.count {
            it.status == DayStatus.COMPLETED || it.status == DayStatus.GRACED || it.status == DayStatus.RESTED
        }
        val weeklyPercent = if (weekRecords.isEmpty()) {
            0
        } else {
            ((completedDaysInWeek.toFloat() / weekRecords.size.toFloat()) * PERCENT_MAX).toInt()
        }
        StatsUiState(
            today = today,
            streakState = streakState,
            streakMode = prefs.streakMode,
            restWeekday = prefs.restWeekday,
            pendingRestWeekday = prefs.pendingRestWeekday,
            pendingRestEffectiveDate = prefs.pendingRestWeekdayEffectiveDate,
            dayRecords = dayRecords,
            completedTasksCount = completedTasks.size,
            highPriorityDoneCount = highPriorityDone,
            waterGoalDaysCount = rewards.waterGoalsHit,
            weeklyCompletionPercent = weeklyPercent,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = StatsUiState(today = today),
    )

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    StatsViewModel(
                        taskRepository = container.taskRepository,
                        streakRepository = container.streakRepository,
                        preferencesRepository = container.preferencesRepository,
                        rewardsRepository = container.rewardsRepository,
                        timeProvider = container.timeProvider,
                    ) as T
            }
    }
}
