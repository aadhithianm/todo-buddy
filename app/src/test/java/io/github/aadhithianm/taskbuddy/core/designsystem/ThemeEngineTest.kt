package io.github.aadhithianm.taskbuddy.core.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeEngineTest {

    @Test
    fun allPresetsMeetMinimumContrastInLightAndDarkModes() {
        assertTrue(ThemePresets.palettes.size >= 3)

        ThemePresets.palettes.forEach { preset ->
            assertSchemeContrast(
                label = "${preset.id}-light",
                scheme = preset.lightColorScheme,
                extended = preset.lightExtendedColors,
            )
            assertSchemeContrast(
                label = "${preset.id}-dark",
                scheme = preset.darkColorScheme,
                extended = preset.darkExtendedColors,
            )
        }
    }

    @Test
    fun seedGeneratedSchemesMeetMinimumContrastAcrossExtremeSeeds() {
        val extremeSeeds = listOf(
            Color(0xFFFFFF00), // bright yellow
            Color(0xFF001133), // deep navy
            Color(0xFFFF44AA), // bright pink
            Color(0xFFA8E6CF), // pastel mint
            Color(0xFFFFFFFF), // pure white
            Color(0xFF000000), // pure black
        )

        extremeSeeds.forEach { seed ->
            listOf(false, true).forEach { darkTheme ->
                val scheme = ThemeEngine.generateColorSchemeFromSeed(seed, darkTheme)
                val extended = ThemeEngine.generateExtendedColorsFromSeed(seed, darkTheme)
                assertSchemeContrast(
                    label = "seed-${seed.value}-dark=$darkTheme",
                    scheme = scheme,
                    extended = extended,
                )
            }
        }
    }

    @Test
    fun resolveFontFamilyMapsAllBundledFontsAndSystemFallback() {
        assertEquals(FontFamily.SansSerif, ThemePresets.resolveFontFamily(ThemePresets.FONT_SYSTEM))
        assertEquals(FontFamily.SansSerif, ThemePresets.resolveFontFamily("unknown"))

        val bundled = listOf(
            ThemePresets.FONT_NUNITO,
            ThemePresets.FONT_PLUS_JAKARTA,
            ThemePresets.FONT_DM_SANS,
            ThemePresets.FONT_QUICKSAND,
        )
        val resolved = bundled.map(ThemePresets::resolveFontFamily)
        resolved.forEach { family ->
            assertNotEquals(FontFamily.SansSerif, family)
        }
        assertEquals(4, resolved.distinct().size)
    }

    private fun assertSchemeContrast(
        label: String,
        scheme: ColorScheme,
        extended: TaskBuddyColors,
    ) {
        val pairs = listOf(
            "onPrimary/primary" to (scheme.onPrimary to scheme.primary),
            "onPrimaryContainer/primaryContainer" to (scheme.onPrimaryContainer to scheme.primaryContainer),
            "onSecondary/secondary" to (scheme.onSecondary to scheme.secondary),
            "onSecondaryContainer/secondaryContainer" to (scheme.onSecondaryContainer to scheme.secondaryContainer),
            "onBackground/background" to (scheme.onBackground to scheme.background),
            "onSurface/surface" to (scheme.onSurface to scheme.surface),
            "onSurfaceVariant/surfaceVariant" to (scheme.onSurfaceVariant to scheme.surfaceVariant),
            "onError/error" to (scheme.onError to scheme.error),
            "onErrorContainer/errorContainer" to (scheme.onErrorContainer to scheme.errorContainer),
            "onAccent/accent" to (extended.onAccent to extended.accent),
            "onAccentContainer/accentContainer" to (extended.onAccentContainer to extended.accentContainer),
        )

        pairs.forEach { (pairName, colors) ->
            val ratio = ThemeEngine.contrastRatio(colors.first, colors.second)
            assertTrue(
                "$label $pairName contrast $ratio < ${ThemeEngine.MIN_TEXT_CONTRAST_RATIO}",
                ratio >= ThemeEngine.MIN_TEXT_CONTRAST_RATIO,
            )
        }
    }
}
