package io.github.aadhithianm.taskbuddy.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class PomodoroEngineTest {
    private val fixedClock = Clock.fixed(Instant.parse("2026-12-12T10:00:00Z"), ZoneOffset.UTC)

    @Test
    fun `completing focus session transitions to short break and increments count`() {
        val engine = PomodoroEngine(
            clock = fixedClock,
            config = PomodoroConfig(focusMinutes = 1, shortBreakMinutes = 1, longBreakMinutes = 3),
        )
        val started = engine.startFocus(engine.initialState())
        assertEquals(PomodoroPhase.FOCUS, started.phase)
        assertEquals(PetEmotion.CHEERING_ON, started.petEmotion())

        val (afterHalf, completedHalf) = engine.tick(started, elapsedSeconds = 30)
        assertFalse(completedHalf)
        assertEquals(30, afterHalf.remainingSeconds)

        val (afterFinish, completedFocus) = engine.tick(afterHalf, elapsedSeconds = 30)
        assertTrue(completedFocus)
        assertEquals(PomodoroPhase.SHORT_BREAK, afterFinish.phase)
        assertEquals(1, afterFinish.completedFocusSessions)
        assertEquals(PetEmotion.HAPPY, afterFinish.petEmotion())
    }

    @Test
    fun `every fourth focus session triggers long break`() {
        val engine = PomodoroEngine(
            clock = fixedClock,
            config = PomodoroConfig(
                focusMinutes = 1,
                shortBreakMinutes = 1,
                longBreakMinutes = 5,
                sessionsBeforeLongBreak = 4,
            ),
        )
        var state = engine.initialState().copy(completedFocusSessions = 3)
        state = engine.startFocus(state)
        val (afterFourth, completed) = engine.tick(state, elapsedSeconds = 60)
        assertTrue(completed)
        assertEquals(PomodoroPhase.LONG_BREAK, afterFourth.phase)
        assertEquals(300, afterFourth.totalPhaseSeconds)
    }

    @Test
    fun `pause resume reset and skip break behave deterministically`() {
        val engine = PomodoroEngine(clock = fixedClock)
        val running = engine.startFocus(engine.initialState())
        val paused = engine.pause(running)
        assertFalse(paused.isRunning)
        assertEquals(PetEmotion.IDLE, paused.petEmotion())

        val resumed = engine.resume(paused)
        assertTrue(resumed.isRunning)

        val reset = engine.reset(resumed)
        assertEquals(PomodoroPhase.IDLE, reset.phase)
        assertFalse(reset.isRunning)
    }
}
