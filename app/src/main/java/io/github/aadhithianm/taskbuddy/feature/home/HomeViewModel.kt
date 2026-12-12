package io.github.aadhithianm.taskbuddy.feature.home

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.github.aadhithianm.taskbuddy.AppContainer
import io.github.aadhithianm.taskbuddy.core.time.TimeProvider
import io.github.aadhithianm.taskbuddy.data.local.entity.Category
import io.github.aadhithianm.taskbuddy.data.local.entity.DayRecord
import io.github.aadhithianm.taskbuddy.data.local.entity.StreakState
import io.github.aadhithianm.taskbuddy.data.local.entity.Task
import io.github.aadhithianm.taskbuddy.data.local.entity.TaskPriority
import io.github.aadhithianm.taskbuddy.data.repository.CategoryRepository
import io.github.aadhithianm.taskbuddy.data.repository.PreferencesRepository
import io.github.aadhithianm.taskbuddy.data.repository.RewardsRepository
import io.github.aadhithianm.taskbuddy.data.repository.RewardsState
import io.github.aadhithianm.taskbuddy.data.repository.StreakMode
import io.github.aadhithianm.taskbuddy.data.repository.StreakRepository
import io.github.aadhithianm.taskbuddy.data.repository.TaskRepository
import io.github.aadhithianm.taskbuddy.data.repository.UserPreferences
import io.github.aadhithianm.taskbuddy.notify.ReminderScheduler
import io.github.aadhithianm.taskbuddy.engine.PetEmotion
import io.github.aadhithianm.taskbuddy.engine.PetEvent
import io.github.aadhithianm.taskbuddy.engine.PetMoodEngine
import io.github.aadhithianm.taskbuddy.engine.PetMoodInput
import io.github.aadhithianm.taskbuddy.engine.PetOfTheDayEngine
import io.github.aadhithianm.taskbuddy.engine.PetPersonality
import io.github.aadhithianm.taskbuddy.engine.RewardsEngine
import io.github.aadhithianm.taskbuddy.feature.pet.PetDependencies
import io.github.aadhithianm.taskbuddy.feature.pet.PetReactionSignal
import io.github.aadhithianm.taskbuddy.feature.pet.PetReactionType
import io.github.aadhithianm.taskbuddy.feature.pet.resolvePetDisplayName
import io.github.aadhithianm.taskbuddy.feature.pet.resolvePetEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

private const val MORNING_START_HOUR = 5
private const val AFTERNOON_START_HOUR = 12
private const val EVENING_START_HOUR = 17
private const val STATE_STOP_TIMEOUT_MS = 5_000L
private const val CALENDAR_LOOKBACK_DAYS = 41L
private const val DEFAULT_SPECIES = "Cat"

enum class HomeGreetingPeriod {
    MORNING,
    AFTERNOON,
    EVENING,
}

sealed interface HomePetPrompt {
    data object Empty : HomePetPrompt
    data object AllDone : HomePetPrompt
    data class PriorityRemaining(val count: Int) : HomePetPrompt
    data class TasksRemaining(val count: Int) : HomePetPrompt
}

@Immutable
data class HomeProgress(
    val completedCount: Int = 0,
    val totalCount: Int = 0,
) {
    val fraction: Float
        get() = if (totalCount == 0) 0f else completedCount.toFloat() / totalCount.toFloat()
}

@Immutable
data class HomeTaskItem(
    val task: Task,
    val categoryName: String?,
    val categoryColorArgb: Long?,
    val isOverdue: Boolean,
)

@Immutable
data class HomeCategoryGroup(
    val categoryId: Long?,
    val categoryName: String?,
    val categoryColorArgb: Long?,
    val tasks: List<HomeTaskItem>,
)

@Immutable
data class HomeUiState(
    val greetingPeriod: HomeGreetingPeriod = HomeGreetingPeriod.MORNING,
    val today: LocalDate = LocalDate.MIN,
    val petName: String = UserPreferences.DEFAULT_PET_NAME,
    val selectedPetId: String = UserPreferences.DEFAULT_PET_ID,
    val petSpecies: String = DEFAULT_SPECIES,
    val petRivAssetPath: String? = null,
    val petEmotion: PetEmotion = PetEmotion.IDLE,
    val petBubbleMessage: String? = null,
    val quietPet: Boolean = false,
    val petReactionSignal: PetReactionSignal? = null,
    val streakDays: Int = 0,
    val streakState: StreakState = StreakState(),
    val streakMode: StreakMode = StreakMode.GENTLE,
    val restWeekday: DayOfWeek = DayOfWeek.SUNDAY,
    val pendingRestWeekday: DayOfWeek? = null,
    val pendingRestWeekdayEffectiveDate: LocalDate? = null,
    val dayRecords: List<DayRecord> = emptyList(),
    val progress: HomeProgress = HomeProgress(),
    val level: Int = 1,
    val totalXp: Int = 0,
    val petPrompt: HomePetPrompt = HomePetPrompt.Empty,
    val priorityTasks: List<HomeTaskItem> = emptyList(),
    val categoryGroups: List<HomeCategoryGroup> = emptyList(),
    val deletedTaskForUndo: Task? = null,
) {
    val isEmpty: Boolean
        get() = priorityTasks.isEmpty() && categoryGroups.isEmpty()
}

private data class HomePetInteraction(
    val lastEvent: PetEvent? = null,
    val bubbleMessage: String? = null,
    val reactionSignal: PetReactionSignal? = null,
    val nextReactionId: Long = 1L,
    val lastInteractionAt: Instant? = null,
    val streakSavedByGrace: Boolean = false,
    val streakBroken: Boolean = false,
)

private data class HomeStreakSnapshot(
    val state: StreakState = StreakState(),
    val records: List<DayRecord> = emptyList(),
)

private data class HomeBuildInput(
    val tasks: List<Task>,
    val categories: List<Category>,
    val preferences: UserPreferences,
    val deletedTask: Task?,
    val interaction: HomePetInteraction,
    val streak: HomeStreakSnapshot,
    val rewards: RewardsState = RewardsState(),
)

data class HomeRepositories(
    val tasks: TaskRepository,
    val categories: CategoryRepository,
    val preferences: PreferencesRepository,
    val streaks: StreakRepository,
    val rewards: RewardsRepository? = null,
)

internal fun greetingPeriodFor(time: LocalTime): HomeGreetingPeriod = when (time.hour) {
    in MORNING_START_HOUR until AFTERNOON_START_HOUR -> HomeGreetingPeriod.MORNING
    in AFTERNOON_START_HOUR until EVENING_START_HOUR -> HomeGreetingPeriod.AFTERNOON
    else -> HomeGreetingPeriod.EVENING
}

class HomeViewModel(
    private val repositories: HomeRepositories,
    private val timeProvider: TimeProvider,
    private val reminderScheduler: ReminderScheduler? = null,
    private val petDeps: PetDependencies = PetDependencies(
        moodEngine = PetMoodEngine(clock = timeProvider.clock),
    ),
    private val petOfTheDayEngine: PetOfTheDayEngine = PetOfTheDayEngine(
        clock = timeProvider.clock,
        zoneId = timeProvider.zone(),
    ),
    private val rewardsEngine: RewardsEngine = RewardsEngine(),
) : ViewModel() {

    private val taskRepository = repositories.tasks
    private val categoryRepository = repositories.categories
    private val preferencesRepository = repositories.preferences
    private val streakRepository = repositories.streaks
    private val rewardsRepository = repositories.rewards
    private val rewardsFlow: Flow<RewardsState> = rewardsRepository?.state ?: flowOf(RewardsState())

    private val petInteraction = MutableStateFlow(HomePetInteraction())
    private var latestPreferences: UserPreferences = UserPreferences()
    private var latestMoodInput: PetMoodInput = PetMoodInput()

    init {
        viewModelScope.launch {
            val summary = streakRepository.recordAppOpened()
            if (summary.graceUsed || summary.streakBroken) {
                val event = if (summary.graceUsed) {
                    PetEvent.StreakSavedByGrace
                } else {
                    PetEvent.StreakBroken()
                }
                val moodInput = latestMoodInput.copy(
                    streakSavedByGrace = summary.graceUsed,
                    streakBroken = summary.streakBroken,
                )
                petInteraction.update { current ->
                    current.copy(
                        streakSavedByGrace = summary.graceUsed,
                        streakBroken = summary.streakBroken,
                    )
                }
                triggerPetEvent(
                    event = event,
                    reactionType = null,
                    moodInput = moodInput,
                )
            }
        }
    }

    private val streakFlow = combine(
        streakRepository.observeStreakState(),
        streakRepository.observeDayRecords(
            start = timeProvider.today().minusDays(CALENDAR_LOOKBACK_DAYS),
            end = timeProvider.today(),
        ),
    ) { state, records ->
        HomeStreakSnapshot(state = state, records = records)
    }

    val uiState: StateFlow<HomeUiState> = combine(
        taskRepository.observeAllTasks(),
        categoryRepository.observeAllCategories(),
        preferencesRepository.preferences,
        taskRepository.lastDeletedTask,
        combine(
            petInteraction,
            streakFlow,
            rewardsFlow,
        ) { interaction, streak, rewards -> Triple(interaction, streak, rewards) },
    ) { tasks, categories, preferences, deletedTask, (interaction, streak, rewards) ->
        latestPreferences = preferences
        buildUiState(
            HomeBuildInput(
                tasks = tasks,
                categories = categories,
                preferences = preferences,
                deletedTask = deletedTask,
                interaction = interaction,
                streak = streak,
                rewards = rewards,
            ),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STATE_STOP_TIMEOUT_MS),
        initialValue = HomeUiState(
            greetingPeriod = greetingPeriodFor(timeProvider.currentTime()),
            today = timeProvider.today(),
        ),
    )

    fun toggleTaskDone(taskId: Long) {
        viewModelScope.launch {
            val task = taskRepository.getTaskById(taskId)
            taskRepository.toggleTaskDone(taskId)
            streakRepository.refreshTodayProgress()
            taskRepository.getTaskById(taskId)?.let { updated ->
                reminderScheduler?.scheduleTaskReminder(updated)
            }
            if (task != null && !task.isDone) {
                rewardsRepository?.awardTaskCompletion(
                    priority = task.priority,
                    bestStreak = uiState.value.streakState.best,
                )
                val nextPriorityRemaining = if (task.priority == TaskPriority.HIGH) {
                    (latestMoodInput.priorityTasksRemaining - 1).coerceAtLeast(0)
                } else {
                    latestMoodInput.priorityTasksRemaining
                }
                val completedInput = latestMoodInput.copy(
                    completedTasksToday = latestMoodInput.completedTasksToday + 1,
                    priorityTasksRemaining = nextPriorityRemaining,
                    streakGrewToday = latestMoodInput.streakGrewToday ||
                        (task.priority == TaskPriority.HIGH && nextPriorityRemaining == 0),
                )
                val event = if (task.priority == TaskPriority.HIGH && nextPriorityRemaining == 0) {
                    PetEvent.AllPriorityDone(streakGrew = true)
                } else {
                    PetEvent.TaskCompleted(taskTitle = task.title)
                }
                triggerPetEvent(
                    event = event,
                    reactionType = PetReactionType.CELEBRATE,
                    moodInput = completedInput,
                )
            }
        }
    }

    fun onPetTapped() {
        triggerPetEvent(
            event = PetEvent.PetTapped,
            reactionType = PetReactionType.TAP,
            moodInput = latestMoodInput,
        )
    }

    fun onPetLongPressed() {
        triggerPetEvent(
            event = PetEvent.PetLongPressed,
            reactionType = PetReactionType.LONG_PRESS,
            moodInput = latestMoodInput,
        )
    }

    fun deleteTask(taskId: Long) {
        viewModelScope.launch {
            taskRepository.deleteTask(taskId)
            reminderScheduler?.cancelTaskReminder(taskId)
            streakRepository.refreshTodayProgress()
        }
    }

    fun undoDelete() {
        viewModelScope.launch {
            val restoredId = taskRepository.undoLastDelete()
            if (restoredId != null) {
                taskRepository.getTaskById(restoredId)?.let { restored ->
                    reminderScheduler?.scheduleTaskReminder(restored)
                }
                streakRepository.refreshTodayProgress()
            }
        }
    }

    fun clearUndo() {
        taskRepository.clearUndo()
    }

    private fun buildUiState(input: HomeBuildInput): HomeUiState {
        val today = timeProvider.today()
        val categoriesById = input.categories.associateBy { it.id }
        val todayTasks = input.tasks.filter { task -> isHomeTodayTask(task, today) }
        val completedCount = todayTasks.count { it.isDone }
        val (highPriority, remaining) = todayTasks.partition { it.priority == TaskPriority.HIGH }
        val todayRecord = input.streak.records.firstOrNull { it.date == today }
        val moodInput = PetMoodInput(
            totalTasksToday = todayTasks.size,
            completedTasksToday = completedCount,
            priorityTasksRemaining = highPriority.count { !it.isDone },
            streakGrewToday = todayRecord?.opened == true && todayRecord.prioritySatisfied,
            streakSavedByGrace = input.interaction.streakSavedByGrace,
            streakBroken = input.interaction.streakBroken,
            lastInteractionAt = input.interaction.lastInteractionAt,
        )
        latestMoodInput = moodInput

        val activePetId = petOfTheDayEngine.resolveActivePetId(
            selectedPetId = input.preferences.selectedPetId,
            petOfTheDayEnabled = input.preferences.petOfTheDayEnabled,
            roster = petDeps.roster,
            date = today,
        )
        val selectedPet = resolvePetEntry(petDeps.roster, activePetId)
        val resolvedPetName = if (input.preferences.petOfTheDayEnabled && selectedPet != null) {
            selectedPet.defaultName
        } else {
            resolvePetDisplayName(input.preferences.petName, selectedPet)
        }
        val petEmotion = petDeps.moodEngine.deriveMood(moodInput, input.interaction.lastEvent)
        val levelProgress = rewardsEngine.levelProgress(input.rewards.totalXp)

        return HomeUiState(
            greetingPeriod = greetingPeriodFor(timeProvider.currentTime()),
            today = today,
            petName = resolvedPetName,
            selectedPetId = selectedPet?.id ?: input.preferences.selectedPetId,
            petSpecies = selectedPet?.species ?: DEFAULT_SPECIES,
            petRivAssetPath = selectedPet?.riveAssetPath,
            petEmotion = petEmotion,
            petBubbleMessage = if (input.preferences.quietPet) null else input.interaction.bubbleMessage,
            quietPet = input.preferences.quietPet,
            petReactionSignal = input.interaction.reactionSignal,
            streakDays = input.streak.state.current,
            streakState = input.streak.state,
            streakMode = input.preferences.streakMode,
            restWeekday = input.preferences.restWeekday,
            pendingRestWeekday = input.preferences.pendingRestWeekday,
            pendingRestWeekdayEffectiveDate = input.preferences.pendingRestWeekdayEffectiveDate,
            dayRecords = input.streak.records,
            progress = HomeProgress(completedCount = completedCount, totalCount = todayTasks.size),
            level = levelProgress.level,
            totalXp = levelProgress.totalXp,
            petPrompt = computePetPrompt(todayTasks = todayTasks, priorityTasks = highPriority),
            priorityTasks = highPriority.map { it.toHomeItem(categoriesById[it.categoryId], today) },
            categoryGroups = groupByCategory(remaining, input.categories, categoriesById, today),
            deletedTaskForUndo = input.deletedTask,
        )
    }

    private fun triggerPetEvent(
        event: PetEvent,
        reactionType: PetReactionType?,
        moodInput: PetMoodInput,
    ) {
        val selectedPet = resolvePetEntry(petDeps.roster, latestPreferences.selectedPetId)
        val personality = selectedPet?.personality ?: PetPersonality.CHEERY
        val emotion = petDeps.moodEngine.deriveMood(moodInput, event)
        val message = petDeps.messageEngine.nextMessage(
            event = event,
            mood = emotion,
            personality = personality,
            quietPet = latestPreferences.quietPet,
        )
        petInteraction.update { current ->
            current.copy(
                lastEvent = event,
                bubbleMessage = message ?: current.bubbleMessage,
                reactionSignal = reactionType?.let { PetReactionSignal(it, current.nextReactionId) }
                    ?: current.reactionSignal,
                nextReactionId = if (reactionType != null) {
                    current.nextReactionId + 1L
                } else {
                    current.nextReactionId
                },
                lastInteractionAt = timeProvider.now(),
            )
        }
    }

    private fun groupByCategory(
        tasks: List<Task>,
        categories: List<Category>,
        categoriesById: Map<Long, Category>,
        today: LocalDate,
    ): List<HomeCategoryGroup> {
        if (tasks.isEmpty()) return emptyList()
        val grouped = tasks.groupBy { task ->
            val category = task.categoryId?.let { categoriesById[it] }
            category?.id
        }

        val orderedGroups = buildList {
            for (category in categories) {
                val categoryTasks = grouped[category.id].orEmpty()
                if (categoryTasks.isNotEmpty()) {
                    add(
                        HomeCategoryGroup(
                            categoryId = category.id,
                            categoryName = category.name,
                            categoryColorArgb = category.colorArgb,
                            tasks = categoryTasks.map { it.toHomeItem(category, today) },
                        ),
                    )
                }
            }
            val uncategorized = grouped[null].orEmpty()
            if (uncategorized.isNotEmpty()) {
                add(
                    HomeCategoryGroup(
                        categoryId = null,
                        categoryName = null,
                        categoryColorArgb = null,
                        tasks = uncategorized.map { it.toHomeItem(null, today) },
                    ),
                )
            }
        }
        return orderedGroups
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    require(modelClass.isAssignableFrom(HomeViewModel::class.java)) {
                        "Unknown ViewModel class: ${modelClass.name}"
                    }
                    return HomeViewModel(
                        repositories = HomeRepositories(
                            tasks = container.taskRepository,
                            categories = container.categoryRepository,
                            preferences = container.preferencesRepository,
                            streaks = container.streakRepository,
                            rewards = container.rewardsRepository,
                        ),
                        timeProvider = container.timeProvider,
                        reminderScheduler = container.reminderScheduler,
                        petDeps = PetDependencies(
                            roster = container.petRoster,
                            moodEngine = container.petMoodEngine,
                            messageEngine = container.petMessageEngine,
                        ),
                        petOfTheDayEngine = container.petOfTheDayEngine,
                        rewardsEngine = container.rewardsEngine,
                    ) as T
                }
            }
    }
}

private fun isHomeTodayTask(task: Task, today: LocalDate): Boolean {
    val dueDate = task.dueDate
    return dueDate == null || dueDate == today || (dueDate.isBefore(today) && !task.isDone)
}

private fun computePetPrompt(
    todayTasks: List<Task>,
    priorityTasks: List<Task>,
): HomePetPrompt {
    val remainingCount = todayTasks.count { !it.isDone }
    val remainingPriority = priorityTasks.count { !it.isDone }
    return when {
        todayTasks.isEmpty() -> HomePetPrompt.Empty
        remainingCount == 0 -> HomePetPrompt.AllDone
        remainingPriority > 0 -> HomePetPrompt.PriorityRemaining(remainingPriority)
        else -> HomePetPrompt.TasksRemaining(remainingCount)
    }
}

private fun Task.toHomeItem(category: Category?, today: LocalDate): HomeTaskItem = HomeTaskItem(
    task = this,
    categoryName = category?.name,
    categoryColorArgb = category?.colorArgb,
    isOverdue = dueDate != null && dueDate.isBefore(today) && !isDone,
)
