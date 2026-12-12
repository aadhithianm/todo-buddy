package io.github.aadhithianm.taskbuddy.feature.settings

import androidx.compose.runtime.Immutable

@Immutable
internal data class SettingsNavCallbacks(
    val onOpenThemes: () -> Unit,
    val onOpenRewards: () -> Unit,
    val onOpenStats: () -> Unit,
)
