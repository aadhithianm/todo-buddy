package io.github.aadhithianm.taskbuddy.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import io.github.aadhithianm.taskbuddy.data.local.entity.HabitLog
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface HabitLogDao {
    @Query("SELECT * FROM habit_logs WHERE habitId = :habitId AND date = :date")
    fun observeForHabitOnDate(habitId: Long, date: LocalDate): Flow<HabitLog?>

    @Query("SELECT * FROM habit_logs WHERE date = :date")
    fun observeForDate(date: LocalDate): Flow<List<HabitLog>>

    @Query("SELECT * FROM habit_logs WHERE habitId = :habitId AND date = :date")
    suspend fun getForHabitOnDate(habitId: Long, date: LocalDate): HabitLog?

    @Query("SELECT * FROM habit_logs ORDER BY id ASC")
    suspend fun getAll(): List<HabitLog>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(log: HabitLog): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(logs: List<HabitLog>)

    @Query("DELETE FROM habit_logs")
    suspend fun deleteAll()

    @Query("DELETE FROM habit_logs WHERE habitId = :habitId AND date = :date")
    suspend fun deleteForHabitOnDate(habitId: Long, date: LocalDate)
}
