package io.github.aadhithianm.taskbuddy.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF6B5CE7),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFEBE7FF),
    onPrimaryContainer = Color(0xFF21176B),
    secondary = Color(0xFFF4A261),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFEDE0),
    onSecondaryContainer = Color(0xFF4D2705),
    background = Color(0xFFFBF9FF),
    onBackground = Color(0xFF1D1B24),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1D1B24),
    surfaceVariant = Color(0xFFF2EEFA),
    onSurfaceVariant = Color(0xFF544F63),
    outline = Color(0xFFE0DAEE),
    error = Color(0xFFD6455D),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFE5EA),
    onErrorContainer = Color(0xFF5D1322),
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFC5BCFF),
    onPrimary = Color(0xFF2D2280),
    primaryContainer = Color(0xFF453A9F),
    onPrimaryContainer = Color(0xFFEBE7FF),
    secondary = Color(0xFFFFB77D),
    onSecondary = Color(0xFF4A2800),
    secondaryContainer = Color(0xFF64390E),
    onSecondaryContainer = Color(0xFFFFEDE0),
    background = Color(0xFF14121A),
    onBackground = Color(0xFFEAE6F2),
    surface = Color(0xFF1D1A26),
    onSurface = Color(0xFFEAE6F2),
    surfaceVariant = Color(0xFF2A2636),
    onSurfaceVariant = Color(0xFFC9C2D8),
    outline = Color(0xFF3E394D),
    error = Color(0xFFFF8FA3),
    onError = Color(0xFF5D1322),
    errorContainer = Color(0xFF6E1E2E),
    onErrorContainer = Color(0xFFFFE5EA),
)

object TaskBuddyThemeTokens {
    val colors: TaskBuddyColors
        @Composable
        @ReadOnlyComposable
        get() = LocalTaskBuddyColors.current

    val reduceMotion: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalReduceMotion.current
}

@Composable
fun TaskBuddyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    reduceMotion: Boolean = false,
    fontFamily: FontFamily = FontFamily.SansSerif,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val effectiveReduceMotion = reduceMotion || isSystemAnimatorDisabled(context)
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    CompositionLocalProvider(
        LocalTaskBuddyColors provides extendedColors,
        LocalReduceMotion provides effectiveReduceMotion,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            shapes = TaskBuddyShapes,
            typography = taskBuddyTypography(fontFamily),
            content = content,
        )
    }
}
