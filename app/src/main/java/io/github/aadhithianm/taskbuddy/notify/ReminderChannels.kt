package io.github.aadhithianm.taskbuddy.notify

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import io.github.aadhithianm.taskbuddy.R

object ReminderChannels {
    const val TASK_DUE_CHANNEL_ID = "task_due"
    const val STREAK_RISK_CHANNEL_ID = "streak_risk"
    const val HABIT_CHANNEL_ID = "habit"

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channels = listOf(
            NotificationChannel(
                TASK_DUE_CHANNEL_ID,
                context.getString(R.string.channel_task_due_name),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = context.getString(R.string.channel_task_due_description)
            },
            NotificationChannel(
                STREAK_RISK_CHANNEL_ID,
                context.getString(R.string.channel_streak_risk_name),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = context.getString(R.string.channel_streak_risk_description)
            },
            NotificationChannel(
                HABIT_CHANNEL_ID,
                context.getString(R.string.channel_habit_name),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = context.getString(R.string.channel_habit_description)
            },
        )
        manager.createNotificationChannels(channels)
    }
}
