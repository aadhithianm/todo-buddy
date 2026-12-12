package io.github.aadhithianm.taskbuddy.engine

import io.github.aadhithianm.taskbuddy.data.local.entity.DayStatus
import io.github.aadhithianm.taskbuddy.data.repository.StreakMode
import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

data class StreakSnapshot(
    val current: Int = 0,
    val best: Int = 0,
    val lastEvaluatedDate: LocalDate? = null,
    val graceAvailable: Boolean = true,
    val graceProgress: Int = 0,
)

data class DayActivity(
    val opened: Boolean = false,
    val prioritySatisfied: Boolean = false,
) {
    val isCompleted: Boolean
        get() = opened && prioritySatisfied
}

data class RestDaySchedule(
    val currentWeekday: DayOfWeek = DayOfWeek.SUNDAY,
    val pendingWeekday: DayOfWeek? = null,
    val effectiveFrom: LocalDate? = null,
) {
    fun weekdayFor(date: LocalDate): DayOfWeek {
        val pending = pendingWeekday
        val effective = effectiveFrom
        return if (pending != null && effective != null && !date.isBefore(effective)) {
            pending
        } else {
            currentWeekday
        }
    }
}

data class PriorityTaskSnapshot(
    val dueDate: LocalDate?,
    val isDone: Boolean,
    val doneAt: Instant?,
    val isPriority: Boolean,
)

data class PriorityHabitSnapshot(
    val isPriority: Boolean,
    val enabled: Boolean,
    val dailyGoal: Int,
    val loggedCount: Int,
)

data class StreakPolicy(
    val mode: StreakMode = StreakMode.GENTLE,
    val restDaySchedule: RestDaySchedule = RestDaySchedule(),
    val dayStartHour: Int = 0,
)

data class EvaluatedDay(
    val date: LocalDate,
    val opened: Boolean,
    val prioritySatisfied: Boolean,
    val status: DayStatus,
)

data class StreakEvaluationResult(
    val state: StreakSnapshot,
    val evaluatedDays: List<EvaluatedDay>,
    val graceUsed: Boolean = false,
    val streakBroken: Boolean = false,
)

class StreakEngine(
    private val clock: Clock = Clock.systemDefaultZone(),
    private val zoneId: ZoneId = clock.zone,
) {
    fun today(dayStartHour: Int = 0): LocalDate =
        logicalDateFor(clock.instant(), dayStartHour)

    fun logicalDateFor(
        instant: Instant,
        dayStartHour: Int = 0,
    ): LocalDate {
        require(dayStartHour in 0..MAX_HOUR_OF_DAY) {
            "dayStartHour must be between 0 and $MAX_HOUR_OF_DAY"
        }
        val zoned = instant.atZone(zoneId)
        val localDate = zoned.toLocalDate()
        return if (dayStartHour > 0 && zoned.hour < dayStartHour) {
            localDate.minusDays(1)
        } else {
            localDate
        }
    }

    fun startOfLogicalDay(
        date: LocalDate,
        dayStartHour: Int = 0,
    ): Instant {
        require(dayStartHour in 0..MAX_HOUR_OF_DAY) {
            "dayStartHour must be between 0 and $MAX_HOUR_OF_DAY"
        }
        return date.atTime(dayStartHour, 0).atZone(zoneId).toInstant()
    }

    fun endOfLogicalDay(
        date: LocalDate,
        dayStartHour: Int = 0,
    ): Instant = startOfLogicalDay(date.plusDays(1), dayStartHour)

    fun nextWeekStart(date: LocalDate): LocalDate =
        date.with(TemporalAdjusters.next(DayOfWeek.MONDAY))

    fun isPrioritySatisfiedForDay(
        date: LocalDate,
        tasks: List<PriorityTaskSnapshot>,
        habits: List<PriorityHabitSnapshot>,
        dayStartHour: Int = 0,
    ): Boolean {
        val dayEnd = endOfLogicalDay(date, dayStartHour)
        val allTasksSatisfied = tasks
            .filter { it.isPriority && it.dueDate != null && !it.dueDate.isAfter(date) }
            .all { task ->
                task.isDone && task.doneAt != null && task.doneAt.isBefore(dayEnd)
            }
        if (!allTasksSatisfied) return false

        return habits
            .filter { it.enabled && it.isPriority }
            .all { habit -> habit.loggedCount >= habit.dailyGoal }
    }

    fun evaluateUpToYesterday(
        initialState: StreakSnapshot,
        policy: StreakPolicy = StreakPolicy(),
        activitiesByDate: Map<LocalDate, DayActivity> = emptyMap(),
        earliestRecordDate: LocalDate? = null,
    ): StreakEvaluationResult {
        val yesterday = today(policy.dayStartHour).minusDays(1)
        val startDate = resolveStartDate(
            lastEvaluatedDate = initialState.lastEvaluatedDate,
            earliestRecordDate = earliestRecordDate,
            activitiesByDate = activitiesByDate,
            yesterday = yesterday,
        )

        var result = StreakEvaluationResult(
            state = initialState,
            evaluatedDays = emptyList(),
        )

        if (startDate != null && !startDate.isAfter(yesterday)) {
            var state = initialState
            val evaluated = mutableListOf<EvaluatedDay>()
            var graceUsed = false
            var streakBroken = false

            var cursor: LocalDate = startDate
            while (!cursor.isAfter(yesterday)) {
                val activity = activitiesByDate[cursor] ?: DayActivity()
                val step = evaluateSingleDay(
                    date = cursor,
                    activity = activity,
                    state = state,
                    mode = policy.mode,
                    restWeekday = policy.restDaySchedule.weekdayFor(cursor),
                )
                state = step.nextState
                evaluated += step.evaluatedDay
                if (step.evaluatedDay.status == DayStatus.GRACED) {
                    graceUsed = true
                } else if (step.evaluatedDay.status == DayStatus.BROKEN) {
                    streakBroken = true
                }
                cursor = cursor.plusDays(1)
            }

            result = StreakEvaluationResult(
                state = state,
                evaluatedDays = evaluated,
                graceUsed = graceUsed,
                streakBroken = streakBroken,
            )
        }

        return result
    }

    private fun resolveStartDate(
        lastEvaluatedDate: LocalDate?,
        earliestRecordDate: LocalDate?,
        activitiesByDate: Map<LocalDate, DayActivity>,
        yesterday: LocalDate,
    ): LocalDate? = when {
        lastEvaluatedDate != null -> lastEvaluatedDate.plusDays(1)
        earliestRecordDate != null -> earliestRecordDate
        activitiesByDate.isNotEmpty() -> activitiesByDate.keys.minOrNull()
        else -> null
    }?.takeIf { !it.isAfter(yesterday) }

    private fun evaluateSingleDay(
        date: LocalDate,
        activity: DayActivity,
        state: StreakSnapshot,
        mode: StreakMode,
        restWeekday: DayOfWeek,
    ): SingleDayStep = when {
        activity.isCompleted -> completeDayStep(date, activity, state, mode)
        mode == StreakMode.REST_DAY && date.dayOfWeek == restWeekday -> SingleDayStep(
            nextState = state.copy(lastEvaluatedDate = date),
            evaluatedDay = EvaluatedDay(date, activity.opened, activity.prioritySatisfied, DayStatus.RESTED),
        )
        mode == StreakMode.GENTLE && state.graceAvailable && state.current > 0 -> SingleDayStep(
            nextState = state.copy(lastEvaluatedDate = date, graceAvailable = false, graceProgress = 0),
            evaluatedDay = EvaluatedDay(date, activity.opened, activity.prioritySatisfied, DayStatus.GRACED),
        )
        else -> SingleDayStep(
            nextState = state.copy(current = 0, lastEvaluatedDate = date, graceProgress = 0),
            evaluatedDay = EvaluatedDay(date, activity.opened, activity.prioritySatisfied, DayStatus.BROKEN),
        )
    }

    private fun completeDayStep(
        date: LocalDate,
        activity: DayActivity,
        state: StreakSnapshot,
        mode: StreakMode,
    ): SingleDayStep {
        val nextCurrent = state.current + 1
        val nextBest = maxOf(state.best, nextCurrent)
        val (nextGraceAvailable, nextGraceProgress) = updateGraceOnComplete(state, mode, GRACE_REGAIN_DAYS)
        return SingleDayStep(
            nextState = state.copy(
                current = nextCurrent,
                best = nextBest,
                lastEvaluatedDate = date,
                graceAvailable = nextGraceAvailable,
                graceProgress = nextGraceProgress,
            ),
            evaluatedDay = EvaluatedDay(
                date = date,
                opened = activity.opened,
                prioritySatisfied = activity.prioritySatisfied,
                status = DayStatus.COMPLETED,
            ),
        )
    }

    private data class SingleDayStep(
        val nextState: StreakSnapshot,
        val evaluatedDay: EvaluatedDay,
    )

    companion object {
        const val GRACE_REGAIN_DAYS = 7
        private const val MAX_HOUR_OF_DAY = 23
    }
}

private fun updateGraceOnComplete(
    state: StreakSnapshot,
    mode: StreakMode,
    graceRegainDays: Int,
): Pair<Boolean, Int> {
    if (mode != StreakMode.GENTLE || state.graceAvailable) {
        return state.graceAvailable to state.graceProgress
    }
    val nextProgress = state.graceProgress + 1
    return if (nextProgress >= graceRegainDays) {
        true to 0
    } else {
        false to nextProgress
    }
}
