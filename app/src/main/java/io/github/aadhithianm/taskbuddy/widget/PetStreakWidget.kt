package io.github.aadhithianm.taskbuddy.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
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
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import io.github.aadhithianm.taskbuddy.MainActivity
import io.github.aadhithianm.taskbuddy.R
import io.github.aadhithianm.taskbuddy.TaskBuddyApp

private val PET_CARD_RADIUS = 16.dp
private val PILL_RADIUS = 10.dp
private val WIDGET_PADDING = 14.dp
private val SECTION_SPACING = 6.dp
private val PILL_HORIZONTAL_PADDING = 10.dp
private val PILL_VERTICAL_PADDING = 4.dp
private val NAME_FONT_SIZE = 16.sp
private val SUBTITLE_FONT_SIZE = 12.sp
private val STREAK_FONT_SIZE = 22.sp

class PetStreakWidget : GlanceAppWidget() {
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
        val state = loader.loadPetStreakState()

        provideContent {
            TaskBuddyGlanceTheme(colorSchemes = colorSchemes) {
                PetStreakWidgetContent(
                    context = context,
                    state = state,
                )
            }
        }
    }
}

class PetStreakWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PetStreakWidget()
}

@Composable
private fun PetStreakWidgetContent(
    context: Context,
    state: PetStreakWidgetState,
) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(PET_CARD_RADIUS)
            .background(GlanceTheme.colors.surface)
            .clickable(actionStartActivity<MainActivity>())
            .padding(WIDGET_PADDING),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = state.petName,
                    maxLines = 1,
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurface,
                        fontSize = NAME_FONT_SIZE,
                        fontWeight = FontWeight.Bold,
                    ),
                )
                Text(
                    text = "${state.petSpecies} • ${state.moodLabel}",
                    maxLines = 1,
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurfaceVariant,
                        fontSize = SUBTITLE_FONT_SIZE,
                    ),
                )
            }

            Box(
                modifier = GlanceModifier.padding(start = SECTION_SPACING),
            ) {
                PetStreakBadge(currentStreak = state.currentStreak)
            }
        }

        Spacer(modifier = GlanceModifier.height(SECTION_SPACING))

        Text(
            text = context.getString(
                R.string.widget_streak_summary,
                state.currentStreak,
                state.bestStreak,
            ),
            maxLines = 1,
            style = TextStyle(
                color = GlanceTheme.colors.primary,
                fontSize = SUBTITLE_FONT_SIZE,
                fontWeight = FontWeight.Medium,
            ),
        )
    }
}

@Composable
private fun PetStreakBadge(currentStreak: Int) {
    Box(
        modifier = GlanceModifier
            .cornerRadius(PILL_RADIUS)
            .background(GlanceTheme.colors.primaryContainer)
            .padding(horizontal = PILL_HORIZONTAL_PADDING, vertical = PILL_VERTICAL_PADDING),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "${currentStreak}d",
            style = TextStyle(
                color = GlanceTheme.colors.onPrimaryContainer,
                fontSize = STREAK_FONT_SIZE,
                fontWeight = FontWeight.Bold,
            ),
        )
    }
}
