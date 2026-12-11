package io.github.aadhithianm.taskbuddy.data.local

import androidx.room.TypeConverter
import io.github.aadhithianm.taskbuddy.data.local.entity.DayStatus
import io.github.aadhithianm.taskbuddy.data.local.entity.HabitKind
import io.github.aadhithianm.taskbuddy.data.local.entity.TaskPriority

class EnumConverters {
    @TypeConverter
    fun fromTaskPriority(value: TaskPriority): String = value.name

    @TypeConverter
    fun toTaskPriority(value: String): TaskPriority = TaskPriority.valueOf(value)

    @TypeConverter
    fun fromHabitKind(value: HabitKind): String = value.name

    @TypeConverter
    fun toHabitKind(value: String): HabitKind = HabitKind.valueOf(value)

    @TypeConverter
    fun fromDayStatus(value: DayStatus): String = value.name

    @TypeConverter
    fun toDayStatus(value: String): DayStatus = DayStatus.valueOf(value)
}
