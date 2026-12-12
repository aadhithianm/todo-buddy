package io.github.aadhithianm.taskbuddy.widget

import android.content.Context
import io.github.aadhithianm.taskbuddy.AppContainer
import io.github.aadhithianm.taskbuddy.data.local.entity.DayRecord
import io.github.aadhithianm.taskbuddy.data.local.entity.Habit
import io.github.aadhithianm.taskbuddy.data.local.entity.HabitLog
import io.github.aadhithianm.taskbuddy.data.local.entity.StreakState
import io.github.aadhithianm.taskbuddy.data.local.entity.Task
import io.github.aadhithianm.taskbuddy.data.local.entity.TaskPriority
import io.github.aadhithianm.taskbuddy.data.repository.HabitRepository
import io.github.aadhithianm.taskbuddy.data.repository.UserPreferences
import io.github.aadhithianm.taskbuddy.engine.PetEmotion
import io.github.aadhithianm.taskbuddy.engine.PetMoodEngine
import io.github.aadhithianm.taskbuddy.engine.PetMoodInput
import io.github.aadhithianm.taskbuddy.engine.PetRosterEntry
import io.github.aadhithianm.taskbuddy.feature.pet.resolvePetDisplayName
import io.github.aadhithianm.taskbuddy.feature.pet.resolvePetEntry
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private const val DEFAULT_PET_SPECIES = "Cat"
private const val MAX_WIDGET_TASKS = 5

data class TodayWidgetTask(
    val id: Long,
    val title: String,
    val isPriority: Boolean,
    val isDone: Boolean,
    val dueTimeLabel: String?,
)

data class TodayTasksWidgetState(
    val tasks: List<TodayWidgetTask>,
    val completedCount: Int,
    val totalCount: Int,
)

data class PetStreakWidgetState(
    val petName: String,
    val petSpecies: String,
    val mood: PetEmotion,
    val moodLabel: String,
    val currentStreak: Int,
    val bestStreak: Int,
)

data class WaterQuickAddWidgetState(
    val count: Int,
    val goal: Int,
    val unit: String,
)

data class PetStreakInput(
    val prefs: UserPreferences,
    val roster: List<PetRosterEntry>,
    val streakState: StreakState,
    val tasks: List<Task>,
    val today: LocalDate,
    val todayRecord: DayRecord?,
    val waterGoalHit: Boolean,
    val moodEngine: PetMoodEngine,
)

object WidgetStateMapper {
    private val timeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    fun mapTodayTasks(
        tasks: List<Task>,
        today: LocalDate,
        maxVisibleTasks: Int = MAX_WIDGET_TASKS,
    ): TodayTasksWidgetState {
        val todayTasks = tasks
            .filter { isTodayOrOverdue(it, today) }
            .sortedWith(
                compareBy<Task>(
                    { it.isDone },
                    { priorityRank(it.priority) },
                    { it.dueDate == null },
                    { it.dueDate },
                    { it.dueTime == null },
                    { it.dueTime },
                    { it.id },
                ),
            )
        val completedCount = todayTasks.count { it.isDone }
        val visibleTasks = todayTasks.take(maxVisibleTasks).map { task ->
            TodayWidgetTask(
                id = task.id,
                title = task.title,
                isPriority = task.priority == TaskPriority.HIGH,
                isDone = task.isDone,
                dueTimeLabel = task.dueTime?.format(timeFormatter),
            )
        }
        return TodayTasksWidgetState(
            tasks = visibleTasks,
            completedCount = completedCount,
            totalCount = todayTasks.size,
        )
    }

    fun mapPetStreak(input: PetStreakInput): PetStreakWidgetState {
        val todayTasks = input.tasks.filter { isTodayOrOverdue(it, input.today) }
        val highPriorityRemaining = todayTasks.count { it.priority == TaskPriority.HIGH && !it.isDone }
        val moodInput = PetMoodInput(
            totalTasksToday = todayTasks.size,
            completedTasksToday = todayTasks.count { it.isDone },
            priorityTasksRemaining = highPriorityRemaining,
            streakGrewToday = input.todayRecord?.opened == true && input.todayRecord.prioritySatisfied,
            waterGoalHit = input.waterGoalHit,
        )
        val selectedPet = resolvePetEntry(input.roster, input.prefs.selectedPetId)
        val mood = input.moodEngine.deriveMood(moodInput)
        return PetStreakWidgetState(
            petName = resolvePetDisplayName(input.prefs.petName, selectedPet),
            petSpecies = selectedPet?.species ?: DEFAULT_PET_SPECIES,
            mood = mood,
            moodLabel = moodLabelFor(mood),
            currentStreak = input.streakState.current,
            bestStreak = input.streakState.best,
        )
    }

    fun mapWaterQuickAdd(
        habit: Habit?,
        log: HabitLog?,
    ): WaterQuickAddWidgetState = WaterQuickAddWidgetState(
        count = log?.count ?: 0,
        goal = habit?.dailyGoal ?: HabitRepository.DEFAULT_WATER_GOAL,
        unit = habit?.unit ?: HabitRepository.DEFAULT_WATER_UNIT,
    )

    fun moodLabelFor(mood: PetEmotion): String = when (mood) {
        PetEmotion.IDLE -> "Calm"
        PetEmotion.HAPPY -> "Happy"
        PetEmotion.EXCITED -> "Excited"
        PetEmotion.PROUD -> "Proud"
        PetEmotion.SLEEPY -> "Sleepy"
        PetEmotion.WORRIED -> "Worried"
        PetEmotion.SAD -> "Gentle"
        PetEmotion.CHEERING_ON -> "Cheering"
    }

    private fun isTodayOrOverdue(task: Task, today: LocalDate): Boolean {
        val dueDate = task.dueDate
        return dueDate == null || dueDate == today || (dueDate.isBefore(today) && !task.isDone)
    }

    private fun priorityRank(priority: TaskPriority): Int = when (priority) {
        TaskPriority.HIGH -> 0
        TaskPriority.MEDIUM -> 1
        TaskPriority.LOW -> 2
    }
}

class WidgetDataLoader(
    private val context: Context,
    private val container: AppContainer,
) {
    suspend fun loadColorSchemes(): WidgetColorSchemes {
        val prefs = container.preferencesRepository.preferences.first()
        return WidgetTheme.resolveColorSchemes(context, prefs)
    }

    suspend fun loadTodayTasksState(): TodayTasksWidgetState {
        val tasks = container.taskRepository.observeAllTasks().first()
        val today = container.timeProvider.today()
        return WidgetStateMapper.mapTodayTasks(tasks = tasks, today = today)
    }

    suspend fun loadPetStreakState(): PetStreakWidgetState {
        val prefs = container.preferencesRepository.preferences.first()
        val streakState = container.streakRepository.observeStreakState().first()
        val tasks = container.taskRepository.observeAllTasks().first()
        val todayRecord = container.streakRepository.observeTodayRecord().first()
        val waterHabit = container.habitRepository.observeWaterHabit().first()
        val waterLog = container.habitRepository.observeTodayWaterLog().first()
        val waterGoalHit = waterHabit != null && (waterLog?.count ?: 0) >= waterHabit.dailyGoal
        val today = container.timeProvider.today()

        return WidgetStateMapper.mapPetStreak(
            PetStreakInput(
                prefs = prefs,
                roster = container.petRoster,
                streakState = streakState,
                tasks = tasks,
                today = today,
                todayRecord = todayRecord,
                waterGoalHit = waterGoalHit,
                moodEngine = container.petMoodEngine,
            ),
        )
    }

    suspend fun loadWaterQuickAddState(): WaterQuickAddWidgetState {
        val habit = container.habitRepository.observeWaterHabit().first()
        val log = container.habitRepository.observeTodayWaterLog().first()
        return WidgetStateMapper.mapWaterQuickAdd(habit = habit, log = log)
    }
}
