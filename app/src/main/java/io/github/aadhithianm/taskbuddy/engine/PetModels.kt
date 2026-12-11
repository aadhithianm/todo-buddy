package io.github.aadhithianm.taskbuddy.engine

import java.time.Instant

enum class PetEmotion {
    IDLE,
    HAPPY,
    EXCITED,
    PROUD,
    SLEEPY,
    WORRIED,
    SAD,
    CHEERING_ON,
    ;

    val riveIndex: Int
        get() = ordinal
}

enum class PetPersonality {
    CHEERY,
    CALM,
    CHEEKY,
}

sealed interface PetEvent {
    val key: String

    data object AppOpened : PetEvent {
        override val key: String = "APP_OPENED"
    }

    data class TaskCompleted(val taskTitle: String? = null) : PetEvent {
        override val key: String = "TASK_COMPLETED"
    }

    data class AllPriorityDone(val streakGrew: Boolean = false) : PetEvent {
        override val key: String = "ALL_PRIORITY_DONE"
    }

    data class PriorityPendingLate(val count: Int) : PetEvent {
        override val key: String = "PRIORITY_PENDING_LATE"
    }

    data object StreakSavedByGrace : PetEvent {
        override val key: String = "STREAK_SAVED_BY_GRACE"
    }

    data class StreakBroken(val isSubsequentOpen: Boolean = false) : PetEvent {
        override val key: String = "STREAK_BROKEN"
    }

    data object LateNightOrInactive : PetEvent {
        override val key: String = "LATE_NIGHT_OR_INACTIVE"
    }

    data object PetTapped : PetEvent {
        override val key: String = "PET_TAPPED"
    }

    data object PetLongPressed : PetEvent {
        override val key: String = "PET_LONG_PRESSED"
    }

    data object WaterGoalHit : PetEvent {
        override val key: String = "WATER_GOAL_HIT"
    }

    data class CheeringOn(
        val taskTitle: String? = null,
        val count: Int = 1,
    ) : PetEvent {
        override val key: String = "CHEERING_ON"
    }
}

data class PetRosterEntry(
    val id: String,
    val displayName: String,
    val species: String,
    val defaultName: String,
    val personality: PetPersonality,
    val riveAssetPath: String,
)

data class PetMoodInput(
    val totalTasksToday: Int = 0,
    val completedTasksToday: Int = 0,
    val priorityTasksRemaining: Int = 0,
    val streakGrewToday: Boolean = false,
    val streakSavedByGrace: Boolean = false,
    val streakBroken: Boolean = false,
    val waterGoalHit: Boolean = false,
    val lastInteractionAt: Instant? = null,
    val lateDayStartHour: Int = DEFAULT_LATE_DAY_HOUR,
    val sleepStartHour: Int = DEFAULT_SLEEP_START_HOUR,
    val sleepEndHour: Int = DEFAULT_SLEEP_END_HOUR,
    val inactivitySleepHours: Long = DEFAULT_INACTIVITY_SLEEP_HOURS,
) {
    companion object {
        const val DEFAULT_LATE_DAY_HOUR = 18
        const val DEFAULT_SLEEP_START_HOUR = 22
        const val DEFAULT_SLEEP_END_HOUR = 5
        const val DEFAULT_INACTIVITY_SLEEP_HOURS = 6L
    }
}
