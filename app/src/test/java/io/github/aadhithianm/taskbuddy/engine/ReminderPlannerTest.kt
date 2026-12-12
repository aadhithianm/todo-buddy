package io.github.aadhithianm.taskbuddy.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import kotlin.random.Random

class ReminderPlannerTest {
    private val zone = ZoneOffset.UTC
    private val day = LocalDate.of(2026, 12, 11)
    private val defaultWake = WakeWindow(LocalTime.of(8, 0), LocalTime.of(22, 0))
    private val defaultQuiet = QuietHours(LocalTime.of(22, 0), LocalTime.of(7, 0))

    private fun planner(seed: Int = 42): ReminderPlanner =
        ReminderPlanner(zoneId = zone, random = Random(seed))

    @Test
    fun `returns empty when remaining is zero or negative`() {
        val now = day.atTime(10, 0).atZone(zone).toInstant()
        val p = planner(1)
        assertTrue(p.plan(8, 8, now, defaultWake, defaultQuiet).isEmpty())
        assertTrue(p.plan(8, 10, now, defaultWake, defaultQuiet).isEmpty())
        assertTrue(p.plan(0, 0, now, defaultWake, defaultQuiet).isEmpty())
    }

    @Test
    fun `returns empty when now is past end minus 30 minutes`() {
        val now = day.atTime(21, 31).atZone(zone).toInstant()
        val slots = planner(1).plan(8, 0, now, defaultWake, defaultQuiet)
        assertTrue(slots.isEmpty())
    }

    @Test
    fun `spreads remaining reminders within bounds and respects jitter`() {
        val now = day.atTime(8, 0).atZone(zone).toInstant()
        val slots = planner(42).plan(
            goal = 8,
            logged = 0,
            now = now,
            wakeWindow = defaultWake,
            quietHours = defaultQuiet,
        )

        assertEquals(8, slots.size)
        val minBound = day.atTime(8, 30).atZone(zone).toInstant()
        val maxBound = day.atTime(21, 30).atZone(zone).toInstant()
        assertTrue(slots.all { !it.isBefore(minBound) && !it.isAfter(maxBound) })
        assertEquals(slots.sorted(), slots)
    }

    @Test
    fun `recomputes fewer slots after logging drinks`() {
        val now = day.atTime(14, 0).atZone(zone).toInstant()
        val slots = planner(7).plan(
            goal = 8,
            logged = 5,
            now = now,
            wakeWindow = defaultWake,
            quietHours = defaultQuiet,
        )

        assertEquals(3, slots.size)
        val minBound = day.atTime(14, 30).atZone(zone).toInstant()
        val maxBound = day.atTime(21, 30).atZone(zone).toInstant()
        assertTrue(slots.all { !it.isBefore(minBound) && !it.isAfter(maxBound) })
    }

    @Test
    fun `collapses to fewer reminders when remaining window is short`() {
        val now = day.atTime(20, 0).atZone(zone).toInstant()
        val slots = planner(12).plan(
            goal = 8,
            logged = 0,
            now = now,
            wakeWindow = defaultWake,
            quietHours = defaultQuiet,
        )

        assertTrue(slots.size in 1..3)
    }

    @Test
    fun `skips slots inside daytime and overnight quiet hours`() {
        val now = day.atTime(8, 0).atZone(zone).toInstant()
        val middayQuiet = QuietHours(LocalTime.of(12, 0), LocalTime.of(16, 0))
        val slots = planner(99).plan(
            goal = 8,
            logged = 0,
            now = now,
            wakeWindow = defaultWake,
            quietHours = middayQuiet,
        )

        assertTrue(slots.isNotEmpty())
        assertTrue(slots.size < 8)
        slots.forEach { instant ->
            val time = instant.atZone(zone).toLocalTime()
            assertTrue(!middayQuiet.contains(time))
        }
    }

    @Test
    fun `day rollover before wakeStart does not schedule before wakeStart`() {
        val now = Instant.parse("2026-12-11T00:05:00Z")
        val slots = planner(5).plan(
            goal = 6,
            logged = 0,
            now = now,
            wakeWindow = defaultWake,
            quietHours = defaultQuiet,
        )

        assertEquals(6, slots.size)
        val wakeStart = day.atTime(8, 0).atZone(zone).toInstant()
        assertTrue(slots.all { !it.isBefore(wakeStart) })
    }
}
