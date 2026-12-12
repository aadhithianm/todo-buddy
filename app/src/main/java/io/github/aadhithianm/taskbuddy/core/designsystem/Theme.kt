package io.github.aadhithianm.taskbuddy.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val LocalWallpaperScrimColor = staticCompositionLocalOf { Color.Transparent }

@Immutable
data class ThemeConfig(
    val seedColor: Long? = null,
    val dynamicColorEnabled: Boolean = true,
    val fontKey: String = ThemePresets.FONT_SYSTEM,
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

    val wallpaperScrimColor: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalWallpaperScrimColor.current
}

@Composable
fun TaskBuddyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    reduceMotion: Boolean = false,
    config: ThemeConfig = ThemeConfig(),
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val effectiveReduceMotion = reduceMotion || isSystemAnimatorDisabled(context)
    val resolved = remember(context, darkTheme, config) {
        ThemeEngine.resolve(
            context = context,
            darkTheme = darkTheme,
            seedColor = config.seedColor,
            dynamicColorEnabled = config.dynamicColorEnabled,
            fontKey = config.fontKey,
        )
    }

    CompositionLocalProvider(
        LocalTaskBuddyColors provides resolved.extendedColors,
        LocalReduceMotion provides effectiveReduceMotion,
        LocalWallpaperScrimColor provides resolved.wallpaperScrimColor,
    ) {
        MaterialTheme(
            colorScheme = resolved.colorScheme,
            shapes = TaskBuddyShapes,
            typography = taskBuddyTypography(resolved.fontFamily),
            content = content,
        )
    }
}
