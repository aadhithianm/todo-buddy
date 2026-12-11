package io.github.aadhithianm.taskbuddy.data.repository

import io.github.aadhithianm.taskbuddy.data.local.entity.TaskPriority
import java.time.LocalDate
import java.time.LocalTime

data class NewTaskInput(
    val title: String,
    val notes: String = "",
    val categoryId: Long? = null,
    val priority: TaskPriority = TaskPriority.MEDIUM,
    val dueDate: LocalDate? = null,
    val dueTime: LocalTime? = null,
    val repeatRule: String? = null,
)
