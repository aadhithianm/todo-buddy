package io.github.aadhithianm.taskbuddy.feature.focus

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.github.aadhithianm.taskbuddy.AppContainer
import io.github.aadhithianm.taskbuddy.core.time.TimeProvider
import io.github.aadhithianm.taskbuddy.data.local.entity.Task
import io.github.aadhithianm.taskbuddy.data.repository.PreferencesRepository
import io.github.aadhithianm.taskbuddy.data.repository.TaskRepository
import io.github.aadhithianm.taskbuddy.data.repository.UserPreferences
import io.github.aadhithianm.taskbuddy.engine.PetOfTheDayEngine
import io.github.aadhithianm.taskbuddy.engine.PetRosterEntry
import io.github.aadhithianm.taskbuddy.engine.PomodoroEngine
import io.github.aadhithianm.taskbuddy.engine.PomodoroPhase
import io.github.aadhithianm.taskbuddy.engine.PomodoroState
import io.github.aadhithianm.taskbuddy.feature.pet.resolvePetDisplayName
import io.github.aadhithianm.taskbuddy.feature.pet.resolvePetEntry
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private const val STOP_TIMEOUT_MS = 5_000L
private const val TICK_INTERVAL_MS = 1_000L

@Immutable
data class FocusUiState(
    val pomodoro: PomodoroState = PomodoroState(),
    val pendingTasks: List<Task> = emptyList(),
    val selectedTaskId: Long? = null,
    val petName: String = UserPreferences.DEFAULT_PET_NAME,
    val petSpecies: String = "Cat",
    val petRivAssetPath: String? = null,
)

class FocusViewModel(
    taskRepository: TaskRepository,
    preferencesRepository: PreferencesRepository,
    private val petRoster: List<PetRosterEntry>,
    private val timeProvider: TimeProvider,
    private val pomodoroEngine: PomodoroEngine = PomodoroEngine(clock = timeProvider.clock),
    private val petOfTheDayEngine: PetOfTheDayEngine = PetOfTheDayEngine(
        clock = timeProvider.clock,
        zoneId = timeProvider.zone(),
    ),
) : ViewModel() {

    private val pomodoroState = MutableStateFlow(pomodoroEngine.initialState())
    private val selectedTaskId = MutableStateFlow<Long?>(null)
    private var tickerJob: Job? = null

    val uiState: StateFlow<FocusUiState> = combine(
        pomodoroState,
        taskRepository.observeAllTasks(),
        preferencesRepository.preferences,
        selectedTaskId,
    ) { timer, tasks, prefs, taskId ->
        val pending = tasks.filter { !it.isDone }
        val activePetId = petOfTheDayEngine.resolveActivePetId(
            selectedPetId = prefs.selectedPetId,
            petOfTheDayEnabled = prefs.petOfTheDayEnabled,
            roster = petRoster,
            date = timeProvider.today(),
        )
        val pet = resolvePetEntry(petRoster, activePetId)
        val resolvedName = if (prefs.petOfTheDayEnabled && pet != null) {
            pet.defaultName
        } else {
            resolvePetDisplayName(prefs.petName, pet)
        }
        FocusUiState(
            pomodoro = timer,
            pendingTasks = pending,
            selectedTaskId = taskId?.takeIf { id -> pending.any { it.id == id } },
            petName = resolvedName,
            petSpecies = pet?.species ?: "Cat",
            petRivAssetPath = pet?.riveAssetPath,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = FocusUiState(pomodoro = pomodoroEngine.initialState()),
    )

    fun selectTask(taskId: Long?) {
        selectedTaskId.value = if (selectedTaskId.value == taskId) null else taskId
    }

    fun startFocus() {
        pomodoroState.update { pomodoroEngine.startFocus(it) }
        ensureTickerRunning()
    }

    fun pause() {
        pomodoroState.update { pomodoroEngine.pause(it) }
        tickerJob?.cancel()
        tickerJob = null
    }

    fun resume() {
        pomodoroState.update { pomodoroEngine.resume(it) }
        ensureTickerRunning()
    }

    fun reset() {
        tickerJob?.cancel()
        tickerJob = null
        pomodoroState.update { pomodoroEngine.reset(it) }
    }

    fun skipBreak() {
        tickerJob?.cancel()
        tickerJob = null
        pomodoroState.update { pomodoroEngine.skipBreak(it) }
    }

    private fun ensureTickerRunning() {
        if (tickerJob?.isActive == true) return
        tickerJob = viewModelScope.launch {
            while (isActive) {
                delay(TICK_INTERVAL_MS)
                val (next, _) = pomodoroEngine.tick(pomodoroState.value)
                pomodoroState.value = next
                if (!next.isRunning || next.phase == PomodoroPhase.IDLE) {
                    break
                }
            }
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    FocusViewModel(
                        taskRepository = container.taskRepository,
                        preferencesRepository = container.preferencesRepository,
                        petRoster = container.petRoster,
                        timeProvider = container.timeProvider,
                        petOfTheDayEngine = container.petOfTheDayEngine,
                    ) as T
            }
    }
}
