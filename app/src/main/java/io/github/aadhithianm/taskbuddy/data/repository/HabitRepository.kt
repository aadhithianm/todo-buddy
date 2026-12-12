package io.github.aadhithianm.taskbuddy.data.repository

import io.github.aadhithianm.taskbuddy.core.time.TimeProvider
import io.github.aadhithianm.taskbuddy.data.local.dao.HabitDao
import io.github.aadhithianm.taskbuddy.data.local.dao.HabitLogDao
import io.github.aadhithianm.taskbuddy.data.local.entity.Habit
import io.github.aadhithianm.taskbuddy.data.local.entity.HabitKind
import io.github.aadhithianm.taskbuddy.data.local.entity.HabitLog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.LocalTime

class HabitRepository(
    private val habitDao: HabitDao,
    private val habitLogDao: HabitLogDao,
    private val timeProvider: TimeProvider,
    private val onHabitsChanged: suspend () -> Unit = {},
) {
    fun observeAllHabits(): Flow<List<Habit>> = habitDao.observeAll()

    fun observeWaterHabit(): Flow<Habit?> = habitDao.observeAll().map { habits ->
        habits.firstOrNull { it.kind == HabitKind.WATER }
    }

    fun observeLogForHabitOnDate(habitId: Long, date: LocalDate): Flow<HabitLog?> =
        habitLogDao.observeForHabitOnDate(habitId, date)

    fun observeTodayWaterLog(): Flow<HabitLog?> {
        val today = timeProvider.today()
        return combine(observeWaterHabit(), habitLogDao.observeForDate(today)) { water, logs ->
            water?.let { habit -> logs.firstOrNull { it.habitId == habit.id } }
        }
    }

    suspend fun ensureDefaultWaterHabit(): Habit {
        val existing = habitDao.observeAll().first().firstOrNull { it.kind == HabitKind.WATER }
        if (existing != null) return existing

        val defaultWater = Habit(
            name = DEFAULT_WATER_NAME,
            kind = HabitKind.WATER,
            dailyGoal = DEFAULT_WATER_GOAL,
            unit = DEFAULT_WATER_UNIT,
            wakeStart = DEFAULT_WAKE_START,
            wakeEnd = DEFAULT_WAKE_END,
            isPriority = false,
            enabled = true,
        )
        val id = habitDao.insert(defaultWater)
        return defaultWater.copy(id = id)
    }

    suspend fun logWater(
        delta: Int = 1,
        date: LocalDate = timeProvider.today(),
    ): HabitLog {
        val waterHabit = ensureDefaultWaterHabit()
        return logHabit(habitId = waterHabit.id, delta = delta, date = date)
    }

    suspend fun logHabit(
        habitId: Long,
        delta: Int = 1,
        date: LocalDate = timeProvider.today(),
    ): HabitLog {
        val existing = habitLogDao.getForHabitOnDate(habitId, date)
        val nextCount = ((existing?.count ?: 0) + delta).coerceAtLeast(0)
        val log = HabitLog(
            id = existing?.id ?: 0,
            habitId = habitId,
            date = date,
            count = nextCount,
        )
        val id = habitLogDao.upsert(log)
        onHabitsChanged()
        return if (log.id == 0L) log.copy(id = id) else log
    }

    suspend fun setHabitCount(
        habitId: Long,
        count: Int,
        date: LocalDate = timeProvider.today(),
    ): HabitLog {
        val existing = habitLogDao.getForHabitOnDate(habitId, date)
        val log = HabitLog(
            id = existing?.id ?: 0,
            habitId = habitId,
            date = date,
            count = count.coerceAtLeast(0),
        )
        val id = habitLogDao.upsert(log)
        onHabitsChanged()
        return if (log.id == 0L) log.copy(id = id) else log
    }

    suspend fun createHabit(habit: Habit): Long {
        val trimmedName = habit.name.trim()
        require(trimmedName.isNotEmpty()) { "Habit name must not be blank" }
        require(habit.dailyGoal > 0) { "Daily goal must be positive" }
        return habitDao.insert(habit.copy(name = trimmedName))
    }

    suspend fun updateHabit(habit: Habit) {
        val trimmedName = habit.name.trim()
        require(trimmedName.isNotEmpty()) { "Habit name must not be blank" }
        require(habit.dailyGoal > 0) { "Daily goal must be positive" }
        habitDao.update(habit.copy(name = trimmedName))
        onHabitsChanged()
    }

    companion object {
        const val DEFAULT_WATER_NAME = "Water"
        const val DEFAULT_WATER_GOAL = 8
        const val DEFAULT_WATER_UNIT = "glasses"
        val DEFAULT_WAKE_START: LocalTime = LocalTime.of(8, 0)
        val DEFAULT_WAKE_END: LocalTime = LocalTime.of(22, 0)
    }
}
