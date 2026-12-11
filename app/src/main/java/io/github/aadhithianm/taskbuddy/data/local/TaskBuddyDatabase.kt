package io.github.aadhithianm.taskbuddy.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import io.github.aadhithianm.taskbuddy.data.local.dao.CategoryDao
import io.github.aadhithianm.taskbuddy.data.local.dao.DayRecordDao
import io.github.aadhithianm.taskbuddy.data.local.dao.HabitDao
import io.github.aadhithianm.taskbuddy.data.local.dao.HabitLogDao
import io.github.aadhithianm.taskbuddy.data.local.dao.StreakStateDao
import io.github.aadhithianm.taskbuddy.data.local.dao.TaskDao
import io.github.aadhithianm.taskbuddy.data.local.entity.Category
import io.github.aadhithianm.taskbuddy.data.local.entity.DayRecord
import io.github.aadhithianm.taskbuddy.data.local.entity.Habit
import io.github.aadhithianm.taskbuddy.data.local.entity.HabitLog
import io.github.aadhithianm.taskbuddy.data.local.entity.StreakState
import io.github.aadhithianm.taskbuddy.data.local.entity.Task

@Database(
    entities = [
        Category::class,
        Task::class,
        Habit::class,
        HabitLog::class,
        DayRecord::class,
        StreakState::class,
    ],
    version = 1,
    exportSchema = true,
)
@TypeConverters(JavaTimeConverters::class, EnumConverters::class)
abstract class TaskBuddyDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun taskDao(): TaskDao
    abstract fun habitDao(): HabitDao
    abstract fun habitLogDao(): HabitLogDao
    abstract fun dayRecordDao(): DayRecordDao
    abstract fun streakStateDao(): StreakStateDao

    companion object {
        const val DATABASE_NAME = "taskbuddy.db"

        fun build(context: Context): TaskBuddyDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                TaskBuddyDatabase::class.java,
                DATABASE_NAME,
            ).build()
    }
}
