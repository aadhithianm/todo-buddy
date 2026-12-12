package io.github.aadhithianm.taskbuddy.engine

import java.time.Clock
import java.time.Duration
import java.time.Instant

enum class PomodoroPhase {
    IDLE,
    FOCUS,
    SHORT_BREAK,
    LONG_BREAK,
}

data class PomodoroConfig(
    val focusMinutes: Int = DEFAULT_FOCUS_MINUTES,
    val shortBreakMinutes: Int = DEFAULT_SHORT_BREAK_MINUTES,
    val longBreakMinutes: Int = DEFAULT_LONG_BREAK_MINUTES,
    val sessionsBeforeLongBreak: Int = DEFAULT_SESSIONS_BEFORE_LONG_BREAK,
) {
    companion object {
        const val DEFAULT_FOCUS_MINUTES = 25
        const val DEFAULT_SHORT_BREAK_MINUTES = 5
        const val DEFAULT_LONG_BREAK_MINUTES = 15
        const val DEFAULT_SESSIONS_BEFORE_LONG_BREAK = 4
    }
}

data class PomodoroState(
    val phase: PomodoroPhase = PomodoroPhase.IDLE,
    val isRunning: Boolean = false,
    val remainingSeconds: Int = PomodoroConfig.DEFAULT_FOCUS_MINUTES * SECONDS_PER_MINUTE,
    val totalPhaseSeconds: Int = PomodoroConfig.DEFAULT_FOCUS_MINUTES * SECONDS_PER_MINUTE,
    val completedFocusSessions: Int = 0,
    val lastPhaseStartedAt: Instant? = null,
) {
    val progressFraction: Float
        get() = if (totalPhaseSeconds <= 0) {
            0f
        } else {
            ((totalPhaseSeconds - remainingSeconds).toFloat() / totalPhaseSeconds.toFloat()).coerceIn(0f, 1f)
        }

    fun petEmotion(): PetEmotion = when (phase) {
        PomodoroPhase.IDLE -> PetEmotion.IDLE
        PomodoroPhase.FOCUS -> if (isRunning) PetEmotion.CHEERING_ON else PetEmotion.IDLE
        PomodoroPhase.SHORT_BREAK, PomodoroPhase.LONG_BREAK -> PetEmotion.HAPPY
    }

    companion object {
        private const val SECONDS_PER_MINUTE = 60
    }
}

class PomodoroEngine(
    private val clock: Clock,
    private val config: PomodoroConfig = PomodoroConfig(),
) {
    fun initialState(): PomodoroState {
        val focusSeconds = config.focusMinutes * SECONDS_PER_MINUTE
        return PomodoroState(
            phase = PomodoroPhase.IDLE,
            isRunning = false,
            remainingSeconds = focusSeconds,
            totalPhaseSeconds = focusSeconds,
        )
    }

    fun startFocus(state: PomodoroState): PomodoroState {
        val focusSeconds = config.focusMinutes * SECONDS_PER_MINUTE
        return state.copy(
            phase = PomodoroPhase.FOCUS,
            isRunning = true,
            remainingSeconds = if (state.phase == PomodoroPhase.FOCUS) state.remainingSeconds else focusSeconds,
            totalPhaseSeconds = focusSeconds,
            lastPhaseStartedAt = clock.instant(),
        )
    }

    fun pause(state: PomodoroState): PomodoroState =
        if (!state.isRunning) state else state.copy(isRunning = false)

    fun resume(state: PomodoroState): PomodoroState =
        if (state.phase == PomodoroPhase.IDLE || state.isRunning) {
            state
        } else {
            state.copy(isRunning = true, lastPhaseStartedAt = clock.instant())
        }

    fun reset(state: PomodoroState): PomodoroState {
        val focusSeconds = config.focusMinutes * SECONDS_PER_MINUTE
        return state.copy(
            phase = PomodoroPhase.IDLE,
            isRunning = false,
            remainingSeconds = focusSeconds,
            totalPhaseSeconds = focusSeconds,
            lastPhaseStartedAt = null,
        )
    }

    fun tick(state: PomodoroState, elapsedSeconds: Int = 1): Pair<PomodoroState, Boolean> = when {
        !state.isRunning || state.phase == PomodoroPhase.IDLE || elapsedSeconds <= 0 -> state to false
        else -> {
            val nextRemaining = (state.remainingSeconds - elapsedSeconds).coerceAtLeast(0)
            if (nextRemaining > 0) {
                state.copy(remainingSeconds = nextRemaining) to false
            } else {
                completeCurrentPhase(state)
            }
        }
    }

    fun syncToNow(state: PomodoroState): Pair<PomodoroState, Boolean> {
        val startedAt = state.lastPhaseStartedAt
        return if (startedAt == null || !state.isRunning) {
            state to false
        } else {
            val elapsed = Duration.between(startedAt, clock.instant()).seconds.toInt().coerceAtLeast(0)
            tick(state, elapsed)
        }
    }

    fun skipBreak(state: PomodoroState): PomodoroState {
        if (state.phase != PomodoroPhase.SHORT_BREAK && state.phase != PomodoroPhase.LONG_BREAK) {
            return state
        }
        val focusSeconds = config.focusMinutes * SECONDS_PER_MINUTE
        return state.copy(
            phase = PomodoroPhase.IDLE,
            isRunning = false,
            remainingSeconds = focusSeconds,
            totalPhaseSeconds = focusSeconds,
            lastPhaseStartedAt = null,
        )
    }

    private fun completeCurrentPhase(state: PomodoroState): Pair<PomodoroState, Boolean> {
        return when (state.phase) {
            PomodoroPhase.FOCUS -> {
                val nextCompleted = state.completedFocusSessions + 1
                val isLongBreak = nextCompleted % config.sessionsBeforeLongBreak == 0
                val nextPhase = if (isLongBreak) PomodoroPhase.LONG_BREAK else PomodoroPhase.SHORT_BREAK
                val breakSeconds = (if (isLongBreak) config.longBreakMinutes else config.shortBreakMinutes) *
                    SECONDS_PER_MINUTE
                state.copy(
                    phase = nextPhase,
                    isRunning = true,
                    remainingSeconds = breakSeconds,
                    totalPhaseSeconds = breakSeconds,
                    completedFocusSessions = nextCompleted,
                    lastPhaseStartedAt = clock.instant(),
                ) to true
            }
            PomodoroPhase.SHORT_BREAK, PomodoroPhase.LONG_BREAK, PomodoroPhase.IDLE -> {
                val focusSeconds = config.focusMinutes * SECONDS_PER_MINUTE
                state.copy(
                    phase = PomodoroPhase.IDLE,
                    isRunning = false,
                    remainingSeconds = focusSeconds,
                    totalPhaseSeconds = focusSeconds,
                    lastPhaseStartedAt = null,
                ) to false
            }
        }
    }

    companion object {
        private const val SECONDS_PER_MINUTE = 60
    }
}
