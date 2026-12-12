package io.github.aadhithianm.taskbuddy.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import io.github.aadhithianm.taskbuddy.data.local.dao.CategoryDao
import io.github.aadhithianm.taskbuddy.data.local.dao.DayRecordDao
import io.github.aadhithianm.taskbuddy.data.local.dao.HabitDao
import io.github.aadhithianm.taskbuddy.data.local.dao.HabitLogDao
import io.github.aadhithianm.taskbuddy.data.local.dao.StreakStateDao
import io.github.aadhithianm.taskbuddy.data.local.dao.SubtaskDao
import io.github.aadhithianm.taskbuddy.data.local.dao.TaskDao
import io.github.aadhithianm.taskbuddy.data.local.entity.Category
import io.github.aadhithianm.taskbuddy.data.local.entity.DayRecord
import io.github.aadhithianm.taskbuddy.data.local.entity.Habit
import io.github.aadhithianm.taskbuddy.data.local.entity.HabitLog
import io.github.aadhithianm.taskbuddy.data.local.entity.StreakState
import io.github.aadhithianm.taskbuddy.data.local.entity.SubtaskEntity
import io.github.aadhithianm.taskbuddy.data.local.entity.Task

@Database(
    entities = [
        Category::class,
        Task::class,
        SubtaskEntity::class,
        Habit::class,
        HabitLog::class,
        DayRecord::class,
        StreakState::class,
    ],
    version = 2,
    exportSchema = true,
)
@TypeConverters(JavaTimeConverters::class, EnumConverters::class)
abstract class TaskBuddyDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun taskDao(): TaskDao
    abstract fun subtaskDao(): SubtaskDao
    abstract fun habitDao(): HabitDao
    abstract fun habitLogDao(): HabitLogDao
    abstract fun dayRecordDao(): DayRecordDao
    abstract fun streakStateDao(): StreakStateDao

    companion object {
        const val DATABASE_NAME = "taskbuddy.db"

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `subtasks` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `taskId` INTEGER NOT NULL,
                        `title` TEXT NOT NULL,
                        `isDone` INTEGER NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        FOREIGN KEY(`taskId`) REFERENCES `tasks`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_subtasks_taskId` ON `subtasks` (`taskId`)",
                )
            }
        }

        fun build(context: Context): TaskBuddyDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                TaskBuddyDatabase::class.java,
                DATABASE_NAME,
            ).addMigrations(MIGRATION_1_2).build()
    }
}
