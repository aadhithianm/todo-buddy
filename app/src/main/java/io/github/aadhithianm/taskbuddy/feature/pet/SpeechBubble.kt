package io.github.aadhithianm.taskbuddy.feature.pet

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddyMotion
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddyRadius
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddySpacing
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddyThemeTokens

private val BubbleBorderWidth = 1.dp
private const val BUBBLE_MAX_LINES = 3
private const val BUBBLE_ENTER_SCALE = 0.94f

@Composable
fun SpeechBubble(
    message: String?,
    petName: String,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = TaskBuddyThemeTokens.reduceMotion
    val enterDuration = if (reduceMotion) TaskBuddyMotion.InstantMs else TaskBuddyMotion.StandardMs
    val exitDuration = if (reduceMotion) TaskBuddyMotion.InstantMs else TaskBuddyMotion.QuickMs

    AnimatedVisibility(
        visible = !message.isNullOrBlank(),
        modifier = modifier,
        enter = fadeIn(
            animationSpec = tween(durationMillis = enterDuration, easing = TaskBuddyMotion.EnterEasing),
        ) + scaleIn(
            initialScale = if (reduceMotion) 1f else BUBBLE_ENTER_SCALE,
            animationSpec = tween(durationMillis = enterDuration, easing = TaskBuddyMotion.EnterEasing),
        ),
        exit = fadeOut(
            animationSpec = tween(durationMillis = exitDuration, easing = TaskBuddyMotion.ExitEasing),
        ) + scaleOut(
            targetScale = if (reduceMotion) 1f else BUBBLE_ENTER_SCALE,
            animationSpec = tween(durationMillis = exitDuration, easing = TaskBuddyMotion.ExitEasing),
        ),
    ) {
        val text = message.orEmpty()
        Surface(
            shape = RoundedCornerShape(
                topStart = TaskBuddyRadius.Large,
                topEnd = TaskBuddyRadius.Large,
                bottomEnd = TaskBuddyRadius.Large,
                bottomStart = TaskBuddyRadius.Small,
            ),
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(BubbleBorderWidth, MaterialTheme.colorScheme.outline),
            modifier = Modifier.semantics(mergeDescendants = true) {
                liveRegion = LiveRegionMode.Polite
                contentDescription = "$petName says: $text"
            },
        ) {
            Column(modifier = Modifier.padding(horizontal = TaskBuddySpacing.Md, vertical = TaskBuddySpacing.Sm)) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = BUBBLE_MAX_LINES,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
