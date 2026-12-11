package io.github.aadhithianm.taskbuddy.core.designsystem.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddyRadius
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddySpacing

@Immutable
data class TaskBuddyCardColors(
    val containerColor: Color,
    val contentColor: Color,
    val borderColor: Color,
)

object TaskBuddyCardDefaults {
    @Composable
    fun colors(
        containerColor: Color = MaterialTheme.colorScheme.surface,
        contentColor: Color = MaterialTheme.colorScheme.onSurface,
        borderColor: Color = MaterialTheme.colorScheme.outline,
    ): TaskBuddyCardColors = TaskBuddyCardColors(
        containerColor = containerColor,
        contentColor = contentColor,
        borderColor = borderColor,
    )
}

@Composable
fun TaskBuddyCard(
    modifier: Modifier = Modifier,
    colors: TaskBuddyCardColors = TaskBuddyCardDefaults.colors(),
    contentPadding: PaddingValues = PaddingValues(TaskBuddySpacing.Lg),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(TaskBuddyRadius.Medium)
    val border = BorderStroke(1.dp, colors.borderColor)

    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
            color = colors.containerColor,
            contentColor = colors.contentColor,
            border = border,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
        ) {
            Column(
                modifier = Modifier.padding(contentPadding),
                content = content,
            )
        }
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = colors.containerColor,
            contentColor = colors.contentColor,
            border = border,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
        ) {
            Column(
                modifier = Modifier.padding(contentPadding),
                content = content,
            )
        }
    }
}
