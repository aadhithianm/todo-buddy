package io.github.aadhithianm.taskbuddy.feature.stats

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.aadhithianm.taskbuddy.R
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddyRadius
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddySpacing
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddyThemeTokens
import io.github.aadhithianm.taskbuddy.core.designsystem.components.TaskBuddyCard
import io.github.aadhithianm.taskbuddy.data.local.entity.DayRecord
import io.github.aadhithianm.taskbuddy.data.local.entity.DayStatus
import io.github.aadhithianm.taskbuddy.data.local.entity.StreakState
import io.github.aadhithianm.taskbuddy.data.repository.StreakMode
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle

private val StatusIconSize = 14.dp
private val LegendIconSize = 16.dp
private val CellBorderWidth = 1.dp
private const val DAYS_IN_WEEK = 7

enum class StreakCalendarViewMode {
    WEEK,
    MONTH,
}

@Immutable
private data class DayStatusVisual(
    val icon: ImageVector,
    @StringRes val labelRes: Int,
    val containerColor: Color,
    val contentColor: Color,
)

@Immutable
data class StreakCalendarState(
    val streakState: StreakState,
    val streakMode: StreakMode,
    val restWeekday: DayOfWeek,
    val pendingRestWeekday: DayOfWeek?,
    val pendingRestEffectiveDate: LocalDate?,
    val today: LocalDate,
    val dayRecords: List<DayRecord>,
)

@Composable
fun StreakCalendarCard(
    state: StreakCalendarState,
    modifier: Modifier = Modifier,
) {
    var viewMode by remember { mutableStateOf(StreakCalendarViewMode.WEEK) }
    val recordsByDate = remember(state.dayRecords) { state.dayRecords.associateBy { it.date } }

    TaskBuddyCard(modifier = modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Md)) {
            StreakSummaryHeader(
                streakState = state.streakState,
                viewMode = viewMode,
                onViewModeChange = { viewMode = it },
            )
            GraceStatusBanner(
                streakState = state.streakState,
                streakMode = state.streakMode,
                restWeekday = state.restWeekday,
                pendingRestWeekday = state.pendingRestWeekday,
                pendingRestEffectiveDate = state.pendingRestEffectiveDate,
            )
            CalendarGrid(
                viewMode = viewMode,
                today = state.today,
                recordsByDate = recordsByDate,
            )
            CalendarStatusLegend()
        }
    }
}

@Composable
private fun StreakSummaryHeader(
    streakState: StreakState,
    viewMode: StreakCalendarViewMode,
    onViewModeChange: (StreakCalendarViewMode) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Sm)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.stats_streak_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Xs)) {
                FilterChip(
                    selected = viewMode == StreakCalendarViewMode.WEEK,
                    onClick = { onViewModeChange(StreakCalendarViewMode.WEEK) },
                    modifier = Modifier.sizeIn(minHeight = TaskBuddySpacing.TouchTargetMin),
                    shape = RoundedCornerShape(TaskBuddyRadius.Small),
                    label = { Text(stringResource(R.string.stats_view_week)) },
                )
                FilterChip(
                    selected = viewMode == StreakCalendarViewMode.MONTH,
                    onClick = { onViewModeChange(StreakCalendarViewMode.MONTH) },
                    modifier = Modifier.sizeIn(minHeight = TaskBuddySpacing.TouchTargetMin),
                    shape = RoundedCornerShape(TaskBuddyRadius.Small),
                    label = { Text(stringResource(R.string.stats_view_month)) },
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Md),
        ) {
            StreakStatBox(
                label = stringResource(R.string.stats_current_streak_label),
                days = streakState.current,
                modifier = Modifier.weight(1f),
            )
            StreakStatBox(
                label = stringResource(R.string.stats_best_streak_label),
                days = streakState.best,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun StreakStatBox(
    label: String,
    days: Int,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(TaskBuddyRadius.Small),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Column(
            modifier = Modifier.padding(TaskBuddySpacing.Md),
            verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Xs),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = pluralStringResource(R.plurals.stats_streak_days_value, days, days),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun GraceStatusBanner(
    streakState: StreakState,
    streakMode: StreakMode,
    restWeekday: DayOfWeek,
    pendingRestWeekday: DayOfWeek?,
    pendingRestEffectiveDate: LocalDate?,
) {
    val locale = LocalConfiguration.current.locales[0]
    val dateFormatter = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM) }
    val statusText = when (streakMode) {
        StreakMode.STRICT -> stringResource(R.string.stats_mode_strict)
        StreakMode.GENTLE -> if (streakState.graceAvailable) {
            stringResource(R.string.stats_grace_ready)
        } else {
            stringResource(R.string.stats_grace_progress, streakState.graceProgress)
        }
        StreakMode.REST_DAY -> {
            val dayName = restWeekday.getDisplayName(TextStyle.FULL, locale)
            if (pendingRestWeekday != null && pendingRestEffectiveDate != null) {
                val pendingName = pendingRestWeekday.getDisplayName(TextStyle.FULL, locale)
                stringResource(
                    R.string.stats_mode_rest_pending,
                    pendingName,
                    pendingRestEffectiveDate.format(dateFormatter),
                )
            } else {
                stringResource(R.string.stats_mode_rest_day, dayName)
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(TaskBuddyRadius.Small),
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Text(
            text = statusText,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(horizontal = TaskBuddySpacing.Md, vertical = TaskBuddySpacing.Sm),
        )
    }
}

@Composable
private fun CalendarGrid(
    viewMode: StreakCalendarViewMode,
    today: LocalDate,
    recordsByDate: Map<LocalDate, DayRecord>,
) {
    val dates = remember(viewMode, today) {
        if (viewMode == StreakCalendarViewMode.WEEK) {
            buildWeekDates(today)
        } else {
            buildMonthDates(today)
        }
    }
    val locale = LocalConfiguration.current.locales[0]

    Column(verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Xs)) {
        if (viewMode == StreakCalendarViewMode.MONTH) {
            Text(
                text = YearMonth.from(today).month.getDisplayName(TextStyle.FULL, locale) +
                    " ${today.year}",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = TaskBuddySpacing.Xs),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Xs),
        ) {
            DayOfWeek.entries.forEach { dayOfWeek ->
                Text(
                    text = dayOfWeek.getDisplayName(TextStyle.NARROW, locale),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        dates.chunked(DAYS_IN_WEEK).forEach { week ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Xs),
            ) {
                week.forEach { date ->
                    if (date == null) {
                        Box(modifier = Modifier.weight(1f))
                    } else {
                        val status = recordsByDate[date]?.status
                            ?: if (date == today) DayStatus.PENDING else null
                        CalendarDayCell(
                            date = date,
                            status = status,
                            isToday = date == today,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarDayCell(
    date: LocalDate,
    status: DayStatus?,
    isToday: Boolean,
    modifier: Modifier = Modifier,
) {
    val visual = status?.let { dayStatusVisual(it) }
    val containerColor = visual?.containerColor ?: MaterialTheme.colorScheme.surfaceVariant
    val contentColor = visual?.contentColor ?: MaterialTheme.colorScheme.onSurfaceVariant
    val dateFormatter = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM) }
    val statusLabel = visual?.let { stringResource(it.labelRes) }
    val a11yLabel = if (statusLabel != null) {
        stringResource(R.string.a11y_stats_day_cell, date.format(dateFormatter), statusLabel)
    } else {
        stringResource(R.string.a11y_stats_day_empty, date.format(dateFormatter))
    }

    Surface(
        modifier = modifier
            .sizeIn(minHeight = TaskBuddySpacing.TouchTargetMin)
            .semantics(mergeDescendants = true) { contentDescription = a11yLabel },
        shape = RoundedCornerShape(TaskBuddyRadius.Small),
        color = containerColor,
        contentColor = contentColor,
        border = if (isToday) {
            BorderStroke(CellBorderWidth, MaterialTheme.colorScheme.primary)
        } else {
            null
        },
    ) {
        Column(
            modifier = Modifier.padding(vertical = TaskBuddySpacing.Xs, horizontal = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = date.dayOfMonth.toString(),
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
            )
            if (visual != null) {
                Icon(
                    imageVector = visual.icon,
                    contentDescription = null,
                    modifier = Modifier.size(StatusIconSize),
                )
                Text(
                    text = stringResource(visual.labelRes),
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CalendarStatusLegend() {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Md),
        verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Xs),
    ) {
        DayStatus.entries.forEach { status ->
            val visual = dayStatusVisual(status)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Xs),
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(TaskBuddyRadius.Small))
                        .background(visual.containerColor)
                        .padding(TaskBuddySpacing.Xs),
                ) {
                    Icon(
                        imageVector = visual.icon,
                        contentDescription = null,
                        tint = visual.contentColor,
                        modifier = Modifier.size(LegendIconSize),
                    )
                }
                Text(
                    text = stringResource(visual.labelRes),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun dayStatusVisual(status: DayStatus): DayStatusVisual {
    val colors = TaskBuddyThemeTokens.colors
    return when (status) {
        DayStatus.COMPLETED -> DayStatusVisual(
            icon = Icons.Rounded.Check,
            labelRes = R.string.stats_status_completed,
            containerColor = colors.successContainer,
            contentColor = colors.onSuccessContainer,
        )
        DayStatus.GRACED -> DayStatusVisual(
            icon = Icons.Rounded.Favorite,
            labelRes = R.string.stats_status_graced,
            containerColor = colors.warningContainer,
            contentColor = colors.onWarningContainer,
        )
        DayStatus.RESTED -> DayStatusVisual(
            icon = Icons.Rounded.Star,
            labelRes = R.string.stats_status_rested,
            containerColor = colors.accentContainer,
            contentColor = colors.onAccentContainer,
        )
        DayStatus.BROKEN -> DayStatusVisual(
            icon = Icons.Rounded.Close,
            labelRes = R.string.stats_status_broken,
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
        )
        DayStatus.PENDING -> DayStatusVisual(
            icon = Icons.Rounded.DateRange,
            labelRes = R.string.stats_status_pending,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
}

private fun buildWeekDates(today: LocalDate): List<LocalDate?> {
    val mondayOffset = today.dayOfWeek.value - DayOfWeek.MONDAY.value
    val startOfWeek = today.minusDays(mondayOffset.toLong())
    return (0 until DAYS_IN_WEEK).map { startOfWeek.plusDays(it.toLong()) }
}

private fun buildMonthDates(today: LocalDate): List<LocalDate?> {
    val yearMonth = YearMonth.from(today)
    val firstDay = yearMonth.atDay(1)
    val leadingBlanks = firstDay.dayOfWeek.value - DayOfWeek.MONDAY.value
    val totalDays = yearMonth.lengthOfMonth()
    val cells = buildList<LocalDate?> {
        repeat(leadingBlanks) { add(null) }
        for (day in 1..totalDays) {
            add(yearMonth.atDay(day))
        }
        while (size % DAYS_IN_WEEK != 0) {
            add(null)
        }
    }
    return cells
}
