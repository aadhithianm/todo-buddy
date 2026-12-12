package io.github.aadhithianm.taskbuddy.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import io.github.aadhithianm.taskbuddy.TaskBuddyApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootAndTimeChangeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action
        val app = context.applicationContext as? TaskBuddyApp
        if (action == null || action !in ALLOWED_ACTIONS || app == null) return
        val container = app.container
        val pendingResult = goAsync()

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                ReminderChannels.ensureChannels(app)
                val prefs = container.preferencesRepository.preferences.first()
                val tasks = container.taskRepository.observeAllTasks().first()
                val waterHabit = container.habitRepository.observeWaterHabit().first()
                val waterLog = container.habitRepository.observeTodayWaterLog().first()
                container.reminderScheduler.replanAll(
                    tasks = tasks,
                    waterHabit = waterHabit,
                    loggedWaterToday = waterLog?.count ?: 0,
                    prefs = prefs,
                )
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private val ALLOWED_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
        )
    }
}
