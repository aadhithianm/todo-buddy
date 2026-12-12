package io.github.aadhithianm.taskbuddy.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextDecoration
import androidx.glance.text.TextStyle
import io.github.aadhithianm.taskbuddy.MainActivity
import io.github.aadhithianm.taskbuddy.R
import io.github.aadhithianm.taskbuddy.TaskBuddyApp

private val CARD_CORNER_RADIUS = 16.dp
private val ROW_CORNER_RADIUS = 10.dp
private val CHECK_BOX_SIZE = 20.dp
private val CHECK_BOX_RADIUS = 6.dp
private val WIDGET_PADDING = 14.dp
private val HEADER_SPACING = 8.dp
private val ROW_VERTICAL_PADDING = 6.dp
private val ROW_HORIZONTAL_PADDING = 8.dp
private val ROW_SPACING = 6.dp
private val TITLE_FONT_SIZE = 15.sp
private val META_FONT_SIZE = 12.sp
private val TASK_TITLE_FONT_SIZE = 13.sp
private val CHECK_FONT_SIZE = 11.sp

private val KEY_TASK_ID = ActionParameters.Key<Long>("widget_task_id")

class TodayTasksWidget : GlanceAppWidget() {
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
        val state = loader.loadTodayTasksState()

        provideContent {
            TaskBuddyGlanceTheme(colorSchemes = colorSchemes) {
                TodayTasksWidgetContent(
                    context = context,
                    state = state,
                )
            }
        }
    }
}

class TodayTasksWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TodayTasksWidget()
}

class ToggleTodayTaskAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val taskId = parameters[KEY_TASK_ID] ?: return
        val app = context.applicationContext as? TaskBuddyApp ?: return
        val container = app.container

        if (container.taskRepository.toggleTaskDone(taskId)) {
            val updated = container.taskRepository.getTaskById(taskId)
            if (updated?.isDone == true) {
                container.reminderScheduler.cancelTaskReminder(taskId)
            } else if (updated != null) {
                container.reminderScheduler.scheduleTaskReminder(updated)
            }
            container.streakRepository.refreshTodayProgress()
            WidgetUpdater.updateTasksAndPet(context)
        }
    }
}

@Composable
private fun TodayTasksWidgetContent(
    context: Context,
    state: TodayTasksWidgetState,
) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(CARD_CORNER_RADIUS)
            .background(GlanceTheme.colors.surface)
            .padding(WIDGET_PADDING),
    ) {
        TodayWidgetHeader(context = context, state = state)
        Spacer(modifier = GlanceModifier.height(HEADER_SPACING))

        if (state.tasks.isEmpty()) {
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .clickable(actionStartActivity<MainActivity>()),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = context.getString(R.string.widget_today_empty),
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurfaceVariant,
                        fontSize = TASK_TITLE_FONT_SIZE,
                    ),
                )
            }
        } else {
            LazyColumn(
                modifier = GlanceModifier.fillMaxSize(),
            ) {
                items(
                    items = state.tasks,
                    itemId = { it.id },
                ) { task ->
                    TodayTaskWidgetRow(context = context, task = task)
                }
            }
        }
    }
}

@Composable
private fun TodayWidgetHeader(
    context: Context,
    state: TodayTasksWidgetState,
) {
    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .clickable(actionStartActivity<MainActivity>()),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = context.getString(R.string.widget_today_title),
            style = TextStyle(
                color = GlanceTheme.colors.onSurface,
                fontSize = TITLE_FONT_SIZE,
                fontWeight = FontWeight.Bold,
            ),
        )
        Spacer(modifier = GlanceModifier.defaultWeight())
        Text(
            text = "${state.completedCount}/${state.totalCount}",
            style = TextStyle(
                color = GlanceTheme.colors.primary,
                fontSize = META_FONT_SIZE,
                fontWeight = FontWeight.Medium,
            ),
        )
    }
}

@Composable
private fun TodayTaskWidgetRow(
    context: Context,
    task: TodayWidgetTask,
) {
    Column(modifier = GlanceModifier.fillMaxWidth()) {
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .cornerRadius(ROW_CORNER_RADIUS)
                .background(GlanceTheme.colors.surfaceVariant)
                .clickable(
                    actionRunCallback<ToggleTodayTaskAction>(
                        actionParametersOf(KEY_TASK_ID to task.id),
                    ),
                )
                .padding(horizontal = ROW_HORIZONTAL_PADDING, vertical = ROW_VERTICAL_PADDING),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TodayTaskCheckBox(isDone = task.isDone)
            Spacer(modifier = GlanceModifier.width(HEADER_SPACING))

            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = task.title,
                    maxLines = 1,
                    style = TextStyle(
                        color = if (task.isDone) {
                            GlanceTheme.colors.onSurfaceVariant
                        } else {
                            GlanceTheme.colors.onSurface
                        },
                        fontSize = TASK_TITLE_FONT_SIZE,
                        fontWeight = if (task.isPriority) FontWeight.Bold else FontWeight.Medium,
                        textDecoration = if (task.isDone) TextDecoration.LineThrough else TextDecoration.None,
                    ),
                )
            }

            TodayTaskTrailingLabel(context = context, task = task)
        }
        Spacer(modifier = GlanceModifier.height(ROW_SPACING))
    }
}

@Composable
private fun TodayTaskCheckBox(isDone: Boolean) {
    Box(
        modifier = GlanceModifier
            .size(CHECK_BOX_SIZE)
            .cornerRadius(CHECK_BOX_RADIUS)
            .background(
                if (isDone) GlanceTheme.colors.primary else GlanceTheme.colors.surface,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (isDone) {
            Text(
                text = "✓",
                style = TextStyle(
                    color = GlanceTheme.colors.onPrimary,
                    fontSize = CHECK_FONT_SIZE,
                    fontWeight = FontWeight.Bold,
                ),
            )
        }
    }
}

@Composable
private fun TodayTaskTrailingLabel(
    context: Context,
    task: TodayWidgetTask,
) {
    val label = when {
        task.isPriority && !task.isDone -> context.getString(R.string.priority_high)
        task.dueTimeLabel != null -> task.dueTimeLabel
        else -> null
    } ?: return

    Spacer(modifier = GlanceModifier.width(ROW_SPACING))
    Text(
        text = label,
        style = TextStyle(
            color = if (task.isPriority && !task.isDone) {
                GlanceTheme.colors.primary
            } else {
                GlanceTheme.colors.onSurfaceVariant
            },
            fontSize = CHECK_FONT_SIZE,
            fontWeight = if (task.isPriority && !task.isDone) FontWeight.Bold else FontWeight.Normal,
        ),
    )
}
