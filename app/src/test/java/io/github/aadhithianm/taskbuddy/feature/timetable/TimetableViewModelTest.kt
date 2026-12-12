package io.github.aadhithianm.taskbuddy.feature.timetable

import io.github.aadhithianm.taskbuddy.data.local.entity.Task
import io.github.aadhithianm.taskbuddy.data.local.entity.TaskPriority
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

class TimetableViewModelTest {
    private val today = LocalDate.of(2026, 12, 12)
    private val created = Instant.parse("2026-12-10T08:00:00Z")

    @Test
    fun `groups overdue scheduled and unscheduled open tasks in order`() {
        val tasks = listOf(
            Task(id = 1, title = "Done", isDone = true, dueDate = today, createdAt = created),
            Task(id = 2, title = "No date", isDone = false, dueDate = null, createdAt = created),
            Task(
                id = 3,
                title = "Tomorrow",
                isDone = false,
                dueDate = today.plusDays(1),
                priority = TaskPriority.HIGH,
                createdAt = created,
            ),
            Task(
                id = 4,
                title = "Overdue",
                isDone = false,
                dueDate = today.minusDays(1),
                createdAt = created,
            ),
            Task(
                id = 5,
                title = "Today 2pm",
                isDone = false,
                dueDate = today,
                dueTime = LocalTime.of(14, 0),
                createdAt = created,
            ),
        )

        val groups = buildTimetableGroups(tasks = tasks, today = today)
        assertEquals(4, groups.size)
        assertTrue(groups[0].isOverdue)
        assertEquals("Overdue", groups[0].tasks.single().title)
        assertEquals(today, groups[1].date)
        assertEquals("Today 2pm", groups[1].tasks.single().title)
        assertEquals(today.plusDays(1), groups[2].date)
        assertEquals(null, groups[3].date)
        assertEquals("No date", groups[3].tasks.single().title)
    }
}
