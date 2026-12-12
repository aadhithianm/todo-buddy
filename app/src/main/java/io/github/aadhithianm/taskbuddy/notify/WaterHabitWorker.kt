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

class WaterHabitWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    @SuppressLint("MissingPermission")
    override suspend fun doWork(): Result {
        val app = applicationContext as? TaskBuddyApp ?: return Result.failure()
        val container = app.container
        val prefs = container.preferencesRepository.preferences.first()
        val canNotify = container.reminderCopy.canSendHabitNotification(prefs) &&
            NotificationPermissionHelper.hasNotificationPermission(applicationContext)
        if (canNotify) {
            val waterHabit = container.habitRepository.ensureDefaultWaterHabit()
            val logged = container.habitRepository.observeTodayWaterLog().first()?.count ?: 0
            if (waterHabit.enabled && logged < waterHabit.dailyGoal) {
                postWaterNotification(container, prefs, logged, waterHabit.dailyGoal)
            }
        }
        return Result.success()
    }

    @SuppressLint("MissingPermission")
    private fun postWaterNotification(
        container: io.github.aadhithianm.taskbuddy.AppContainer,
        prefs: io.github.aadhithianm.taskbuddy.data.repository.UserPreferences,
        logged: Int,
        goal: Int,
    ) {
        ReminderChannels.ensureChannels(applicationContext)
        val petEntry = container.petRoster.firstOrNull { it.id == prefs.selectedPetId }
        val personality = petEntry?.personality ?: PetPersonality.CHEERY
        val content = container.reminderCopy.waterHabitCopy(
            petName = prefs.petName,
            personality = personality,
            logged = logged,
            goal = goal,
            quietPet = prefs.quietPet,
        )

        val notification = NotificationCompat.Builder(
            applicationContext,
            ReminderChannels.HABIT_CHANNEL_ID,
        )
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(content.title)
            .setContentText(content.body)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(ReminderActionReceiver.createOpenAppPendingIntent(applicationContext))
            .addAction(
                0,
                applicationContext.getString(R.string.notify_action_log_water),
                ReminderActionReceiver.createLogWaterPendingIntent(
                    context = applicationContext,
                    notificationId = NOTIFICATION_ID,
                ),
            )
            .build()

        NotificationManagerCompat.from(applicationContext).notify(NOTIFICATION_ID, notification)
    }

    companion object {
        private const val NOTIFICATION_ID = 30_001
    }
}
