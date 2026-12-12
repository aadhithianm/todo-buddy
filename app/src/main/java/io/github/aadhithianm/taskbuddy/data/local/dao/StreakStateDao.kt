package io.github.aadhithianm.taskbuddy.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import io.github.aadhithianm.taskbuddy.data.local.entity.StreakState
import kotlinx.coroutines.flow.Flow

@Dao
interface StreakStateDao {
    @Query("SELECT * FROM streak_state WHERE id = 1")
    fun observe(): Flow<StreakState?>

    @Query("SELECT * FROM streak_state WHERE id = 1")
    suspend fun get(): StreakState?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(state: StreakState)

    @Query("DELETE FROM streak_state")
    suspend fun deleteAll()
}
