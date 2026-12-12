package io.github.aadhithianm.taskbuddy.notify

import android.annotation.SuppressLint
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import io.github.aadhithianm.taskbuddy.R
import io.github.aadhithianm.taskbuddy.TaskBuddyApp
import io.github.aadhithianm.taskbuddy.data.local.entity.TaskPriority
import io.github.aadhithianm.taskbuddy.engine.PetPersonality
import kotlinx.coroutines.flow.first

class StreakRiskWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    @SuppressLint("MissingPermission")
    override suspend fun doWork(): Result {
        val app = applicationContext as? TaskBuddyApp ?: return Result.failure()
        val container = app.container
        val prefs = container.preferencesRepository.preferences.first()
        val canNotify = container.reminderCopy.canSendStreakRiskNotification(prefs) &&
            NotificationPermissionHelper.hasNotificationPermission(applicationContext)
        if (canNotify) {
            val todayRecord = container.streakRepository.refreshTodayProgress()
            if (!todayRecord.prioritySatisfied) {
                postStreakRiskNotification(container, prefs)
            }
        }
        return Result.success()
    }

    @SuppressLint("MissingPermission")
    private suspend fun postStreakRiskNotification(
        container: io.github.aadhithianm.taskbuddy.AppContainer,
        prefs: io.github.aadhithianm.taskbuddy.data.repository.UserPreferences,
    ) {
        val today = container.streakEngine.today(prefs.dayStartHour)
        val remainingPriorityTasks = container.taskRepository.observeAllTasks().first().count { task ->
            !task.isDone &&
                task.priority == TaskPriority.HIGH &&
                task.dueDate != null &&
                !task.dueDate.isAfter(today)
        }
        val streakState = container.streakRepository.observeStreakState().first()

        ReminderChannels.ensureChannels(applicationContext)
        val petEntry = container.petRoster.firstOrNull { it.id == prefs.selectedPetId }
        val personality = petEntry?.personality ?: PetPersonality.CHEERY
        val content = container.reminderCopy.streakRiskCopy(
            petName = prefs.petName,
            personality = personality,
            remainingPriorityCount = remainingPriorityTasks.coerceAtLeast(1),
            currentStreak = streakState.current,
            quietPet = prefs.quietPet,
        )

        val notification = NotificationCompat.Builder(
            applicationContext,
            ReminderChannels.STREAK_RISK_CHANNEL_ID,
        )
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(content.title)
            .setContentText(content.body)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(ReminderActionReceiver.createOpenAppPendingIntent(applicationContext))
            .build()

        NotificationManagerCompat.from(applicationContext).notify(NOTIFICATION_ID, notification)
        container.reminderCopy.recordStreakRiskSent()
    }

    companion object {
        private const val NOTIFICATION_ID = 20_001
    }
}
