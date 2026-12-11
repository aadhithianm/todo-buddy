package io.github.aadhithianm.taskbuddy.engine

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneId

class PetMoodEngineTest {
    private val zone: ZoneId = ZoneId.of("UTC")

    private fun engineAt(isoInstant: String): PetMoodEngine =
        PetMoodEngine(
            clock = Clock.fixed(Instant.parse(isoInstant), zone),
            zoneId = zone,
        )

    @Test
    fun `pet emotions have expected rive indices 0 through 7`() {
        val expected = listOf(
            PetEmotion.IDLE to 0,
            PetEmotion.HAPPY to 1,
            PetEmotion.EXCITED to 2,
            PetEmotion.PROUD to 3,
            PetEmotion.SLEEPY to 4,
            PetEmotion.WORRIED to 5,
            PetEmotion.SAD to 6,
            PetEmotion.CHEERING_ON to 7,
        )
        assertEquals(expected.size, PetEmotion.entries.size)
        for ((emotion, index) in expected) {
            assertEquals(index, emotion.riveIndex)
        }
    }

    @Test
    fun `every emotion is reachable from real events`() {
        val engine = engineAt("2026-12-11T10:00:00Z")
        val emptyDay = PetMoodInput()

        val reached = setOf(
            engine.deriveMood(emptyDay, PetEvent.AppOpened),
            engine.deriveMood(emptyDay, PetEvent.TaskCompleted("Read ch 4")),
            engine.deriveMood(emptyDay, PetEvent.WaterGoalHit),
            engine.deriveMood(emptyDay, PetEvent.AllPriorityDone(streakGrew = false)),
            engine.deriveMood(emptyDay, PetEvent.LateNightOrInactive),
            engine.deriveMood(emptyDay, PetEvent.PriorityPendingLate(count = 2)),
            engine.deriveMood(emptyDay, PetEvent.StreakBroken()),
            engine.deriveMood(emptyDay, PetEvent.CheeringOn("Lab report")),
        )

        assertEquals(PetEmotion.entries.toSet(), reached)
    }

    @Test
    fun `all priority done transitions to PROUD then EXCITED when streak grew`() {
        val engine = engineAt("2026-12-11T14:00:00Z")
        val input = PetMoodInput(totalTasksToday = 3, completedTasksToday = 3, priorityTasksRemaining = 0)

        assertEquals(PetEmotion.PROUD, engine.deriveMood(input, PetEvent.AllPriorityDone(streakGrew = false)))
        assertEquals(PetEmotion.EXCITED, engine.deriveMood(input, PetEvent.AllPriorityDone(streakGrew = true)))
    }

    @Test
    fun `priority pending late in day derives WORRIED while earlier derives CHEERING_ON`() {
        val morningEngine = engineAt("2026-12-11T10:00:00Z")
        val eveningEngine = engineAt("2026-12-11T19:00:00Z")
        val input = PetMoodInput(totalTasksToday = 3, completedTasksToday = 1, priorityTasksRemaining = 2)

        assertEquals(PetEmotion.CHEERING_ON, morningEngine.deriveMood(input, PetEvent.AppOpened))
        assertEquals(PetEmotion.WORRIED, eveningEngine.deriveMood(input, PetEvent.AppOpened))
    }

    @Test
    fun `late night and long inactivity derive SLEEPY`() {
        val lateNight = engineAt("2026-12-11T22:30:00Z")
        val earlyMorning = engineAt("2026-12-11T04:30:00Z")
        val daytime = engineAt("2026-12-11T13:00:00Z")

        assertEquals(PetEmotion.SLEEPY, lateNight.deriveMood(PetMoodInput(), PetEvent.AppOpened))
        assertEquals(PetEmotion.SLEEPY, earlyMorning.deriveMood(PetMoodInput(), PetEvent.AppOpened))

        val staleInteraction = PetMoodInput(
            lastInteractionAt = Instant.parse("2026-12-11T06:00:00Z"),
        )
        assertEquals(PetEmotion.SLEEPY, daytime.deriveMood(staleInteraction, PetEvent.AppOpened))

        val recentInteraction = PetMoodInput(
            lastInteractionAt = Instant.parse("2026-12-11T10:00:00Z"),
        )
        assertEquals(PetEmotion.IDLE, daytime.deriveMood(recentInteraction, PetEvent.AppOpened))
    }

    @Test
    fun `streak saved by grace and streak broken derive SAD`() {
        val engine = engineAt("2026-12-11T11:00:00Z")

        assertEquals(
            PetEmotion.SAD,
            engine.deriveMood(PetMoodInput(streakSavedByGrace = true), PetEvent.AppOpened),
        )
        assertEquals(
            PetEmotion.SAD,
            engine.deriveMood(PetMoodInput(streakBroken = true), PetEvent.AppOpened),
        )
        assertEquals(PetEmotion.SAD, engine.deriveMood(PetMoodInput(), PetEvent.StreakSavedByGrace))
        assertEquals(PetEmotion.SAD, engine.deriveMood(PetMoodInput(), PetEvent.StreakBroken()))
    }

    @Test
    fun `tap and long press derive responsive positive moods`() {
        val engine = engineAt("2026-12-11T12:00:00Z")
        assertEquals(PetEmotion.HAPPY, engine.deriveMood(PetMoodInput(), PetEvent.PetTapped))
        assertEquals(PetEmotion.PROUD, engine.deriveMood(PetMoodInput(), PetEvent.PetLongPressed))
    }
}
