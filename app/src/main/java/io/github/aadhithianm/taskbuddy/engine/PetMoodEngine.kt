package io.github.aadhithianm.taskbuddy.engine

import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

class PetMoodEngine(
    private val clock: Clock = Clock.systemDefaultZone(),
    private val zoneId: ZoneId = clock.zone,
) {
    fun deriveMood(
        input: PetMoodInput,
        event: PetEvent? = null,
    ): PetEmotion = when (event) {
        null, is PetEvent.AppOpened -> deriveFromInput(input)
        else -> deriveFromEvent(input, event)
    }

    private fun deriveFromEvent(
        input: PetMoodInput,
        event: PetEvent,
    ): PetEmotion = when (event) {
        is PetEvent.TaskCompleted -> moodForTaskCompleted(input)
        is PetEvent.AllPriorityDone -> moodForAllPriorityDone(input, event)
        is PetEvent.PriorityPendingLate -> PetEmotion.WORRIED
        is PetEvent.StreakSavedByGrace, is PetEvent.StreakBroken -> PetEmotion.SAD
        is PetEvent.LateNightOrInactive -> PetEmotion.SLEEPY
        is PetEvent.PetTapped -> PetEmotion.HAPPY
        is PetEvent.PetLongPressed -> PetEmotion.PROUD
        is PetEvent.WaterGoalHit -> PetEmotion.EXCITED
        is PetEvent.CheeringOn -> PetEmotion.CHEERING_ON
        is PetEvent.AppOpened -> deriveFromInput(input)
    }

    private fun moodForTaskCompleted(input: PetMoodInput): PetEmotion = when {
        !isAllTasksDone(input) -> PetEmotion.HAPPY
        input.streakGrewToday -> PetEmotion.EXCITED
        else -> PetEmotion.PROUD
    }

    private fun moodForAllPriorityDone(
        input: PetMoodInput,
        event: PetEvent.AllPriorityDone,
    ): PetEmotion = if (event.streakGrew || input.streakGrewToday) {
        PetEmotion.EXCITED
    } else {
        PetEmotion.PROUD
    }

    private fun deriveFromInput(input: PetMoodInput): PetEmotion {
        val now = clock.instant()
        val hour = LocalTime.ofInstant(now, zoneId).hour

        return when {
            isSleepy(input, now, hour) -> PetEmotion.SLEEPY
            input.streakBroken || input.streakSavedByGrace -> PetEmotion.SAD
            input.priorityTasksRemaining > 0 && hour >= input.lateDayStartHour -> PetEmotion.WORRIED
            isAllTasksDone(input) -> if (input.streakGrewToday) PetEmotion.EXCITED else PetEmotion.PROUD
            input.waterGoalHit -> PetEmotion.HAPPY
            hasPendingTasks(input) -> PetEmotion.CHEERING_ON
            else -> PetEmotion.IDLE
        }
    }

    private fun isSleepy(input: PetMoodInput, now: Instant, hour: Int): Boolean {
        val isSleepTime = hour >= input.sleepStartHour || hour < input.sleepEndHour
        val isInactiveLong = input.lastInteractionAt != null &&
            Duration.between(input.lastInteractionAt, now).toHours() >= input.inactivitySleepHours
        return isSleepTime || isInactiveLong
    }

    private fun isAllTasksDone(input: PetMoodInput): Boolean =
        input.totalTasksToday > 0 &&
            input.completedTasksToday >= input.totalTasksToday &&
            input.priorityTasksRemaining == 0

    private fun hasPendingTasks(input: PetMoodInput): Boolean =
        input.priorityTasksRemaining > 0 ||
            (input.totalTasksToday > 0 && input.completedTasksToday < input.totalTasksToday)
}
