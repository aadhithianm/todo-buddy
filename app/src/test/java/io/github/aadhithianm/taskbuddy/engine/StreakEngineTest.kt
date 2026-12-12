package io.github.aadhithianm.taskbuddy.engine

import io.github.aadhithianm.taskbuddy.data.local.entity.DayStatus
import io.github.aadhithianm.taskbuddy.data.repository.StreakMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

class StreakEngineTest {
    private fun engineAt(
        isoInstant: String,
        zoneId: ZoneId = ZoneOffset.UTC,
    ): StreakEngine = StreakEngine(
        clock = Clock.fixed(Instant.parse(isoInstant), zoneId),
        zoneId = zoneId,
    )

    @Test
    fun `strict mode increments on completed and resets on any miss`() {
        val engine = engineAt("2026-12-14T10:00:00Z")
        val activities = mapOf(
            LocalDate.of(2026, 12, 10) to DayActivity(opened = true, prioritySatisfied = true),
            LocalDate.of(2026, 12, 11) to DayActivity(opened = true, prioritySatisfied = true),
            LocalDate.of(2026, 12, 12) to DayActivity(opened = true, prioritySatisfied = false),
            LocalDate.of(2026, 12, 13) to DayActivity(opened = true, prioritySatisfied = true),
        )

        val result = engine.evaluateUpToYesterday(
            initialState = StreakSnapshot(lastEvaluatedDate = LocalDate.of(2026, 12, 9)),
            policy = StreakPolicy(mode = StreakMode.STRICT),
            activitiesByDate = activities,
        )

        assertEquals(4, result.evaluatedDays.size)
        assertEquals(
            listOf(DayStatus.COMPLETED, DayStatus.COMPLETED, DayStatus.BROKEN, DayStatus.COMPLETED),
            result.evaluatedDays.map { it.status },
        )
        assertEquals(1, result.state.current)
        assertEquals(2, result.state.best)
        assertEquals(LocalDate.of(2026, 12, 13), result.state.lastEvaluatedDate)
        assertTrue(result.streakBroken)
        assertFalse(result.graceUsed)
    }

    @Test
    fun `gentle mode uses one grace then breaks on second miss and regains after 7 completed days`() {
        val engine = engineAt("2026-12-22T10:00:00Z")
        val activities = mutableMapOf<LocalDate, DayActivity>()
        // Dec 10, 11 completed -> streak 2
        activities[LocalDate.of(2026, 12, 10)] = DayActivity(opened = true, prioritySatisfied = true)
        activities[LocalDate.of(2026, 12, 11)] = DayActivity(opened = true, prioritySatisfied = true)
        // Dec 12 missed -> GRACED, streak stays 2, graceAvailable = false
        activities[LocalDate.of(2026, 12, 12)] = DayActivity(opened = false, prioritySatisfied = false)
        // Dec 13..19 (7 days) completed -> streak 9, grace regained!
        for (day in 13..19) {
            activities[LocalDate.of(2026, 12, day)] = DayActivity(opened = true, prioritySatisfied = true)
        }
        // Dec 20 missed -> GRACED again because grace was regained!
        activities[LocalDate.of(2026, 12, 20)] = DayActivity(opened = false, prioritySatisfied = false)
        // Dec 21 missed -> BROKEN because grace was just spent on Dec 20
        activities[LocalDate.of(2026, 12, 21)] = DayActivity(opened = false, prioritySatisfied = false)

        val result = engine.evaluateUpToYesterday(
            initialState = StreakSnapshot(lastEvaluatedDate = LocalDate.of(2026, 12, 9)),
            policy = StreakPolicy(mode = StreakMode.GENTLE),
            activitiesByDate = activities,
        )

        val statusByDate = result.evaluatedDays.associate { it.date to it.status }
        assertEquals(DayStatus.GRACED, statusByDate[LocalDate.of(2026, 12, 12)])
        assertEquals(DayStatus.COMPLETED, statusByDate[LocalDate.of(2026, 12, 19)])
        assertEquals(DayStatus.GRACED, statusByDate[LocalDate.of(2026, 12, 20)])
        assertEquals(DayStatus.BROKEN, statusByDate[LocalDate.of(2026, 12, 21)])
        assertEquals(0, result.state.current)
        assertEquals(9, result.state.best)
        assertFalse(result.state.graceAvailable)
        assertEquals(0, result.state.graceProgress)
        assertTrue(result.graceUsed)
        assertTrue(result.streakBroken)
    }

    @Test
    fun `gentle mode does not waste grace when current streak is zero`() {
        val engine = engineAt("2026-12-12T10:00:00Z")
        val result = engine.evaluateUpToYesterday(
            initialState = StreakSnapshot(
                current = 0,
                best = 0,
                lastEvaluatedDate = LocalDate.of(2026, 12, 10),
                graceAvailable = true,
            ),
            policy = StreakPolicy(mode = StreakMode.GENTLE),
            activitiesByDate = emptyMap(),
        )

        assertEquals(DayStatus.BROKEN, result.evaluatedDays.single().status)
        assertTrue(result.state.graceAvailable)
        assertEquals(0, result.state.current)
    }

    @Test
    fun `rest day mode skips rest weekday and changing rest day takes effect next week`() {
        // Dec 14..20 is Mon..Sun, Dec 21..27 is next week Mon..Sun
        val engine = engineAt("2026-12-25T10:00:00Z")
        // Current rest day is SUNDAY (Dec 20), pending change to WEDNESDAY effective Monday Dec 21
        val schedule = RestDaySchedule(
            currentWeekday = DayOfWeek.SUNDAY,
            pendingWeekday = DayOfWeek.WEDNESDAY,
            effectiveFrom = LocalDate.of(2026, 12, 21),
        )
        val activities = mutableMapOf<LocalDate, DayActivity>()
        for (day in 14..24) {
            activities[LocalDate.of(2026, 12, day)] = DayActivity(opened = true, prioritySatisfied = true)
        }
        // Miss Sunday Dec 20 (old rest day -> RESTED)
        activities[LocalDate.of(2026, 12, 20)] = DayActivity(opened = false, prioritySatisfied = false)
        // Miss Wednesday Dec 23 (new rest day effective Dec 21 -> RESTED)
        activities[LocalDate.of(2026, 12, 23)] = DayActivity(opened = false, prioritySatisfied = false)

        val result = engine.evaluateUpToYesterday(
            initialState = StreakSnapshot(lastEvaluatedDate = LocalDate.of(2026, 12, 13)),
            policy = StreakPolicy(mode = StreakMode.REST_DAY, restDaySchedule = schedule),
            activitiesByDate = activities,
        )

        val statusByDate = result.evaluatedDays.associate { it.date to it.status }
        assertEquals(DayStatus.RESTED, statusByDate[LocalDate.of(2026, 12, 20)])
        assertEquals(DayStatus.RESTED, statusByDate[LocalDate.of(2026, 12, 23)])
        // 11 days (14..24) minus 2 rested days = 9 completed days
        assertEquals(9, result.state.current)
        assertEquals(9, result.state.best)
        assertFalse(result.streakBroken)
    }

    @Test
    fun `switching modes mid streak applies only to newly evaluated days`() {
        val engineDay3 = engineAt("2026-12-13T10:00:00Z")
        val firstRun = engineDay3.evaluateUpToYesterday(
            initialState = StreakSnapshot(lastEvaluatedDate = LocalDate.of(2026, 12, 9)),
            policy = StreakPolicy(mode = StreakMode.STRICT),
            activitiesByDate = mapOf(
                LocalDate.of(2026, 12, 10) to DayActivity(opened = true, prioritySatisfied = true),
                LocalDate.of(2026, 12, 11) to DayActivity(opened = true, prioritySatisfied = true),
                LocalDate.of(2026, 12, 12) to DayActivity(opened = true, prioritySatisfied = true),
            ),
        )
        assertEquals(3, firstRun.state.current)

        // Switch to GENTLE on Dec 14; Dec 13 was missed
        val engineDay4 = engineAt("2026-12-14T10:00:00Z")
        val secondRun = engineDay4.evaluateUpToYesterday(
            initialState = firstRun.state,
            policy = StreakPolicy(mode = StreakMode.GENTLE),
            activitiesByDate = emptyMap(),
        )
        assertEquals(1, secondRun.evaluatedDays.size)
        assertEquals(DayStatus.GRACED, secondRun.evaluatedDays.single().status)
        assertEquals(3, secondRun.state.current)
        assertFalse(secondRun.state.graceAvailable)
    }

    @Test
    fun `today is never evaluated and multi day gap fills missing days`() {
        val engine = engineAt("2026-12-15T10:00:00Z")
        val result = engine.evaluateUpToYesterday(
            initialState = StreakSnapshot(
                current = 4,
                best = 4,
                lastEvaluatedDate = LocalDate.of(2026, 12, 10),
                graceAvailable = true,
            ),
            policy = StreakPolicy(mode = StreakMode.GENTLE),
            activitiesByDate = mapOf(
                // Even if today (Dec 15) has activity, it must NOT be evaluated
                LocalDate.of(2026, 12, 15) to DayActivity(opened = true, prioritySatisfied = true),
            ),
        )

        // Should evaluate Dec 11, 12, 13, 14 (4 days), never Dec 15
        assertEquals(
            listOf(
                LocalDate.of(2026, 12, 11),
                LocalDate.of(2026, 12, 12),
                LocalDate.of(2026, 12, 13),
                LocalDate.of(2026, 12, 14),
            ),
            result.evaluatedDays.map { it.date },
        )
        assertEquals(DayStatus.GRACED, result.evaluatedDays[0].status)
        assertEquals(DayStatus.BROKEN, result.evaluatedDays[1].status)
        assertEquals(LocalDate.of(2026, 12, 14), result.state.lastEvaluatedDate)
        assertEquals(0, result.state.current)
    }

    @Test
    fun `clock moved backwards does not crash or re evaluate`() {
        val engine = engineAt("2026-12-10T10:00:00Z")
        val existingState = StreakSnapshot(
            current = 5,
            best = 5,
            lastEvaluatedDate = LocalDate.of(2026, 12, 12),
        )

        val result = engine.evaluateUpToYesterday(
            initialState = existingState,
            policy = StreakPolicy(mode = StreakMode.STRICT),
        )

        assertTrue(result.evaluatedDays.isEmpty())
        assertEquals(existingState, result.state)
    }

    @Test
    fun `task completed after midnight for previous day does not count`() {
        val engine = engineAt("2026-12-11T00:05:00Z")
        val dec10 = LocalDate.of(2026, 12, 10)

        val completedAfterMidnight = PriorityTaskSnapshot(
            dueDate = dec10,
            isDone = true,
            doneAt = Instant.parse("2026-12-11T00:01:00Z"),
            isPriority = true,
        )
        assertFalse(
            engine.isPrioritySatisfiedForDay(
                date = dec10,
                tasks = listOf(completedAfterMidnight),
                habits = emptyList(),
            ),
        )

        val completedBeforeMidnight = PriorityTaskSnapshot(
            dueDate = dec10,
            isDone = true,
            doneAt = Instant.parse("2026-12-10T23:59:59Z"),
            isPriority = true,
        )
        assertTrue(
            engine.isPrioritySatisfiedForDay(
                date = dec10,
                tasks = listOf(completedBeforeMidnight),
                habits = emptyList(),
            ),
        )
    }

    @Test
    fun `empty days with no priority items count when app opened`() {
        val engine = engineAt("2026-12-11T10:00:00Z")
        val dec10 = LocalDate.of(2026, 12, 10)

        assertTrue(
            engine.isPrioritySatisfiedForDay(
                date = dec10,
                tasks = emptyList(),
                habits = emptyList(),
            ),
        )

        val result = engine.evaluateUpToYesterday(
            initialState = StreakSnapshot(lastEvaluatedDate = LocalDate.of(2026, 12, 9)),
            policy = StreakPolicy(mode = StreakMode.STRICT),
            activitiesByDate = mapOf(
                dec10 to DayActivity(opened = true, prioritySatisfied = true),
            ),
        )
        assertEquals(DayStatus.COMPLETED, result.evaluatedDays.single().status)
        assertEquals(1, result.state.current)
    }

    @Test
    fun `custom dayStartHour and DST transition handle logical day boundaries`() {
        val nyZone = ZoneId.of("America/New_York")
        // Spring forward in NY is 2026-03-08 02:00 -> 03:00
        val engine = engineAt("2026-03-08T07:30:00Z", zoneId = nyZone) // 03:30 EDT on Mar 8
        // With dayStartHour = 4, 03:30 EDT still belongs to Mar 7!
        assertEquals(LocalDate.of(2026, 3, 7), engine.today(dayStartHour = 4))

        val taskDoneAt0330Edt = PriorityTaskSnapshot(
            dueDate = LocalDate.of(2026, 3, 7),
            isDone = true,
            doneAt = Instant.parse("2026-03-08T07:30:00Z"), // 03:30 EDT
            isPriority = true,
        )
        assertTrue(
            engine.isPrioritySatisfiedForDay(
                date = LocalDate.of(2026, 3, 7),
                tasks = listOf(taskDoneAt0330Edt),
                habits = emptyList(),
                dayStartHour = 4,
            ),
        )
    }
}
