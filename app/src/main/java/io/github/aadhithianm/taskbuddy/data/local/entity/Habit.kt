package io.github.aadhithianm.taskbuddy.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalTime

@Entity(tableName = "habits")
data class Habit(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val kind: HabitKind,
    val dailyGoal: Int,
    val unit: String,
    val wakeStart: LocalTime,
    val wakeEnd: LocalTime,
    val isPriority: Boolean = false,
    val enabled: Boolean = true,
)
