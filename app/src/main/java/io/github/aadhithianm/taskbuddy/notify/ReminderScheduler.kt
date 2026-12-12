package io.github.aadhithianm.taskbuddy.notify

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import io.github.aadhithianm.taskbuddy.core.time.TimeProvider
import io.github.aadhithianm.taskbuddy.data.local.entity.Habit
import io.github.aadhithianm.taskbuddy.data.local.entity.Task
import io.github.aadhithianm.taskbuddy.data.repository.UserPreferences
import io.github.aadhithianm.taskbuddy.engine.QuietHours
import io.github.aadhithianm.taskbuddy.engine.ReminderPlanner
import io.github.aadhithianm.taskbuddy.engine.WakeWindow
import java.time.Duration
import java.time.Instant
import java.util.concurrent.TimeUnit

class ReminderScheduler(
    private val workManager: WorkManager,
    private val reminderPlanner: ReminderPlanner,
    private val timeProvider: TimeProvider,
) {
    constructor(
        context: Context,
        reminderPlanner: ReminderPlanner,
        timeProvider: TimeProvider,
    ) : this(
        workManager = WorkManager.getInstance(context.applicationContext),
        reminderPlanner = reminderPlanner,
        timeProvider = timeProvider,
    )

    fun scheduleInitialWork(dayStartHour: Int = 0) {
        scheduleDayRollover(dayStartHour = dayStartHour, policy = ExistingPeriodicWorkPolicy.KEEP)
        scheduleStreakRiskForToday()
    }

    fun scheduleTaskReminder(task: Task) {
        val dueDate = task.dueDate
        val dueTime = task.dueTime
        if (task.isDone || dueDate == null || dueTime == null) {
            cancelTaskReminder(task.id)
            return
        }
        val triggerAt = dueDate.atTime(dueTime).atZone(timeProvider.zone()).toInstant()
        val delayMillis = Duration.between(timeProvider.now(), triggerAt).toMillis()
        if (delayMillis < -PAST_TASK_GRACE_MILLIS) {
            cancelTaskReminder(task.id)
            return
        }
        enqueueTaskWork(
            taskId = task.id,
            taskTitle = task.title,
            delayMillis = delayMillis.coerceAtLeast(0L),
        )
    }

    fun cancelTaskReminder(taskId: Long) {
        workManager.cancelUniqueWork(taskDueWorkName(taskId))
    }

    fun snoozeTaskReminder(
        taskId: Long,
        taskTitle: String,
        delayMinutes: Long = DEFAULT_SNOOZE_MINUTES,
    ) {
        enqueueTaskWork(
            taskId = taskId,
            taskTitle = taskTitle,
            delayMillis = TimeUnit.MINUTES.toMillis(delayMinutes.coerceAtLeast(1L)),
        )
    }

    fun replanWaterReminders(
        habit: Habit,
        loggedToday: Int,
        prefs: UserPreferences,
    ): List<Instant> {
        workManager.cancelAllWorkByTag(TAG_WATER_REMINDER)
        if (!prefs.remindersEnabled || !habit.enabled) {
            return emptyList()
        }
        val now = timeProvider.now()
        val slots = reminderPlanner.plan(
            goal = habit.dailyGoal,
            logged = loggedToday,
            now = now,
            wakeWindow = WakeWindow(habit.wakeStart, habit.wakeEnd),
            quietHours = QuietHours(prefs.quietHoursStart, prefs.quietHoursEnd),
        )
        slots.forEach { slot ->
            val delayMillis = Duration.between(now, slot).toMillis().coerceAtLeast(0L)
            val request = OneTimeWorkRequestBuilder<WaterHabitWorker>()
                .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
                .addTag(TAG_WATER_REMINDER)
                .build()
            workManager.enqueue(request)
        }
        return slots
    }

    fun scheduleStreakRiskForToday(eveningHour: Int = DEFAULT_STREAK_RISK_HOUR) {
        val now = timeProvider.now()
        val today = now.atZone(timeProvider.zone()).toLocalDate()
        val targetInstant = today.atTime(eveningHour, 0).atZone(timeProvider.zone()).toInstant()
        val delayMillis = Duration.between(now, targetInstant).toMillis().coerceAtLeast(0L)
        val request = OneTimeWorkRequestBuilder<StreakRiskWorker>()
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .addTag(TAG_STREAK_RISK)
            .build()
        workManager.enqueueUniqueWork(
            UNIQUE_STREAK_RISK,
            ExistingWorkPolicy.KEEP,
            request,
        )
    }

    fun scheduleDayRollover(
        dayStartHour: Int = 0,
        policy: ExistingPeriodicWorkPolicy = ExistingPeriodicWorkPolicy.UPDATE,
    ) {
        val now = timeProvider.now()
        val zone = timeProvider.zone()
        val todayBoundary = now.atZone(zone).toLocalDate()
            .atTime(dayStartHour, ROLLOVER_BUFFER_MINUTES)
            .atZone(zone)
            .toInstant()
        val nextBoundary = if (todayBoundary.isAfter(now)) {
            todayBoundary
        } else {
            todayBoundary.plus(Duration.ofDays(1))
        }
        val initialDelayMillis = Duration.between(now, nextBoundary).toMillis().coerceAtLeast(0L)
        val request = PeriodicWorkRequestBuilder<DayRolloverWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(initialDelayMillis, TimeUnit.MILLISECONDS)
            .addTag(TAG_DAY_ROLLOVER)
            .build()
        workManager.enqueueUniquePeriodicWork(
            UNIQUE_DAY_ROLLOVER,
            policy,
            request,
        )
    }

    fun replanAll(
        tasks: List<Task>,
        waterHabit: Habit?,
        loggedWaterToday: Int,
        prefs: UserPreferences,
    ) {
        scheduleDayRollover(dayStartHour = prefs.dayStartHour, policy = ExistingPeriodicWorkPolicy.UPDATE)
        if (!prefs.remindersEnabled) {
            cancelAllReminders()
            return
        }
        scheduleStreakRiskForToday()
        if (waterHabit != null) {
            replanWaterReminders(habit = waterHabit, loggedToday = loggedWaterToday, prefs = prefs)
        } else {
            workManager.cancelAllWorkByTag(TAG_WATER_REMINDER)
        }
        tasks.forEach(::scheduleTaskReminder)
    }

    fun cancelAllReminders() {
        workManager.cancelAllWorkByTag(TAG_TASK_DUE)
        workManager.cancelAllWorkByTag(TAG_WATER_REMINDER)
        workManager.cancelUniqueWork(UNIQUE_STREAK_RISK)
    }

    private fun enqueueTaskWork(
        taskId: Long,
        taskTitle: String,
        delayMillis: Long,
    ) {
        val request = OneTimeWorkRequestBuilder<TaskDueWorker>()
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .setInputData(
                workDataOf(
                    TaskDueWorker.KEY_TASK_ID to taskId,
                    TaskDueWorker.KEY_TASK_TITLE to taskTitle,
                ),
            )
            .addTag(TAG_TASK_DUE)
            .build()
        workManager.enqueueUniqueWork(
            taskDueWorkName(taskId),
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }

    companion object {
        const val TAG_TASK_DUE = "reminder_task_due"
        const val TAG_WATER_REMINDER = "reminder_water"
        const val TAG_STREAK_RISK = "reminder_streak_risk"
        const val TAG_DAY_ROLLOVER = "reminder_day_rollover"
        const val UNIQUE_STREAK_RISK = "unique_streak_risk"
        const val UNIQUE_DAY_ROLLOVER = "unique_day_rollover"
        const val DEFAULT_SNOOZE_MINUTES = 15L
        const val DEFAULT_STREAK_RISK_HOUR = 19

        private const val ROLLOVER_BUFFER_MINUTES = 5
        private const val PAST_TASK_GRACE_MILLIS = 5L * 60L * 1000L

        fun taskDueWorkName(taskId: Long): String = "task_due_$taskId"
    }
}
