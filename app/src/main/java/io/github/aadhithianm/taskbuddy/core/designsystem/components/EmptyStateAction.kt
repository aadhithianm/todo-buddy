package io.github.aadhithianm.taskbuddy.core.designsystem.components

import androidx.compose.runtime.Immutable

@Immutable
data class EmptyStateAction(
    val label: String,
    val onClick: () -> Unit,
)
