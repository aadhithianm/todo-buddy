package io.github.aadhithianm.taskbuddy.notify

import android.annotation.SuppressLint
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import io.github.aadhithianm.taskbuddy.R
import io.github.aadhithianm.taskbuddy.TaskBuddyApp
import io.github.aadhithianm.taskbuddy.engine.PetPersonality
import kotlinx.coroutines.flow.first

class TaskDueWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    @SuppressLint("MissingPermission")
    override suspend fun doWork(): Result {
        val app = applicationContext as? TaskBuddyApp ?: return Result.failure()
        val container = app.container
        val taskId = inputData.getLong(KEY_TASK_ID, INVALID_TASK_ID)
        val task = if (taskId != INVALID_TASK_ID) {
            container.taskRepository.getTaskById(taskId)
        } else {
            null
        }
        if (task != null && !task.isDone) {
            val prefs = container.preferencesRepository.preferences.first()
            val canNotify = container.reminderCopy.canSendPetNotification(prefs) &&
                NotificationPermissionHelper.hasNotificationPermission(applicationContext)
            if (canNotify) {
                postTaskDueNotification(container, prefs, task)
            }
        }
        return Result.success()
    }

    @SuppressLint("MissingPermission")
    private fun postTaskDueNotification(
        container: io.github.aadhithianm.taskbuddy.AppContainer,
        prefs: io.github.aadhithianm.taskbuddy.data.repository.UserPreferences,
        task: io.github.aadhithianm.taskbuddy.data.local.entity.Task,
    ) {
        ReminderChannels.ensureChannels(applicationContext)
        val petEntry = container.petRoster.firstOrNull { it.id == prefs.selectedPetId }
        val personality = petEntry?.personality ?: PetPersonality.CHEERY
        val content = container.reminderCopy.taskDueCopy(
            petName = prefs.petName,
            personality = personality,
            taskTitle = task.title,
            quietPet = prefs.quietPet,
        )

        val notificationId = NOTIFICATION_ID_BASE + task.id.toInt()
        val notification = NotificationCompat.Builder(
            applicationContext,
            ReminderChannels.TASK_DUE_CHANNEL_ID,
        )
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(content.title)
            .setContentText(content.body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(ReminderActionReceiver.createOpenAppPendingIntent(applicationContext))
            .addAction(
                0,
                applicationContext.getString(R.string.notify_action_done),
                ReminderActionReceiver.createTaskDonePendingIntent(
                    context = applicationContext,
                    taskId = task.id,
                    notificationId = notificationId,
                ),
            )
            .addAction(
                0,
                applicationContext.getString(R.string.notify_action_snooze),
                ReminderActionReceiver.createTaskSnoozePendingIntent(
                    context = applicationContext,
                    taskId = task.id,
                    taskTitle = task.title,
                    notificationId = notificationId,
                ),
            )
            .build()

        NotificationManagerCompat.from(applicationContext).notify(notificationId, notification)
        container.reminderCopy.recordPetNotificationSent()
    }

    companion object {
        const val KEY_TASK_ID = "task_id"
        const val KEY_TASK_TITLE = "task_title"
        private const val INVALID_TASK_ID = -1L
        private const val NOTIFICATION_ID_BASE = 10_000
    }
}
