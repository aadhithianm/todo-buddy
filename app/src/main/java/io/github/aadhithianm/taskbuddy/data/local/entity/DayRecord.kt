package io.github.aadhithianm.taskbuddy.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate

@Entity(tableName = "day_records")
data class DayRecord(
    @PrimaryKey
    val date: LocalDate,
    val opened: Boolean = false,
    val prioritySatisfied: Boolean = false,
    val status: DayStatus = DayStatus.PENDING,
)
