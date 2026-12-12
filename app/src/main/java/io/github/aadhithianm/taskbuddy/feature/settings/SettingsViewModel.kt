package io.github.aadhithianm.taskbuddy.feature.settings

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.github.aadhithianm.taskbuddy.AppContainer
import io.github.aadhithianm.taskbuddy.data.backup.BackupPreview
import io.github.aadhithianm.taskbuddy.data.backup.BackupRepository
import io.github.aadhithianm.taskbuddy.data.backup.BackupValidationException
import io.github.aadhithianm.taskbuddy.data.backup.ParsedBackup
import io.github.aadhithianm.taskbuddy.data.repository.HabitRepository
import io.github.aadhithianm.taskbuddy.data.repository.PreferencesRepository
import io.github.aadhithianm.taskbuddy.data.repository.StreakMode
import io.github.aadhithianm.taskbuddy.data.repository.StreakRepository
import io.github.aadhithianm.taskbuddy.data.repository.TaskRepository
import io.github.aadhithianm.taskbuddy.data.repository.UserPreferences
import io.github.aadhithianm.taskbuddy.notify.ReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.io.InputStream
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

private const val STATE_STOP_TIMEOUT_MS = 5_000L
private const val MIN_DAILY_CAP = 0
private const val MAX_DAILY_CAP = 10

sealed interface BackupStatusMessage {
    data object ExportSuccess : BackupStatusMessage
    data object ImportSuccess : BackupStatusMessage
    data class Error(val detail: String) : BackupStatusMessage
}

sealed interface SettingsBackupEvent {
    data class InspectStream(val inputStream: InputStream) : SettingsBackupEvent
    data object ConfirmImport : SettingsBackupEvent
    data object DismissPreview : SettingsBackupEvent
    data object DismissMessage : SettingsBackupEvent
    data object ReportExportSuccess : SettingsBackupEvent
    data class ReportError(val detail: String) : SettingsBackupEvent
}

@Immutable
data class SettingsUiState(
    val streakMode: StreakMode = StreakMode.GENTLE,
    val restWeekday: DayOfWeek = DayOfWeek.SUNDAY,
    val pendingRestWeekday: DayOfWeek? = null,
    val pendingRestWeekdayEffectiveDate: LocalDate? = null,
    val remindersEnabled: Boolean = true,
    val maxPetNotificationsPerDay: Int = UserPreferences.DEFAULT_MAX_PET_NOTIFICATIONS,
    val quietHoursStart: LocalTime = UserPreferences.DEFAULT_QUIET_HOURS_START,
    val quietHoursEnd: LocalTime = UserPreferences.DEFAULT_QUIET_HOURS_END,
    val quietPet: Boolean = false,
    val reduceMotion: Boolean = false,
    val pendingPermissionPrompt: Boolean = false,
    val backupPreview: BackupPreview? = null,
    val backupMessage: BackupStatusMessage? = null,
    val isBackupBusy: Boolean = false,
)

private data class BackupUiState(
    val parsed: ParsedBackup? = null,
    val message: BackupStatusMessage? = null,
    val isBusy: Boolean = false,
)

class SettingsViewModel(
    private val preferencesRepository: PreferencesRepository,
    private val streakRepository: StreakRepository,
    private val taskRepository: TaskRepository,
    private val habitRepository: HabitRepository,
    private val reminderScheduler: ReminderScheduler,
    private val backupRepository: BackupRepository,
) : ViewModel() {

    private val pendingPermissionPrompt = MutableStateFlow(false)
    private val backupUiState = MutableStateFlow(BackupUiState())

    val uiState: StateFlow<SettingsUiState> = combine(
        preferencesRepository.preferences,
        pendingPermissionPrompt,
        backupUiState,
    ) { prefs, promptPending, backup ->
        SettingsUiState(
            streakMode = prefs.streakMode,
            restWeekday = prefs.restWeekday,
            pendingRestWeekday = prefs.pendingRestWeekday,
            pendingRestWeekdayEffectiveDate = prefs.pendingRestWeekdayEffectiveDate,
            remindersEnabled = prefs.remindersEnabled,
            maxPetNotificationsPerDay = prefs.maxPetNotificationsPerDay,
            quietHoursStart = prefs.quietHoursStart,
            quietHoursEnd = prefs.quietHoursEnd,
            quietPet = prefs.quietPet,
            reduceMotion = prefs.reduceMotion,
            pendingPermissionPrompt = promptPending,
            backupPreview = backup.parsed?.preview,
            backupMessage = backup.message,
            isBackupBusy = backup.isBusy,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STATE_STOP_TIMEOUT_MS),
        initialValue = SettingsUiState(),
    )

    fun setStreakMode(mode: StreakMode) {
        viewModelScope.launch {
            preferencesRepository.update { current ->
                current.copy(streakMode = mode)
            }
        }
    }

    fun selectRestWeekday(weekday: DayOfWeek) {
        viewModelScope.launch {
            streakRepository.scheduleRestWeekdayChange(weekday)
        }
    }

    fun setRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.update { current ->
                current.copy(remindersEnabled = enabled)
            }
            replanAllReminders()
            if (enabled) {
                pendingPermissionPrompt.value = true
            }
        }
    }

    fun adjustDailyNotificationCap(delta: Int) {
        viewModelScope.launch {
            preferencesRepository.update { current ->
                val next = (current.maxPetNotificationsPerDay + delta)
                    .coerceIn(MIN_DAILY_CAP, MAX_DAILY_CAP)
                current.copy(maxPetNotificationsPerDay = next)
            }
        }
    }

    fun setQuietHours(start: LocalTime, end: LocalTime) {
        viewModelScope.launch {
            preferencesRepository.update { current ->
                current.copy(
                    quietHoursStart = start,
                    quietHoursEnd = end,
                )
            }
            replanAllReminders()
        }
    }

    fun setQuietPet(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.update { current ->
                current.copy(quietPet = enabled)
            }
        }
    }

    fun setReduceMotion(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.update { current ->
                current.copy(reduceMotion = enabled)
            }
        }
    }

    fun consumePermissionPrompt() {
        pendingPermissionPrompt.value = false
    }

    val buildExportJson: suspend () -> String = {
        withContext(Dispatchers.IO) { backupRepository.exportJson() }
    }

    fun onBackupEvent(event: SettingsBackupEvent) {
        when (event) {
            is SettingsBackupEvent.InspectStream -> viewModelScope.launch {
                backupUiState.value = BackupUiState(isBusy = true)
                val result = withContext(Dispatchers.IO) {
                    runCatching { event.inputStream.use(backupRepository::readAndValidate) }
                }
                backupUiState.value = result.fold(
                    onSuccess = { BackupUiState(parsed = it) },
                    onFailure = { error ->
                        val detail = if (error is BackupValidationException || error is IOException) {
                            error.message ?: "Invalid backup"
                        } else {
                            "Invalid backup"
                        }
                        BackupUiState(message = BackupStatusMessage.Error(detail))
                    },
                )
            }
            SettingsBackupEvent.ConfirmImport -> {
                val parsed = backupUiState.value.parsed ?: return
                viewModelScope.launch {
                    backupUiState.value = BackupUiState(parsed = parsed, isBusy = true)
                    val result = withContext(Dispatchers.IO) {
                        runCatching { backupRepository.restore(parsed) }
                    }
                    result.fold(
                        onSuccess = {
                            replanAllReminders()
                            backupUiState.value = BackupUiState(message = BackupStatusMessage.ImportSuccess)
                        },
                        onFailure = { error ->
                            backupUiState.value = BackupUiState(
                                message = BackupStatusMessage.Error(error.message ?: "Restore failed"),
                            )
                        },
                    )
                }
            }
            SettingsBackupEvent.DismissPreview -> {
                backupUiState.value = backupUiState.value.copy(parsed = null, isBusy = false)
            }
            SettingsBackupEvent.DismissMessage -> {
                backupUiState.value = backupUiState.value.copy(message = null)
            }
            SettingsBackupEvent.ReportExportSuccess -> {
                backupUiState.value = BackupUiState(message = BackupStatusMessage.ExportSuccess)
            }
            is SettingsBackupEvent.ReportError -> {
                backupUiState.value = BackupUiState(message = BackupStatusMessage.Error(event.detail))
            }
        }
    }

    private suspend fun replanAllReminders() {
        val prefs = preferencesRepository.preferences.first()
        val tasks = taskRepository.observeAllTasks().first()
        val waterHabit = habitRepository.observeWaterHabit().first()
        val loggedWaterToday = habitRepository.observeTodayWaterLog().first()?.count ?: 0
        reminderScheduler.replanAll(
            tasks = tasks,
            waterHabit = waterHabit,
            loggedWaterToday = loggedWaterToday,
            prefs = prefs,
        )
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    require(modelClass.isAssignableFrom(SettingsViewModel::class.java)) {
                        "Unknown ViewModel class: ${modelClass.name}"
                    }
                    return SettingsViewModel(
                        preferencesRepository = container.preferencesRepository,
                        streakRepository = container.streakRepository,
                        taskRepository = container.taskRepository,
                        habitRepository = container.habitRepository,
                        reminderScheduler = container.reminderScheduler,
                        backupRepository = container.backupRepository,
                    ) as T
                }
            }
    }
}
