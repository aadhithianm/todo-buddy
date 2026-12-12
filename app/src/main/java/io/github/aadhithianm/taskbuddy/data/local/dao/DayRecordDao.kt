package io.github.aadhithianm.taskbuddy.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import io.github.aadhithianm.taskbuddy.data.local.entity.DayRecord
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface DayRecordDao {
    @Query("SELECT * FROM day_records ORDER BY date DESC")
    fun observeAll(): Flow<List<DayRecord>>

    @Query("SELECT * FROM day_records WHERE date BETWEEN :start AND :end ORDER BY date ASC")
    fun observeRange(start: LocalDate, end: LocalDate): Flow<List<DayRecord>>

    @Query("SELECT * FROM day_records WHERE date = :date")
    suspend fun getByDate(date: LocalDate): DayRecord?

    @Query("SELECT * FROM day_records ORDER BY date ASC")
    suspend fun getAll(): List<DayRecord>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(record: DayRecord)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(records: List<DayRecord>)

    @Query("DELETE FROM day_records")
    suspend fun deleteAll()
}
