package io.github.aadhithianm.taskbuddy.data.backup

import androidx.room.withTransaction
import io.github.aadhithianm.taskbuddy.core.time.TimeProvider
import io.github.aadhithianm.taskbuddy.data.local.TaskBuddyDatabase
import io.github.aadhithianm.taskbuddy.data.repository.PreferencesRepository
import kotlinx.coroutines.flow.first
import java.io.ByteArrayOutputStream
import java.io.InputStream

private const val IO_BUFFER_SIZE = 8 * 1024
private const val JSON_INDENT_SPACES = 2

class BackupRepository(
    private val database: TaskBuddyDatabase,
    private val preferencesRepository: PreferencesRepository,
    private val timeProvider: TimeProvider,
    private val onRestored: suspend () -> Unit = {},
) {
    suspend fun exportJson(): String {
        val payload = BackupPayload(
            schemaVersion = BACKUP_SCHEMA_VERSION,
            exportedAt = timeProvider.now(),
            categories = database.categoryDao().getAll(),
            tasks = database.taskDao().observeAll().first(),
            habits = database.habitDao().getAll(),
            habitLogs = database.habitLogDao().getAll(),
            dayRecords = database.dayRecordDao().getAll(),
            streakState = database.streakStateDao().get(),
            preferences = preferencesRepository.preferences.first(),
        )
        return BackupEncoder.encode(payload).toString(JSON_INDENT_SPACES)
    }

    fun readAndValidate(inputStream: InputStream): ParsedBackup {
        val buffer = ByteArray(IO_BUFFER_SIZE)
        val out = ByteArrayOutputStream()
        var total = 0
        while (true) {
            val read = inputStream.read(buffer)
            if (read == -1) break
            total += read
            if (total > MAX_BACKUP_SIZE_BYTES) {
                throw BackupValidationException("Backup file exceeds the 10 MB size limit.")
            }
            out.write(buffer, 0, read)
        }
        return parseAndValidate(out.toByteArray())
    }

    fun parseAndValidate(bytes: ByteArray): ParsedBackup = BackupDecoder.decode(bytes)

    suspend fun restore(parsed: ParsedBackup) {
        val payload = parsed.payload
        database.withTransaction {
            database.habitLogDao().deleteAll()
            val existingTasks = database.taskDao().observeAll().first()
            existingTasks.forEach { database.taskDao().deleteById(it.id) }
            database.habitDao().deleteAll()
            database.categoryDao().deleteAll()
            database.dayRecordDao().deleteAll()
            database.streakStateDao().deleteAll()

            if (payload.categories.isNotEmpty()) {
                database.categoryDao().insertAll(payload.categories)
            }
            if (payload.tasks.isNotEmpty()) {
                database.taskDao().insertAll(payload.tasks)
            }
            if (payload.habits.isNotEmpty()) {
                database.habitDao().insertAll(payload.habits)
            }
            if (payload.habitLogs.isNotEmpty()) {
                database.habitLogDao().insertAll(payload.habitLogs)
            }
            if (payload.dayRecords.isNotEmpty()) {
                database.dayRecordDao().insertAll(payload.dayRecords)
            }
            payload.streakState?.let { database.streakStateDao().upsert(it) }
        }
        preferencesRepository.update { payload.preferences }
        onRestored()
    }
}
