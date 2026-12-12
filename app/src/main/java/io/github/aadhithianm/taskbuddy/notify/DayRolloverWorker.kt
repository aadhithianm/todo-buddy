package io.github.aadhithianm.taskbuddy.notify

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import io.github.aadhithianm.taskbuddy.TaskBuddyApp
import io.github.aadhithianm.taskbuddy.widget.WidgetUpdater
import kotlinx.coroutines.flow.first

class DayRolloverWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as? TaskBuddyApp ?: return Result.failure()
        val container = app.container

        container.streakRepository.evaluatePendingDays()

        val prefs = container.preferencesRepository.preferences.first()
        val waterHabit = container.habitRepository.ensureDefaultWaterHabit()
        val loggedWater = container.habitRepository.observeTodayWaterLog().first()?.count ?: 0
        container.reminderScheduler.replanWaterReminders(
            habit = waterHabit,
            loggedToday = loggedWater,
            prefs = prefs,
        )
        if (prefs.remindersEnabled) {
            container.reminderScheduler.scheduleStreakRiskForToday()
        }
        WidgetUpdater.updateAll(applicationContext)
        return Result.success()
    }
}
