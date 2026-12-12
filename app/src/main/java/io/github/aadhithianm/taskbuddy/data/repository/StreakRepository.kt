package io.github.aadhithianm.taskbuddy.data.repository

import io.github.aadhithianm.taskbuddy.data.local.TaskBuddyDatabase
import io.github.aadhithianm.taskbuddy.data.local.entity.DayRecord
import io.github.aadhithianm.taskbuddy.data.local.entity.DayStatus
import io.github.aadhithianm.taskbuddy.data.local.entity.StreakState
import io.github.aadhithianm.taskbuddy.data.local.entity.TaskPriority
import io.github.aadhithianm.taskbuddy.engine.DayActivity
import io.github.aadhithianm.taskbuddy.engine.PriorityHabitSnapshot
import io.github.aadhithianm.taskbuddy.engine.PriorityTaskSnapshot
import io.github.aadhithianm.taskbuddy.engine.RestDaySchedule
import io.github.aadhithianm.taskbuddy.engine.StreakEngine
import io.github.aadhithianm.taskbuddy.engine.StreakPolicy
import io.github.aadhithianm.taskbuddy.engine.StreakSnapshot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.DayOfWeek
import java.time.LocalDate

data class StreakEvaluationSummary(
    val state: StreakState,
    val evaluatedDays: List<DayRecord>,
    val graceUsed: Boolean,
    val streakBroken: Boolean,
)

class StreakRepository(
    database: TaskBuddyDatabase,
    private val preferencesRepository: PreferencesRepository,
    private val streakEngine: StreakEngine,
    private val onStreakChanged: suspend () -> Unit = {},
) {
    private val dayRecordDao = database.dayRecordDao()
    private val streakStateDao = database.streakStateDao()
    private val taskDao = database.taskDao()
    private val habitDao = database.habitDao()
    private val habitLogDao = database.habitLogDao()

    fun observeStreakState(): Flow<StreakState> =
        streakStateDao.observe().map { it ?: StreakState() }

    fun observeDayRecords(start: LocalDate, end: LocalDate): Flow<List<DayRecord>> =
        dayRecordDao.observeRange(start, end)

    fun observeTodayRecord(): Flow<DayRecord?> =
        combine(
            preferencesRepository.preferences,
            dayRecordDao.observeAll(),
        ) { prefs, records ->
            val today = streakEngine.today(prefs.dayStartHour)
            records.firstOrNull { it.date == today }
        }

    suspend fun recordAppOpened(): StreakEvaluationSummary {
        val prefs = preferencesRepository.preferences.first()
        val summary = evaluatePendingDaysInternal(prefs)
        val today = streakEngine.today(prefs.dayStartHour)

        if (summary.state.lastEvaluatedDate == null) {
            streakStateDao.upsert(summary.state.copy(lastEvaluatedDate = today.minusDays(1)))
        }

        val prioritySatisfiedToday = isPrioritySatisfied(today, prefs.dayStartHour)
        dayRecordDao.upsert(
            DayRecord(
                date = today,
                opened = true,
                prioritySatisfied = prioritySatisfiedToday,
                status = DayStatus.PENDING,
            ),
        )

        val latestState = streakStateDao.get() ?: summary.state
        onStreakChanged()
        return summary.copy(state = latestState)
    }

    suspend fun evaluatePendingDays(): StreakEvaluationSummary {
        val prefs = preferencesRepository.preferences.first()
        val summary = evaluatePendingDaysInternal(prefs)
        onStreakChanged()
        return summary
    }

    suspend fun refreshTodayProgress(): DayRecord {
        val prefs = preferencesRepository.preferences.first()
        val today = streakEngine.today(prefs.dayStartHour)
        val existing = dayRecordDao.getByDate(today)
        val prioritySatisfied = isPrioritySatisfied(today, prefs.dayStartHour)
        val updated = DayRecord(
            date = today,
            opened = existing?.opened ?: false,
            prioritySatisfied = prioritySatisfied,
            status = DayStatus.PENDING,
        )
        dayRecordDao.upsert(updated)
        onStreakChanged()
        return updated
    }

    suspend fun scheduleRestWeekdayChange(newWeekday: DayOfWeek) {
        val prefs = preferencesRepository.preferences.first()
        val today = streakEngine.today(prefs.dayStartHour)
        val effectiveDate = streakEngine.nextWeekStart(today)
        preferencesRepository.update { current ->
            if (current.restWeekday == newWeekday) {
                current.copy(
                    pendingRestWeekday = null,
                    pendingRestWeekdayEffectiveDate = null,
                )
            } else {
                current.copy(
                    pendingRestWeekday = newWeekday,
                    pendingRestWeekdayEffectiveDate = effectiveDate,
                )
            }
        }
    }

    private suspend fun evaluatePendingDaysInternal(prefs: UserPreferences): StreakEvaluationSummary {
        val currentState = streakStateDao.get() ?: StreakState()
        val today = streakEngine.today(prefs.dayStartHour)
        val yesterday = today.minusDays(1)
        val existingRecords = dayRecordDao.observeAll().first()
        val existingByDate = existingRecords.associateBy { it.date }
        val earliestRecordDate = existingRecords.minOfOrNull { it.date }

        val startDate = when {
            currentState.lastEvaluatedDate != null -> currentState.lastEvaluatedDate.plusDays(1)
            earliestRecordDate != null -> earliestRecordDate
            else -> null
        }

        val activitiesByDate = if (startDate != null && !startDate.isAfter(yesterday)) {
            buildActivitiesMap(startDate, yesterday, existingByDate, prefs.dayStartHour)
        } else {
            emptyMap()
        }

        val result = streakEngine.evaluateUpToYesterday(
            initialState = currentState.toSnapshot(),
            policy = StreakPolicy(
                mode = prefs.streakMode,
                restDaySchedule = RestDaySchedule(
                    currentWeekday = prefs.restWeekday,
                    pendingWeekday = prefs.pendingRestWeekday,
                    effectiveFrom = prefs.pendingRestWeekdayEffectiveDate,
                ),
                dayStartHour = prefs.dayStartHour,
            ),
            activitiesByDate = activitiesByDate,
            earliestRecordDate = earliestRecordDate,
        )

        val persistedDays = result.evaluatedDays.map { evaluated ->
            DayRecord(
                date = evaluated.date,
                opened = evaluated.opened,
                prioritySatisfied = evaluated.prioritySatisfied,
                status = evaluated.status,
            ).also { dayRecordDao.upsert(it) }
        }

        val updatedState = result.state.toEntity()
        if (result.evaluatedDays.isNotEmpty() || currentState.lastEvaluatedDate != updatedState.lastEvaluatedDate) {
            streakStateDao.upsert(updatedState)
        }

        promotePendingRestWeekdayIfEffective(preferencesRepository, prefs, today)

        return StreakEvaluationSummary(
            state = updatedState,
            evaluatedDays = persistedDays,
            graceUsed = result.graceUsed,
            streakBroken = result.streakBroken,
        )
    }

    private suspend fun buildActivitiesMap(
        startDate: LocalDate,
        endDate: LocalDate,
        existingByDate: Map<LocalDate, DayRecord>,
        dayStartHour: Int,
    ): Map<LocalDate, DayActivity> {
        val tasks = taskDao.observeAll().first().map { task ->
            PriorityTaskSnapshot(
                dueDate = task.dueDate,
                isDone = task.isDone,
                doneAt = task.doneAt,
                isPriority = task.priority == TaskPriority.HIGH,
            )
        }
        val habits = habitDao.observeEnabled().first()

        val result = mutableMapOf<LocalDate, DayActivity>()
        var cursor = startDate
        while (!cursor.isAfter(endDate)) {
            val opened = existingByDate[cursor]?.opened ?: false
            val prioritySatisfied = if (opened) {
                val logsByHabitId = habitLogDao.observeForDate(cursor).first().associateBy { it.habitId }
                val habitSnapshots = habits.map { habit ->
                    PriorityHabitSnapshot(
                        isPriority = habit.isPriority,
                        enabled = habit.enabled,
                        dailyGoal = habit.dailyGoal,
                        loggedCount = logsByHabitId[habit.id]?.count ?: 0,
                    )
                }
                streakEngine.isPrioritySatisfiedForDay(cursor, tasks, habitSnapshots, dayStartHour)
            } else {
                false
            }
            result[cursor] = DayActivity(opened = opened, prioritySatisfied = prioritySatisfied)
            cursor = cursor.plusDays(1)
        }
        return result
    }

    private suspend fun isPrioritySatisfied(
        date: LocalDate,
        dayStartHour: Int,
    ): Boolean {
        val tasks = taskDao.observeAll().first().map { task ->
            PriorityTaskSnapshot(
                dueDate = task.dueDate,
                isDone = task.isDone,
                doneAt = task.doneAt,
                isPriority = task.priority == TaskPriority.HIGH,
            )
        }
        val habits = habitDao.observeEnabled().first()
        val logsByHabitId = habitLogDao.observeForDate(date).first().associateBy { it.habitId }
        val habitSnapshots = habits.map { habit ->
            PriorityHabitSnapshot(
                isPriority = habit.isPriority,
                enabled = habit.enabled,
                dailyGoal = habit.dailyGoal,
                loggedCount = logsByHabitId[habit.id]?.count ?: 0,
            )
        }
        return streakEngine.isPrioritySatisfiedForDay(date, tasks, habitSnapshots, dayStartHour)
    }
}

private suspend fun promotePendingRestWeekdayIfEffective(
    preferencesRepository: PreferencesRepository,
    prefs: UserPreferences,
    today: LocalDate,
) {
    val pending = prefs.pendingRestWeekday
    val effective = prefs.pendingRestWeekdayEffectiveDate
    if (pending != null && effective != null && !today.isBefore(effective)) {
        preferencesRepository.update { current ->
            current.copy(
                restWeekday = pending,
                pendingRestWeekday = null,
                pendingRestWeekdayEffectiveDate = null,
            )
        }
    }
}

private fun StreakState.toSnapshot(): StreakSnapshot = StreakSnapshot(
    current = current,
    best = best,
    lastEvaluatedDate = lastEvaluatedDate,
    graceAvailable = graceAvailable,
    graceProgress = graceProgress,
)

private fun StreakSnapshot.toEntity(): StreakState = StreakState(
    id = 1,
    current = current,
    best = best,
    lastEvaluatedDate = lastEvaluatedDate,
    graceAvailable = graceAvailable,
    graceProgress = graceProgress,
)
