package io.github.aadhithianm.taskbuddy.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import io.github.aadhithianm.taskbuddy.data.local.entity.Task
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.LocalDate

@Dao
interface TaskDao {
    @Query(
        "SELECT * FROM tasks ORDER BY isDone ASC, " +
            "CASE priority WHEN 'HIGH' THEN 0 WHEN 'MEDIUM' THEN 1 ELSE 2 END ASC, " +
            "dueDate IS NULL ASC, dueDate ASC, dueTime IS NULL ASC, dueTime ASC, id ASC",
    )
    fun observeAll(): Flow<List<Task>>

    @Query(
        "SELECT * FROM tasks WHERE categoryId = :categoryId ORDER BY isDone ASC, " +
            "CASE priority WHEN 'HIGH' THEN 0 WHEN 'MEDIUM' THEN 1 ELSE 2 END ASC, " +
            "dueDate IS NULL ASC, dueDate ASC, dueTime IS NULL ASC, dueTime ASC, id ASC",
    )
    fun observeByCategory(categoryId: Long): Flow<List<Task>>

    @Query(
        "SELECT * FROM tasks WHERE dueDate = :date ORDER BY isDone ASC, " +
            "CASE priority WHEN 'HIGH' THEN 0 WHEN 'MEDIUM' THEN 1 ELSE 2 END ASC, " +
            "dueTime IS NULL ASC, dueTime ASC, id ASC",
    )
    fun observeDueOn(date: LocalDate): Flow<List<Task>>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getById(id: Long): Task?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(task: Task): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(tasks: List<Task>)

    @Update
    suspend fun update(task: Task)

    @Delete
    suspend fun delete(task: Task)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteById(id: Long): Int

    @Query("UPDATE tasks SET isDone = :isDone, doneAt = :doneAt WHERE id = :id")
    suspend fun setDone(id: Long, isDone: Boolean, doneAt: Instant?)
}
