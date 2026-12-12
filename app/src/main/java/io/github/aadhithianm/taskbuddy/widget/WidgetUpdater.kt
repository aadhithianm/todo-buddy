package io.github.aadhithianm.taskbuddy.widget

import android.content.Context
import androidx.glance.appwidget.updateAll

object WidgetUpdater {
    suspend fun updateAll(context: Context) {
        val appContext = context.applicationContext
        TodayTasksWidget().updateAll(appContext)
        PetStreakWidget().updateAll(appContext)
        WaterQuickAddWidget().updateAll(appContext)
    }

    suspend fun updateTasksAndPet(context: Context) {
        val appContext = context.applicationContext
        TodayTasksWidget().updateAll(appContext)
        PetStreakWidget().updateAll(appContext)
    }

    suspend fun updateWaterAndPet(context: Context) {
        val appContext = context.applicationContext
        WaterQuickAddWidget().updateAll(appContext)
        PetStreakWidget().updateAll(appContext)
    }

    suspend fun updatePet(context: Context) {
        val appContext = context.applicationContext
        PetStreakWidget().updateAll(appContext)
    }
}
