package io.github.aadhithianm.taskbuddy.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.Button
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import io.github.aadhithianm.taskbuddy.MainActivity
import io.github.aadhithianm.taskbuddy.R
import io.github.aadhithianm.taskbuddy.TaskBuddyApp
import kotlinx.coroutines.flow.first

private val WATER_CARD_RADIUS = 16.dp
private val WIDGET_PADDING = 14.dp
private val SPACING_SMALL = 4.dp
private val SPACING_HORIZONTAL = 8.dp
private val TITLE_FONT_SIZE = 14.sp
private val COUNT_FONT_SIZE = 20.sp
private val SUBTITLE_FONT_SIZE = 12.sp

class WaterQuickAddWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as? TaskBuddyApp
        if (app == null) {
            provideContent {
                Text(text = context.getString(R.string.app_name))
            }
            return
        }
        val loader = WidgetDataLoader(context = context, container = app.container)
        val colorSchemes = loader.loadColorSchemes()
        val state = loader.loadWaterQuickAddState()

        provideContent {
            TaskBuddyGlanceTheme(colorSchemes = colorSchemes) {
                WaterQuickAddWidgetContent(
                    context = context,
                    state = state,
                )
            }
        }
    }
}

class WaterQuickAddWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WaterQuickAddWidget()
}

class AddWaterGlassAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val app = context.applicationContext as? TaskBuddyApp ?: return
        val container = app.container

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
}

@Composable
private fun WaterQuickAddWidgetContent(
    context: Context,
    state: WaterQuickAddWidgetState,
) {
    Row(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(WATER_CARD_RADIUS)
            .background(GlanceTheme.colors.surface)
            .clickable(actionStartActivity<MainActivity>())
            .padding(WIDGET_PADDING),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = GlanceModifier.defaultWeight()) {
            Text(
                text = context.getString(R.string.widget_water_title),
                style = TextStyle(
                    color = GlanceTheme.colors.onSurfaceVariant,
                    fontSize = TITLE_FONT_SIZE,
                    fontWeight = FontWeight.Medium,
                ),
            )
            Spacer(modifier = GlanceModifier.height(SPACING_SMALL))
            Text(
                text = "${state.count} / ${state.goal}",
                style = TextStyle(
                    color = GlanceTheme.colors.onSurface,
                    fontSize = COUNT_FONT_SIZE,
                    fontWeight = FontWeight.Bold,
                ),
            )
            Text(
                text = state.unit,
                maxLines = 1,
                style = TextStyle(
                    color = GlanceTheme.colors.primary,
                    fontSize = SUBTITLE_FONT_SIZE,
                    fontWeight = FontWeight.Medium,
                ),
            )
        }

        Spacer(modifier = GlanceModifier.width(SPACING_HORIZONTAL))

        Button(
            text = context.getString(R.string.widget_water_add_one),
            onClick = actionRunCallback<AddWaterGlassAction>(),
        )
    }
}
