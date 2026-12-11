package io.github.aadhithianm.taskbuddy.core.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class TaskBuddyColors(
    val accent: Color,
    val onAccent: Color,
    val accentContainer: Color,
    val onAccentContainer: Color,
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val onWarning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val priorityHigh: Color,
    val priorityHighContainer: Color,
    val onPriorityHighContainer: Color,
    val priorityMedium: Color,
    val priorityMediumContainer: Color,
    val onPriorityMediumContainer: Color,
    val priorityLow: Color,
    val priorityLowContainer: Color,
    val onPriorityLowContainer: Color,
    val categoryPalette: List<Color>,
)

val LightExtendedColors = TaskBuddyColors(
    accent = Color(0xFFF4A261),
    onAccent = Color(0xFFFFFFFF),
    accentContainer = Color(0xFFFFEDE0),
    onAccentContainer = Color(0xFF4D2705),
    success = Color(0xFF2D8A62),
    onSuccess = Color(0xFFFFFFFF),
    successContainer = Color(0xFFD9F3E6),
    onSuccessContainer = Color(0xFF0E3B28),
    warning = Color(0xFFD9822B),
    onWarning = Color(0xFFFFFFFF),
    warningContainer = Color(0xFFFFF0DB),
    onWarningContainer = Color(0xFF4B2B06),
    priorityHigh = Color(0xFFD6455D),
    priorityHighContainer = Color(0xFFFFE5EA),
    onPriorityHighContainer = Color(0xFF5D1322),
    priorityMedium = Color(0xFF6B5CE7),
    priorityMediumContainer = Color(0xFFEBE7FF),
    onPriorityMediumContainer = Color(0xFF21176B),
    priorityLow = Color(0xFF4F7CAC),
    priorityLowContainer = Color(0xFFE4EFFA),
    onPriorityLowContainer = Color(0xFF163352),
    categoryPalette = listOf(
        Color(0xFF6B5CE7), // Soft lavender
        Color(0xFFF4A261), // Warm peach
        Color(0xFF4EA8DE), // Sky blue
        Color(0xFF52B788), // Mint sage
        Color(0xFFE76F8A), // Berry rose
        Color(0xFFF2C14E), // Honey gold
        Color(0xFF9B72CF), // Lilac plum
        Color(0xFF5C9EAD), // Seafoam teal
    ),
)

val DarkExtendedColors = TaskBuddyColors(
    accent = Color(0xFFFFB77D),
    onAccent = Color(0xFF4A2800),
    accentContainer = Color(0xFF64390E),
    onAccentContainer = Color(0xFFFFEDE0),
    success = Color(0xFF7AD6AC),
    onSuccess = Color(0xFF083823),
    successContainer = Color(0xFF195239),
    onSuccessContainer = Color(0xFFD9F3E6),
    warning = Color(0xFFFFC178),
    onWarning = Color(0xFF472800),
    warningContainer = Color(0xFF633B08),
    onWarningContainer = Color(0xFFFFF0DB),
    priorityHigh = Color(0xFFFF8FA3),
    priorityHighContainer = Color(0xFF6E1E2E),
    onPriorityHighContainer = Color(0xFFFFE5EA),
    priorityMedium = Color(0xFFC5BCFF),
    priorityMediumContainer = Color(0xFF453A9F),
    onPriorityMediumContainer = Color(0xFFEBE7FF),
    priorityLow = Color(0xFF98C1EB),
    priorityLowContainer = Color(0xFF21466B),
    onPriorityLowContainer = Color(0xFFE4EFFA),
    categoryPalette = listOf(
        Color(0xFFA79BFF),
        Color(0xFFFFB77D),
        Color(0xFF7CC4F0),
        Color(0xFF7AD6AC),
        Color(0xFFFF9BB2),
        Color(0xFFF8D477),
        Color(0xFFC1A3EA),
        Color(0xFF83C5D4),
    ),
)

val LocalTaskBuddyColors = staticCompositionLocalOf { LightExtendedColors }
