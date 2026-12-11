package io.github.aadhithianm.taskbuddy.core.designsystem.components

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.aadhithianm.taskbuddy.R
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddyRadius
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddySpacing
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddyThemeTokens
import io.github.aadhithianm.taskbuddy.data.local.entity.TaskPriority

private val IndicatorSize = 8.dp

private data class PriorityBadgeStyle(
    @StringRes val labelRes: Int,
    val indicatorColor: Color,
    val containerColor: Color,
    val contentColor: Color,
)

@Composable
fun PriorityBadge(
    priority: TaskPriority,
    modifier: Modifier = Modifier,
) {
    val style = priorityBadgeStyle(priority)
    val label = stringResource(style.labelRes)
    val a11yLabel = stringResource(R.string.a11y_priority_badge, label)

    Surface(
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = a11yLabel
        },
        shape = RoundedCornerShape(TaskBuddyRadius.Small),
        color = style.containerColor,
        contentColor = style.contentColor,
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = TaskBuddySpacing.Sm,
                vertical = TaskBuddySpacing.Xs,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Xs),
        ) {
            PriorityIndicator(priority = priority, color = style.indicatorColor)
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun priorityBadgeStyle(priority: TaskPriority): PriorityBadgeStyle {
    val extended = TaskBuddyThemeTokens.colors
    return when (priority) {
        TaskPriority.HIGH -> PriorityBadgeStyle(
            labelRes = R.string.priority_high,
            indicatorColor = extended.priorityHigh,
            containerColor = extended.priorityHighContainer,
            contentColor = extended.onPriorityHighContainer,
        )
        TaskPriority.MEDIUM -> PriorityBadgeStyle(
            labelRes = R.string.priority_medium,
            indicatorColor = extended.priorityMedium,
            containerColor = extended.priorityMediumContainer,
            contentColor = extended.onPriorityMediumContainer,
        )
        TaskPriority.LOW -> PriorityBadgeStyle(
            labelRes = R.string.priority_low,
            indicatorColor = extended.priorityLow,
            containerColor = extended.priorityLowContainer,
            contentColor = extended.onPriorityLowContainer,
        )
    }
}

@Composable
private fun PriorityIndicator(
    priority: TaskPriority,
    color: Color,
) {
    // Distinct shape per priority so status never relies on color alone
    Canvas(modifier = Modifier.size(IndicatorSize)) {
        when (priority) {
            TaskPriority.HIGH -> {
                val diamond = Path().apply {
                    moveTo(size.width / 2f, 0f)
                    lineTo(size.width, size.height / 2f)
                    lineTo(size.width / 2f, size.height)
                    lineTo(0f, size.height / 2f)
                    close()
                }
                drawPath(diamond, color = color)
            }
            TaskPriority.MEDIUM -> drawCircle(color = color)
            TaskPriority.LOW -> drawRect(color = color)
        }
    }
}
