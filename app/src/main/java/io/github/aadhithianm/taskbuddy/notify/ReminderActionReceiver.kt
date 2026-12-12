package io.github.aadhithianm.taskbuddy.notify

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import io.github.aadhithianm.taskbuddy.MainActivity
import io.github.aadhithianm.taskbuddy.TaskBuddyApp
import io.github.aadhithianm.taskbuddy.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class ReminderActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action
        val app = context.applicationContext as? TaskBuddyApp
        if (action == null || action !in SUPPORTED_ACTIONS || app == null) return
        val container = app.container
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, NO_NOTIFICATION_ID)
        val pendingResult = goAsync()

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                when (action) {
                    ACTION_TASK_DONE -> handleTaskDone(app, container, intent)
                    ACTION_TASK_SNOOZE -> handleTaskSnooze(container, intent)
                    ACTION_LOG_WATER -> handleLogWater(app, container)
                }
                if (notificationId != NO_NOTIFICATION_ID) {
                    NotificationManagerCompat.from(app).cancel(notificationId)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun handleTaskDone(
        context: Context,
        container: io.github.aadhithianm.taskbuddy.AppContainer,
        intent: Intent,
    ) {
        val taskId = intent.getLongExtra(EXTRA_TASK_ID, INVALID_TASK_ID)
        if (taskId == INVALID_TASK_ID) return
        val task = container.taskRepository.getTaskById(taskId) ?: return
        if (!task.isDone) {
            container.taskRepository.toggleTaskDone(taskId)
        }
        container.reminderScheduler.cancelTaskReminder(taskId)
        container.streakRepository.refreshTodayProgress()
        WidgetUpdater.updateTasksAndPet(context)
    }

    private fun handleTaskSnooze(
        container: io.github.aadhithianm.taskbuddy.AppContainer,
        intent: Intent,
    ) {
        val taskId = intent.getLongExtra(EXTRA_TASK_ID, INVALID_TASK_ID)
        if (taskId == INVALID_TASK_ID) return
        val title = intent.getStringExtra(EXTRA_TASK_TITLE).orEmpty()
        container.reminderScheduler.snoozeTaskReminder(
            taskId = taskId,
            taskTitle = title,
            delayMinutes = ReminderScheduler.DEFAULT_SNOOZE_MINUTES,
        )
    }

    private suspend fun handleLogWater(
        context: Context,
        container: io.github.aadhithianm.taskbuddy.AppContainer,
    ) {
        val habit = container.habitRepository.ensureDefaultWaterHabit()
        val updatedLog = container.habitRepository.logWater(delta = 1)
        val prefs = container.preferencesRepository.preferences.first()
        container.reminderScheduler.replanWaterReminders(
            habit = habit,
            loggedToday = updatedLog.count,
            prefs = prefs,
        )
        container.streakRepository.refreshTodayProgress()
        WidgetUpdater.updateWaterAndPet(context)
    }

    companion object {
        const val ACTION_TASK_DONE = "io.github.aadhithianm.taskbuddy.action.TASK_DONE"
        const val ACTION_TASK_SNOOZE = "io.github.aadhithianm.taskbuddy.action.TASK_SNOOZE"
        const val ACTION_LOG_WATER = "io.github.aadhithianm.taskbuddy.action.LOG_WATER"

        const val EXTRA_TASK_ID = "extra_task_id"
        const val EXTRA_TASK_TITLE = "extra_task_title"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"

        private const val INVALID_TASK_ID = -1L
        private const val NO_NOTIFICATION_ID = -1
        private const val REQUEST_CODE_OPEN_APP = 100
        private const val REQUEST_CODE_LOG_WATER = 200
        private const val TASK_REQUEST_CODE_MULTIPLIER = 10
        private const val TASK_DONE_OFFSET = 1
        private const val TASK_SNOOZE_OFFSET = 2

        private val SUPPORTED_ACTIONS = setOf(
            ACTION_TASK_DONE,
            ACTION_TASK_SNOOZE,
            ACTION_LOG_WATER,
        )

        fun createOpenAppPendingIntent(context: Context): PendingIntent {
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            return PendingIntent.getActivity(
                context,
                REQUEST_CODE_OPEN_APP,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        fun createTaskDonePendingIntent(
            context: Context,
            taskId: Long,
            notificationId: Int,
        ): PendingIntent {
            val intent = Intent(context, ReminderActionReceiver::class.java).apply {
                action = ACTION_TASK_DONE
                putExtra(EXTRA_TASK_ID, taskId)
                putExtra(EXTRA_NOTIFICATION_ID, notificationId)
            }
            val requestCode = (taskId.toInt() * TASK_REQUEST_CODE_MULTIPLIER) + TASK_DONE_OFFSET
            return PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        fun createTaskSnoozePendingIntent(
            context: Context,
            taskId: Long,
            taskTitle: String,
            notificationId: Int,
        ): PendingIntent {
            val intent = Intent(context, ReminderActionReceiver::class.java).apply {
                action = ACTION_TASK_SNOOZE
                putExtra(EXTRA_TASK_ID, taskId)
                putExtra(EXTRA_TASK_TITLE, taskTitle)
                putExtra(EXTRA_NOTIFICATION_ID, notificationId)
            }
            val requestCode = (taskId.toInt() * TASK_REQUEST_CODE_MULTIPLIER) + TASK_SNOOZE_OFFSET
            return PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        fun createLogWaterPendingIntent(
            context: Context,
            notificationId: Int,
        ): PendingIntent {
            val intent = Intent(context, ReminderActionReceiver::class.java).apply {
                action = ACTION_LOG_WATER
                putExtra(EXTRA_NOTIFICATION_ID, notificationId)
            }
            return PendingIntent.getBroadcast(
                context,
                REQUEST_CODE_LOG_WATER,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }
    }
}
