package io.github.aadhithianm.taskbuddy.data.local.entity

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class RepeatRuleTest {
    @Test
    fun `fromStorage parses valid rules case-insensitively and defaults to NONE`() {
        assertEquals(RepeatRule.NONE, RepeatRule.fromStorage(null))
        assertEquals(RepeatRule.NONE, RepeatRule.fromStorage(""))
        assertEquals(RepeatRule.NONE, RepeatRule.fromStorage("unknown"))
        assertEquals(RepeatRule.DAILY, RepeatRule.fromStorage("daily"))
        assertEquals(RepeatRule.WEEKDAYS, RepeatRule.fromStorage(" WEEKDAYS "))
        assertEquals(RepeatRule.WEEKLY, RepeatRule.fromStorage("Weekly"))
        assertEquals(RepeatRule.MONTHLY, RepeatRule.fromStorage("MONTHLY"))
    }

    @Test
    fun `nextDueDate advances according to each rule`() {
        val friday = LocalDate.of(2026, 12, 11)
        val saturday = LocalDate.of(2026, 12, 12)
        val monday = LocalDate.of(2026, 12, 14)

        assertNull(RepeatRule.NONE.nextDueDate(friday))
        assertEquals(LocalDate.of(2026, 12, 12), RepeatRule.DAILY.nextDueDate(friday))
        assertEquals(LocalDate.of(2026, 12, 14), RepeatRule.WEEKDAYS.nextDueDate(friday))
        assertEquals(LocalDate.of(2026, 12, 14), RepeatRule.WEEKDAYS.nextDueDate(saturday))
        assertEquals(LocalDate.of(2026, 12, 15), RepeatRule.WEEKDAYS.nextDueDate(monday))
        assertEquals(LocalDate.of(2026, 12, 18), RepeatRule.WEEKLY.nextDueDate(friday))
        assertEquals(LocalDate.of(2027, 1, 11), RepeatRule.MONTHLY.nextDueDate(friday))
    }

    @Test
    fun `monthly clamps end-of-month dates cleanly`() {
        val jan31 = LocalDate.of(2026, 1, 31)
        assertEquals(LocalDate.of(2026, 2, 28), RepeatRule.MONTHLY.nextDueDate(jan31))
    }
}
