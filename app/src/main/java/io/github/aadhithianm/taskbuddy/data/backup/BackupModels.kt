package io.github.aadhithianm.taskbuddy.data.backup

import io.github.aadhithianm.taskbuddy.data.local.entity.Category
import io.github.aadhithianm.taskbuddy.data.local.entity.DayRecord
import io.github.aadhithianm.taskbuddy.data.local.entity.Habit
import io.github.aadhithianm.taskbuddy.data.local.entity.HabitLog
import io.github.aadhithianm.taskbuddy.data.local.entity.StreakState
import io.github.aadhithianm.taskbuddy.data.local.entity.Task
import io.github.aadhithianm.taskbuddy.data.repository.UserPreferences
import java.time.Instant

const val BACKUP_SCHEMA_VERSION = 1
const val MAX_BACKUP_SIZE_BYTES = 10 * 1024 * 1024

data class BackupPreview(
    val schemaVersion: Int,
    val exportedAt: Instant,
    val categoryCount: Int,
    val taskCount: Int,
    val habitCount: Int,
    val dayRecordCount: Int,
)

data class BackupPayload(
    val schemaVersion: Int,
    val exportedAt: Instant,
    val categories: List<Category>,
    val tasks: List<Task>,
    val habits: List<Habit>,
    val habitLogs: List<HabitLog>,
    val dayRecords: List<DayRecord>,
    val streakState: StreakState?,
    val preferences: UserPreferences,
)

data class ParsedBackup(
    val preview: BackupPreview,
    val payload: BackupPayload,
)

class BackupValidationException(
    message: String,
    cause: Throwable? = null,
) : IllegalArgumentException(message, cause)
