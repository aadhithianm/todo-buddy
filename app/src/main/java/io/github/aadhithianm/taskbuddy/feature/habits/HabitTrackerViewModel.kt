package io.github.aadhithianm.taskbuddy.feature.habits

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.github.aadhithianm.taskbuddy.AppContainer
import io.github.aadhithianm.taskbuddy.core.time.TimeProvider
import io.github.aadhithianm.taskbuddy.data.local.entity.Habit
import io.github.aadhithianm.taskbuddy.data.repository.HabitRepository
import io.github.aadhithianm.taskbuddy.data.repository.PreferencesRepository
import io.github.aadhithianm.taskbuddy.data.repository.StreakRepository
import io.github.aadhithianm.taskbuddy.data.repository.UserPreferences
import io.github.aadhithianm.taskbuddy.notify.ReminderScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalTime

private const val STATE_STOP_TIMEOUT_MS = 5_000L
private const val MIN_DAILY_GOAL = 1
private const val MAX_DAILY_GOAL = 24

@Immutable
data class HabitTrackerUiState(
    val habit: Habit? = null,
    val loggedToday: Int = 0,
    val dailyGoal: Int = HabitRepository.DEFAULT_WATER_GOAL,
    val unit: String = HabitRepository.DEFAULT_WATER_UNIT,
    val wakeStart: LocalTime = HabitRepository.DEFAULT_WAKE_START,
    val wakeEnd: LocalTime = HabitRepository.DEFAULT_WAKE_END,
    val smartRemindersEnabled: Boolean = true,
    val remindersGloballyEnabled: Boolean = true,
    val isPriority: Boolean = false,
    val pendingPermissionPrompt: Boolean = false,
) {
    val progressFraction: Float
        get() = if (dailyGoal <= 0) 0f else (loggedToday.toFloat() / dailyGoal.toFloat()).coerceIn(0f, 1f)

    val remainingCount: Int
        get() = (dailyGoal - loggedToday).coerceAtLeast(0)
}

class HabitTrackerViewModel(
    private val habitRepository: HabitRepository,
    private val streakRepository: StreakRepository,
    private val preferencesRepository: PreferencesRepository,
    private val reminderScheduler: ReminderScheduler,
    private val timeProvider: TimeProvider,
) : ViewModel() {

    private val pendingPermissionPrompt = MutableStateFlow(false)

    init {
        viewModelScope.launch {
            habitRepository.ensureDefaultWaterHabit()
        }
    }

    val uiState: StateFlow<HabitTrackerUiState> = combine(
        habitRepository.observeWaterHabit(),
        habitRepository.observeTodayWaterLog(),
        preferencesRepository.preferences,
        pendingPermissionPrompt,
    ) { habit, log, prefs, promptPending ->
        HabitTrackerUiState(
            habit = habit,
            loggedToday = log?.count ?: 0,
            dailyGoal = habit?.dailyGoal ?: HabitRepository.DEFAULT_WATER_GOAL,
            unit = habit?.unit ?: HabitRepository.DEFAULT_WATER_UNIT,
            wakeStart = habit?.wakeStart ?: HabitRepository.DEFAULT_WAKE_START,
            wakeEnd = habit?.wakeEnd ?: HabitRepository.DEFAULT_WAKE_END,
            smartRemindersEnabled = habit?.enabled ?: true,
            remindersGloballyEnabled = prefs.remindersEnabled,
            isPriority = habit?.isPriority ?: false,
            pendingPermissionPrompt = promptPending,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STATE_STOP_TIMEOUT_MS),
        initialValue = HabitTrackerUiState(),
    )

    fun incrementWater() {
        logWater(delta = 1)
    }

    fun decrementWater() {
        logWater(delta = -1)
    }

    private fun logWater(delta: Int) {
        viewModelScope.launch {
            val habit = habitRepository.ensureDefaultWaterHabit()
            val updatedLog = habitRepository.logWater(delta = delta, date = timeProvider.today())
            streakRepository.refreshTodayProgress()
            val prefs = preferencesRepository.preferences.first()
            reminderScheduler.replanWaterReminders(
                habit = habit,
                loggedToday = updatedLog.count,
                prefs = prefs,
            )
        }
    }

    fun toggleSmartReminders(enabled: Boolean) {
        viewModelScope.launch {
            val current = habitRepository.ensureDefaultWaterHabit()
            val updated = current.copy(enabled = enabled)
            habitRepository.updateHabit(updated)
            val logged = habitRepository.observeTodayWaterLog().first()?.count ?: 0
            val prefs = preferencesRepository.preferences.first()
            reminderScheduler.replanWaterReminders(
                habit = updated,
                loggedToday = logged,
                prefs = prefs,
            )
            if (enabled) {
                pendingPermissionPrompt.value = true
            }
        }
    }

    fun updateWakeWindow(start: LocalTime, end: LocalTime) {
        viewModelScope.launch {
            val current = habitRepository.ensureDefaultWaterHabit()
            val updated = current.copy(wakeStart = start, wakeEnd = end)
            habitRepository.updateHabit(updated)
            val logged = habitRepository.observeTodayWaterLog().first()?.count ?: 0
            val prefs = preferencesRepository.preferences.first()
            reminderScheduler.replanWaterReminders(
                habit = updated,
                loggedToday = logged,
                prefs = prefs,
            )
        }
    }

    fun updateDailyGoal(delta: Int) {
        viewModelScope.launch {
            val current = habitRepository.ensureDefaultWaterHabit()
            val nextGoal = (current.dailyGoal + delta).coerceIn(MIN_DAILY_GOAL, MAX_DAILY_GOAL)
            if (nextGoal == current.dailyGoal) return@launch
            val updated = current.copy(dailyGoal = nextGoal)
            habitRepository.updateHabit(updated)
            streakRepository.refreshTodayProgress()
            val logged = habitRepository.observeTodayWaterLog().first()?.count ?: 0
            val prefs = preferencesRepository.preferences.first()
            reminderScheduler.replanWaterReminders(
                habit = updated,
                loggedToday = logged,
                prefs = prefs,
            )
        }
    }

    fun togglePriority(isPriority: Boolean) {
        viewModelScope.launch {
            val current = habitRepository.ensureDefaultWaterHabit()
            habitRepository.updateHabit(current.copy(isPriority = isPriority))
            streakRepository.refreshTodayProgress()
        }
    }

    fun consumePermissionPrompt() {
        pendingPermissionPrompt.value = false
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    require(modelClass.isAssignableFrom(HabitTrackerViewModel::class.java)) {
                        "Unknown ViewModel class: ${modelClass.name}"
                    }
                    return HabitTrackerViewModel(
                        habitRepository = container.habitRepository,
                        streakRepository = container.streakRepository,
                        preferencesRepository = container.preferencesRepository,
                        reminderScheduler = container.reminderScheduler,
                        timeProvider = container.timeProvider,
                    ) as T
                }
            }
    }
}
