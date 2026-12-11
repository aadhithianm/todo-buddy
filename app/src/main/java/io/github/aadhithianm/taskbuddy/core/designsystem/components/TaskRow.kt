package io.github.aadhithianm.taskbuddy.core.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.aadhithianm.taskbuddy.R
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddyMotion
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddySpacing
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddyThemeTokens
import io.github.aadhithianm.taskbuddy.data.local.entity.TaskPriority

private const val CHECK_START_X = 0.28f
private const val CHECK_START_Y = 0.52f
private const val CHECK_MID_X = 0.44f
private const val CHECK_MID_Y = 0.68f
private const val CHECK_END_X = 0.74f
private const val CHECK_END_Y = 0.34f
private val CheckCircleSize = 24.dp
private val CheckStrokeWidth = 2.dp
private val CategoryDotSize = 8.dp

@Immutable
data class TaskRowData(
    val title: String,
    val isDone: Boolean,
    val priority: TaskPriority,
    val categoryName: String? = null,
    val categoryColor: Color? = null,
    val dueLabel: String? = null,
)

@Composable
fun TaskRow(
    data: TaskRowData,
    onToggleDone: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = TaskBuddyThemeTokens.reduceMotion
    val checkProgress by animateFloatAsState(
        targetValue = if (data.isDone) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (reduceMotion) TaskBuddyMotion.InstantMs else TaskBuddyMotion.TaskCheckDrawMs,
            easing = TaskBuddyMotion.EnterEasing,
        ),
        label = "taskCheckProgress",
    )
    val titleColor by animateColorAsState(
        targetValue = if (data.isDone) {
            MaterialTheme.colorScheme.onSurfaceVariant
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        animationSpec = tween(
            durationMillis = if (reduceMotion) TaskBuddyMotion.InstantMs else TaskBuddyMotion.TaskStrikeMs,
        ),
        label = "taskTitleColor",
    )

    TaskBuddyCard(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick,
        contentPadding = PaddingValues(
            start = TaskBuddySpacing.Xs,
            end = TaskBuddySpacing.Lg,
            top = TaskBuddySpacing.Sm,
            bottom = TaskBuddySpacing.Sm,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .sizeIn(minHeight = TaskBuddySpacing.TouchTargetMin),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Sm),
        ) {
            TaskRowCheckButton(
                title = data.title,
                isDone = data.isDone,
                checkProgress = checkProgress,
                onToggleDone = onToggleDone,
            )
            TaskRowBody(
                data = data,
                titleColor = titleColor,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun TaskRowCheckButton(
    title: String,
    isDone: Boolean,
    checkProgress: Float,
    onToggleDone: () -> Unit,
) {
    val extendedColors = TaskBuddyThemeTokens.colors
    val checkA11yLabel = if (isDone) {
        stringResource(R.string.a11y_mark_task_undone, title)
    } else {
        stringResource(R.string.a11y_mark_task_done, title)
    }

    Box(
        modifier = Modifier
            .size(TaskBuddySpacing.TouchTargetMin)
            .clip(CircleShape)
            .clickable(role = Role.Checkbox, onClick = onToggleDone)
            .semantics { contentDescription = checkA11yLabel },
        contentAlignment = Alignment.Center,
    ) {
        TaskCheckCircle(
            progress = checkProgress,
            checkedFillColor = extendedColors.success,
            checkedStrokeColor = extendedColors.onSuccess,
            uncheckedBorderColor = MaterialTheme.colorScheme.outline,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TaskRowBody(
    data: TaskRowData,
    titleColor: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Xs),
    ) {
        Text(
            text = data.title,
            style = MaterialTheme.typography.bodyLarge.copy(
                textDecoration = if (data.isDone) TextDecoration.LineThrough else TextDecoration.None,
            ),
            color = titleColor,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (data.priority == TaskPriority.HIGH || data.categoryName != null || data.dueLabel != null) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Sm),
                verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Xs),
            ) {
                PriorityBadge(priority = data.priority)
                data.categoryName?.let { name ->
                    CategoryChipLabel(
                        name = name,
                        color = data.categoryColor ?: MaterialTheme.colorScheme.primary,
                    )
                }
                data.dueLabel?.let { due ->
                    Text(
                        text = due,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        modifier = Modifier.padding(vertical = TaskBuddySpacing.Xs),
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryChipLabel(
    name: String,
    color: Color,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Xs),
        modifier = Modifier.padding(vertical = TaskBuddySpacing.Xs),
    ) {
        Box(
            modifier = Modifier
                .size(CategoryDotSize)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            text = name,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun TaskCheckCircle(
    progress: Float,
    checkedFillColor: Color,
    checkedStrokeColor: Color,
    uncheckedBorderColor: Color,
) {
    Canvas(modifier = Modifier.size(CheckCircleSize)) {
        val strokeWidth = CheckStrokeWidth.toPx()
        val radius = (size.minDimension - strokeWidth) / 2f
        val center = Offset(size.width / 2f, size.height / 2f)

        drawCircle(
            color = uncheckedBorderColor,
            radius = radius,
            center = center,
            style = Stroke(width = strokeWidth),
        )

        if (progress > 0f) {
            drawCircle(
                color = checkedFillColor.copy(alpha = progress),
                radius = radius,
                center = center,
            )

            val checkPath = Path().apply {
                moveTo(size.width * CHECK_START_X, size.height * CHECK_START_Y)
                lineTo(size.width * CHECK_MID_X, size.height * CHECK_MID_Y)
                lineTo(size.width * CHECK_END_X, size.height * CHECK_END_Y)
            }
            val measure = PathMeasure().apply { setPath(checkPath, false) }
            val drawnPath = Path()
            measure.getSegment(0f, measure.length * progress, drawnPath, true)

            drawPath(
                path = drawnPath,
                color = checkedStrokeColor,
                style = Stroke(
                    width = strokeWidth,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
            )
        }
    }
}
