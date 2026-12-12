package io.github.aadhithianm.taskbuddy.data.local.entity

import java.time.DayOfWeek
import java.time.LocalDate

enum class RepeatRule {
    NONE,
    DAILY,
    WEEKDAYS,
    WEEKLY,
    MONTHLY,
    ;

    fun nextDueDate(currentDueDate: LocalDate): LocalDate? = when (this) {
        NONE -> null
        DAILY -> currentDueDate.plusDays(1)
        WEEKDAYS -> nextWeekday(currentDueDate)
        WEEKLY -> currentDueDate.plusWeeks(1)
        MONTHLY -> currentDueDate.plusMonths(1)
    }

    fun toStorageValue(): String? = if (this == NONE) null else name

    private fun nextWeekday(date: LocalDate): LocalDate = when (date.dayOfWeek) {
        DayOfWeek.FRIDAY -> date.plusDays(FRIDAY_TO_MONDAY_DAYS)
        DayOfWeek.SATURDAY -> date.plusDays(SATURDAY_TO_MONDAY_DAYS)
        else -> date.plusDays(1)
    }

    companion object {
        private const val FRIDAY_TO_MONDAY_DAYS = 3L
        private const val SATURDAY_TO_MONDAY_DAYS = 2L

        fun fromStorage(raw: String?): RepeatRule {
            val normalized = raw?.trim()?.uppercase() ?: return NONE
            return entries.firstOrNull { it.name == normalized } ?: NONE
        }
    }
}
