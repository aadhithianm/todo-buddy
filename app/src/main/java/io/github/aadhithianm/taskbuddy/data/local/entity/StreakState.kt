package io.github.aadhithianm.taskbuddy.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate

@Entity(tableName = "streak_state")
data class StreakState(
    @PrimaryKey
    val id: Int = 1,
    val current: Int = 0,
    val best: Int = 0,
    val lastEvaluatedDate: LocalDate? = null,
    val graceAvailable: Boolean = true,
    val graceProgress: Int = 0,
)
