package io.github.aadhithianm.taskbuddy.feature.home

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.github.aadhithianm.taskbuddy.AppContainer
import io.github.aadhithianm.taskbuddy.core.time.TimeProvider
import io.github.aadhithianm.taskbuddy.data.local.entity.Category
import io.github.aadhithianm.taskbuddy.data.local.entity.Task
import io.github.aadhithianm.taskbuddy.data.local.entity.TaskPriority
import io.github.aadhithianm.taskbuddy.data.repository.CategoryRepository
import io.github.aadhithianm.taskbuddy.data.repository.PreferencesRepository
import io.github.aadhithianm.taskbuddy.data.repository.TaskRepository
import io.github.aadhithianm.taskbuddy.data.repository.UserPreferences
import io.github.aadhithianm.taskbuddy.engine.PetEmotion
import io.github.aadhithianm.taskbuddy.engine.PetEvent
import io.github.aadhithianm.taskbuddy.engine.PetMoodEngine
import io.github.aadhithianm.taskbuddy.engine.PetMoodInput
import io.github.aadhithianm.taskbuddy.engine.PetPersonality
import io.github.aadhithianm.taskbuddy.feature.pet.PetDependencies
import io.github.aadhithianm.taskbuddy.feature.pet.PetReactionSignal
import io.github.aadhithianm.taskbuddy.feature.pet.PetReactionType
import io.github.aadhithianm.taskbuddy.feature.pet.resolvePetDisplayName
import io.github.aadhithianm.taskbuddy.feature.pet.resolvePetEntry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

private const val MORNING_START_HOUR = 5
private const val AFTERNOON_START_HOUR = 12
private const val EVENING_START_HOUR = 17
private const val STATE_STOP_TIMEOUT_MS = 5_000L
private const val STREAK_PLACEHOLDER_DAYS = 0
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
    val streakDays: Int = STREAK_PLACEHOLDER_DAYS,
    val progress: HomeProgress = HomeProgress(),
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
)

internal fun greetingPeriodFor(time: LocalTime): HomeGreetingPeriod = when (time.hour) {
    in MORNING_START_HOUR until AFTERNOON_START_HOUR -> HomeGreetingPeriod.MORNING
    in AFTERNOON_START_HOUR until EVENING_START_HOUR -> HomeGreetingPeriod.AFTERNOON
    else -> HomeGreetingPeriod.EVENING
}

class HomeViewModel(
    private val taskRepository: TaskRepository,
    private val categoryRepository: CategoryRepository,
    private val preferencesRepository: PreferencesRepository,
    private val timeProvider: TimeProvider,
    private val petDeps: PetDependencies = PetDependencies(
        moodEngine = PetMoodEngine(clock = timeProvider.clock),
    ),
) : ViewModel() {

    private val petInteraction = MutableStateFlow(HomePetInteraction())
    private var latestPreferences: UserPreferences = UserPreferences()
    private var latestMoodInput: PetMoodInput = PetMoodInput()

    val uiState: StateFlow<HomeUiState> = combine(
        taskRepository.observeAllTasks(),
        categoryRepository.observeAllCategories(),
        preferencesRepository.preferences,
        taskRepository.lastDeletedTask,
        petInteraction,
    ) { tasks, categories, preferences, deletedTask, interaction ->
        latestPreferences = preferences
        buildUiState(
            tasks = tasks,
            categories = categories,
            preferences = preferences,
            deletedTask = deletedTask,
            interaction = interaction,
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
            if (task != null && !task.isDone) {
                val completedInput = latestMoodInput.copy(
                    completedTasksToday = latestMoodInput.completedTasksToday + 1,
                    priorityTasksRemaining = if (task.priority == TaskPriority.HIGH) {
                        (latestMoodInput.priorityTasksRemaining - 1).coerceAtLeast(0)
                    } else {
                        latestMoodInput.priorityTasksRemaining
                    },
                )
                triggerPetEvent(
                    event = PetEvent.TaskCompleted(taskTitle = task.title),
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
        }
    }

    fun undoDelete() {
        viewModelScope.launch {
            taskRepository.undoLastDelete()
        }
    }

    fun clearUndo() {
        taskRepository.clearUndo()
    }

    private fun buildUiState(
        tasks: List<Task>,
        categories: List<Category>,
        preferences: UserPreferences,
        deletedTask: Task?,
        interaction: HomePetInteraction,
    ): HomeUiState {
        val today = timeProvider.today()
        val greetingPeriod = greetingPeriodFor(timeProvider.currentTime())
        val categoriesById = categories.associateBy { it.id }

        val todayTasks = tasks.filter { task -> isHomeTodayTask(task, today) }
        val completedCount = todayTasks.count { it.isDone }
        val progress = HomeProgress(completedCount = completedCount, totalCount = todayTasks.size)

        val (highPriority, remaining) = todayTasks.partition { it.priority == TaskPriority.HIGH }
        val priorityItems = highPriority.map { task ->
            task.toHomeItem(categoriesById[task.categoryId], today)
        }

        val categoryGroups = groupByCategory(
            tasks = remaining,
            categories = categories,
            categoriesById = categoriesById,
            today = today,
        )

        val petPrompt = computePetPrompt(
            todayTasks = todayTasks,
            priorityTasks = highPriority,
        )

        val moodInput = PetMoodInput(
            totalTasksToday = todayTasks.size,
            completedTasksToday = completedCount,
            priorityTasksRemaining = highPriority.count { !it.isDone },
            lastInteractionAt = interaction.lastInteractionAt,
        )
        latestMoodInput = moodInput

        val selectedPet = resolvePetEntry(petDeps.roster, preferences.selectedPetId)
        val petEmotion = petDeps.moodEngine.deriveMood(moodInput, interaction.lastEvent)
        val petName = resolvePetDisplayName(preferences.petName, selectedPet)

        return HomeUiState(
            greetingPeriod = greetingPeriod,
            today = today,
            petName = petName,
            selectedPetId = selectedPet?.id ?: preferences.selectedPetId,
            petSpecies = selectedPet?.species ?: DEFAULT_SPECIES,
            petRivAssetPath = selectedPet?.riveAssetPath,
            petEmotion = petEmotion,
            petBubbleMessage = if (preferences.quietPet) null else interaction.bubbleMessage,
            quietPet = preferences.quietPet,
            petReactionSignal = interaction.reactionSignal,
            streakDays = STREAK_PLACEHOLDER_DAYS,
            progress = progress,
            petPrompt = petPrompt,
            priorityTasks = priorityItems,
            categoryGroups = categoryGroups,
            deletedTaskForUndo = deletedTask,
        )
    }

    private fun triggerPetEvent(
        event: PetEvent,
        reactionType: PetReactionType,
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
                reactionSignal = PetReactionSignal(reactionType, current.nextReactionId),
                nextReactionId = current.nextReactionId + 1L,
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
                        taskRepository = container.taskRepository,
                        categoryRepository = container.categoryRepository,
                        preferencesRepository = container.preferencesRepository,
                        timeProvider = container.timeProvider,
                        petDeps = PetDependencies(
                            roster = container.petRoster,
                            moodEngine = container.petMoodEngine,
                            messageEngine = container.petMessageEngine,
                        ),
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
