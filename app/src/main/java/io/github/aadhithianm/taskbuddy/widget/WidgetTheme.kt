package io.github.aadhithianm.taskbuddy.widget

import android.content.Context
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.glance.GlanceTheme
import androidx.glance.material3.ColorProviders
import io.github.aadhithianm.taskbuddy.core.designsystem.ThemeEngine
import io.github.aadhithianm.taskbuddy.data.repository.DarkModePreference
import io.github.aadhithianm.taskbuddy.data.repository.UserPreferences

data class WidgetColorSchemes(
    val light: ColorScheme,
    val dark: ColorScheme,
    val isDynamicColorActive: Boolean,
)

object WidgetTheme {
    fun resolveColorSchemes(
        context: Context,
        prefs: UserPreferences,
    ): WidgetColorSchemes {
        val lightResolved = ThemeEngine.resolve(
            context = context,
            darkTheme = false,
            seedColor = prefs.themeSeedColor,
            dynamicColorEnabled = prefs.dynamicColorEnabled,
            fontKey = prefs.fontKey,
        )
        val darkResolved = ThemeEngine.resolve(
            context = context,
            darkTheme = true,
            seedColor = prefs.themeSeedColor,
            dynamicColorEnabled = prefs.dynamicColorEnabled,
            fontKey = prefs.fontKey,
        )

        return when (prefs.darkMode) {
            DarkModePreference.LIGHT -> WidgetColorSchemes(
                light = lightResolved.colorScheme,
                dark = lightResolved.colorScheme,
                isDynamicColorActive = lightResolved.isDynamicColorActive,
            )
            DarkModePreference.DARK -> WidgetColorSchemes(
                light = darkResolved.colorScheme,
                dark = darkResolved.colorScheme,
                isDynamicColorActive = darkResolved.isDynamicColorActive,
            )
            DarkModePreference.SYSTEM -> WidgetColorSchemes(
                light = lightResolved.colorScheme,
                dark = darkResolved.colorScheme,
                isDynamicColorActive = lightResolved.isDynamicColorActive || darkResolved.isDynamicColorActive,
            )
        }
    }

    fun toColorProviders(schemes: WidgetColorSchemes): androidx.glance.color.ColorProviders =
        ColorProviders(
            light = schemes.light,
            dark = schemes.dark,
        )
}

@Composable
fun TaskBuddyGlanceTheme(
    colorSchemes: WidgetColorSchemes,
    content: @Composable () -> Unit,
) {
    GlanceTheme(
        colors = WidgetTheme.toColorProviders(colorSchemes),
        content = content,
    )
}
