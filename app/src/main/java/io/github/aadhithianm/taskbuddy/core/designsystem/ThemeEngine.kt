package io.github.aadhithianm.taskbuddy.core.designsystem

import android.content.Context
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

@Immutable
data class ResolvedTheme(
    val colorScheme: ColorScheme,
    val extendedColors: TaskBuddyColors,
    val fontFamily: FontFamily,
    val wallpaperScrimColor: Color,
    val isDynamicColorActive: Boolean,
)

object ThemeEngine {
    const val MIN_TEXT_CONTRAST_RATIO = 4.5
    private const val LIGHT_SCRIM_ALPHA = 0.84f
    private const val DARK_SCRIM_ALPHA = 0.80f
    private const val LUMINANCE_MIDPOINT = 0.5
    private const val CONTRAST_OFFSET = 0.05
    private const val HUE_DEGREES = 360f
    private const val SECONDARY_HUE_SHIFT = 35f
    private const val LIGHT_PRIMARY_LIGHTNESS = 0.38f
    private const val DARK_PRIMARY_LIGHTNESS = 0.78f
    private const val DARK_ON_PRIMARY_LIGHTNESS = 0.16f
    private const val LIGHT_ON_PRIMARY_CONTAINER_LIGHTNESS = 0.16f
    private const val DARK_PRIMARY_CONTAINER_LIGHTNESS = 0.26f
    private const val LIGHT_CONTAINER_LIGHTNESS = 0.92f
    private const val DARK_CONTAINER_TEXT_LIGHTNESS = 0.92f
    private const val LIGHT_BG_LIGHTNESS = 0.985f
    private const val DARK_BG_LIGHTNESS = 0.08f
    private const val DARK_SURFACE_LIGHTNESS = 0.115f
    private const val LIGHT_SURFACE_VARIANT_LIGHTNESS = 0.94f
    private const val DARK_SURFACE_VARIANT_LIGHTNESS = 0.17f
    private const val LIGHT_ON_SURFACE_VARIANT_SAT = 0.18f
    private const val LIGHT_ON_SURFACE_VARIANT_LIGHTNESS = 0.34f
    private const val DARK_ON_SURFACE_VARIANT_SAT = 0.16f
    private const val DARK_ON_SURFACE_VARIANT_LIGHTNESS = 0.78f
    private const val LIGHT_OUTLINE_LIGHTNESS = 0.84f
    private const val DARK_OUTLINE_LIGHTNESS = 0.28f
    private const val SEED_MIN_SATURATION = 0.20f
    private const val ACCENT_MIN_SATURATION = 0.25f
    private const val SEED_SATURATION_CAP = 0.68f
    private const val DARK_CONTAINER_SAT_FACTOR = 0.75f
    private const val LIGHT_CONTAINER_SAT_FACTOR = 0.85f
    private const val DARK_CONTAINER_TEXT_SAT_FACTOR = 0.6f
    private const val ACCENT_CONTAINER_SAT_FACTOR = 0.8f
    private const val BG_SATURATION = 0.25f
    private const val SURFACE_VARIANT_SATURATION = 0.28f
    private const val OUTLINE_SATURATION = 0.22f
    private const val MAX_HSL_ADJUST_STEPS = 24
    private const val HSL_STEP = 0.04f
    private val DarkErrorColor = Color(0xFFFF8FA3)
    private val DarkErrorContainerColor = Color(0xFF6E1E2E)
    private val DarkDefaultTextColor = Color(0xFFECEAEF)
    private val DarkOnErrorColor = Color(0xFF5D1322)
    private val DarkOnErrorContainerColor = Color(0xFFFFE5EA)
    private val LightErrorColor = Color(0xFFC4314B)
    private val LightErrorContainerColor = Color(0xFFFFE5EA)
    private val LightDefaultTextColor = Color(0xFF1C1B20)
    private val LightOnErrorContainerColor = Color(0xFF5D1322)
    private val DarkAccentTextColor = Color(0xFF1D1B20)
    private val DarkAccentContainerTextColor = Color(0xFFF4EFF4)
    private val LightAccentContainerTextColor = Color(0xFF1D1B20)

    fun resolve(
        context: Context,
        darkTheme: Boolean,
        seedColor: Long?,
        dynamicColorEnabled: Boolean,
        fontKey: String,
    ): ResolvedTheme {
        val fontFamily = ThemePresets.resolveFontFamily(fontKey)
        val canUseDynamic = dynamicColorEnabled &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            seedColor == null

        val (colorScheme, extendedColors) = resolvePalette(
            context = context,
            darkTheme = darkTheme,
            seedColor = seedColor,
            canUseDynamic = canUseDynamic,
        )

        val scrimAlpha = if (darkTheme) DARK_SCRIM_ALPHA else LIGHT_SCRIM_ALPHA
        return ResolvedTheme(
            colorScheme = colorScheme,
            extendedColors = extendedColors,
            fontFamily = fontFamily,
            wallpaperScrimColor = colorScheme.background.copy(alpha = scrimAlpha),
            isDynamicColorActive = canUseDynamic,
        )
    }

    private fun resolvePalette(
        context: Context,
        darkTheme: Boolean,
        seedColor: Long?,
        canUseDynamic: Boolean,
    ): Pair<ColorScheme, TaskBuddyColors> {
        if (canUseDynamic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return resolveDynamicPalette(context = context, darkTheme = darkTheme)
        }
        val preset = ThemePresets.findPresetBySeed(seedColor)
        return when {
            preset != null -> {
                val scheme = if (darkTheme) preset.darkColorScheme else preset.lightColorScheme
                val extended = if (darkTheme) preset.darkExtendedColors else preset.lightExtendedColors
                scheme to extended
            }
            seedColor != null -> {
                val seed = Color(seedColor.toInt())
                generateColorSchemeFromSeed(seed, darkTheme) to generateExtendedColorsFromSeed(seed, darkTheme)
            }
            else -> {
                val defaultPreset = ThemePresets.palettes.first()
                val scheme = if (darkTheme) defaultPreset.darkColorScheme else defaultPreset.lightColorScheme
                val extended = if (darkTheme) {
                    defaultPreset.darkExtendedColors
                } else {
                    defaultPreset.lightExtendedColors
                }
                scheme to extended
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private fun resolveDynamicPalette(
        context: Context,
        darkTheme: Boolean,
    ): Pair<ColorScheme, TaskBuddyColors> {
        val scheme = if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        val extended = if (darkTheme) DarkExtendedColors else LightExtendedColors
        return scheme to extended
    }

    fun generateColorSchemeFromSeed(seed: Color, darkTheme: Boolean): ColorScheme {
        val hsl = colorToHsl(seed)
        val hue = hsl[0]
        val sat = hsl[1].coerceIn(SEED_MIN_SATURATION, SEED_SATURATION_CAP)
        val secondaryHue = (hue + SECONDARY_HUE_SHIFT) % HUE_DEGREES

        return if (darkTheme) {
            generateDarkSchemeFromSeed(hue = hue, sat = sat, secondaryHue = secondaryHue)
        } else {
            generateLightSchemeFromSeed(hue = hue, sat = sat, secondaryHue = secondaryHue)
        }
    }

    private fun generateDarkSchemeFromSeed(
        hue: Float,
        sat: Float,
        secondaryHue: Float,
    ): ColorScheme {
        val background = hslColor(hue, min(sat, BG_SATURATION), DARK_BG_LIGHTNESS)
        val surface = hslColor(hue, min(sat, BG_SATURATION), DARK_SURFACE_LIGHTNESS)
        val surfaceVariant = hslColor(hue, min(sat, SURFACE_VARIANT_SATURATION), DARK_SURFACE_VARIANT_LIGHTNESS)
        val primary = ensureContrast(hslColor(hue, sat, DARK_PRIMARY_LIGHTNESS), surface, MIN_TEXT_CONTRAST_RATIO)
        val primaryContainer = hslColor(hue, sat * DARK_CONTAINER_SAT_FACTOR, DARK_PRIMARY_CONTAINER_LIGHTNESS)
        val secondary = ensureContrast(
            hslColor(secondaryHue, sat, DARK_PRIMARY_LIGHTNESS),
            surface,
            MIN_TEXT_CONTRAST_RATIO,
        )
        val secondaryContainer = hslColor(
            secondaryHue,
            sat * DARK_CONTAINER_SAT_FACTOR,
            DARK_PRIMARY_CONTAINER_LIGHTNESS,
        )
        val error = DarkErrorColor
        val errorContainer = DarkErrorContainerColor
        val defaultText = DarkDefaultTextColor

        return darkColorScheme(
            primary = primary,
            onPrimary = ensureContrast(hslColor(hue, sat, DARK_ON_PRIMARY_LIGHTNESS), primary, MIN_TEXT_CONTRAST_RATIO),
            primaryContainer = primaryContainer,
            onPrimaryContainer = ensureContrast(
                hslColor(hue, sat * DARK_CONTAINER_TEXT_SAT_FACTOR, DARK_CONTAINER_TEXT_LIGHTNESS),
                primaryContainer,
                MIN_TEXT_CONTRAST_RATIO,
            ),
            secondary = secondary,
            onSecondary = ensureContrast(
                hslColor(secondaryHue, sat, DARK_ON_PRIMARY_LIGHTNESS),
                secondary,
                MIN_TEXT_CONTRAST_RATIO,
            ),
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = ensureContrast(
                hslColor(secondaryHue, sat * DARK_CONTAINER_TEXT_SAT_FACTOR, DARK_CONTAINER_TEXT_LIGHTNESS),
                secondaryContainer,
                MIN_TEXT_CONTRAST_RATIO,
            ),
            background = background,
            onBackground = ensureContrast(defaultText, background, MIN_TEXT_CONTRAST_RATIO),
            surface = surface,
            onSurface = ensureContrast(defaultText, surface, MIN_TEXT_CONTRAST_RATIO),
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = ensureContrast(
                hslColor(hue, DARK_ON_SURFACE_VARIANT_SAT, DARK_ON_SURFACE_VARIANT_LIGHTNESS),
                surfaceVariant,
                MIN_TEXT_CONTRAST_RATIO,
            ),
            outline = hslColor(hue, min(sat, OUTLINE_SATURATION), DARK_OUTLINE_LIGHTNESS),
            error = error,
            onError = ensureContrast(DarkOnErrorColor, error, MIN_TEXT_CONTRAST_RATIO),
            errorContainer = errorContainer,
            onErrorContainer = ensureContrast(DarkOnErrorContainerColor, errorContainer, MIN_TEXT_CONTRAST_RATIO),
        )
    }

    private fun generateLightSchemeFromSeed(
        hue: Float,
        sat: Float,
        secondaryHue: Float,
    ): ColorScheme {
        val background = hslColor(hue, min(sat, BG_SATURATION), LIGHT_BG_LIGHTNESS)
        val surface = Color.White
        val surfaceVariant = hslColor(hue, min(sat, SURFACE_VARIANT_SATURATION), LIGHT_SURFACE_VARIANT_LIGHTNESS)
        val primary = ensureContrast(hslColor(hue, sat, LIGHT_PRIMARY_LIGHTNESS), surface, MIN_TEXT_CONTRAST_RATIO)
        val primaryContainer = hslColor(hue, sat * LIGHT_CONTAINER_SAT_FACTOR, LIGHT_CONTAINER_LIGHTNESS)
        val secondary = ensureContrast(
            hslColor(secondaryHue, sat, LIGHT_PRIMARY_LIGHTNESS),
            surface,
            MIN_TEXT_CONTRAST_RATIO,
        )
        val secondaryContainer = hslColor(secondaryHue, sat * LIGHT_CONTAINER_SAT_FACTOR, LIGHT_CONTAINER_LIGHTNESS)
        val error = LightErrorColor
        val errorContainer = LightErrorContainerColor
        val defaultText = LightDefaultTextColor

        return lightColorScheme(
            primary = primary,
            onPrimary = ensureContrast(Color.White, primary, MIN_TEXT_CONTRAST_RATIO),
            primaryContainer = primaryContainer,
            onPrimaryContainer = ensureContrast(
                hslColor(hue, sat, LIGHT_ON_PRIMARY_CONTAINER_LIGHTNESS),
                primaryContainer,
                MIN_TEXT_CONTRAST_RATIO,
            ),
            secondary = secondary,
            onSecondary = ensureContrast(Color.White, secondary, MIN_TEXT_CONTRAST_RATIO),
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = ensureContrast(
                hslColor(secondaryHue, sat, LIGHT_ON_PRIMARY_CONTAINER_LIGHTNESS),
                secondaryContainer,
                MIN_TEXT_CONTRAST_RATIO,
            ),
            background = background,
            onBackground = ensureContrast(defaultText, background, MIN_TEXT_CONTRAST_RATIO),
            surface = surface,
            onSurface = ensureContrast(defaultText, surface, MIN_TEXT_CONTRAST_RATIO),
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = ensureContrast(
                hslColor(hue, LIGHT_ON_SURFACE_VARIANT_SAT, LIGHT_ON_SURFACE_VARIANT_LIGHTNESS),
                surfaceVariant,
                MIN_TEXT_CONTRAST_RATIO,
            ),
            outline = hslColor(hue, min(sat, OUTLINE_SATURATION), LIGHT_OUTLINE_LIGHTNESS),
            error = error,
            onError = Color.White,
            errorContainer = errorContainer,
            onErrorContainer = ensureContrast(LightOnErrorContainerColor, errorContainer, MIN_TEXT_CONTRAST_RATIO),
        )
    }

    fun generateExtendedColorsFromSeed(seed: Color, darkTheme: Boolean): TaskBuddyColors {
        val hsl = colorToHsl(seed)
        val accentHue = (hsl[0] + SECONDARY_HUE_SHIFT) % HUE_DEGREES
        val sat = hsl[1].coerceIn(ACCENT_MIN_SATURATION, SEED_SATURATION_CAP)
        val base = if (darkTheme) DarkExtendedColors else LightExtendedColors
        val accentContainer = hslColor(
            accentHue,
            sat * ACCENT_CONTAINER_SAT_FACTOR,
            if (darkTheme) DARK_PRIMARY_CONTAINER_LIGHTNESS else LIGHT_CONTAINER_LIGHTNESS,
        )
        val accent = hslColor(
            accentHue,
            sat,
            if (darkTheme) DARK_PRIMARY_LIGHTNESS else LIGHT_PRIMARY_LIGHTNESS,
        )
        val onAccent = ensureContrast(
            if (darkTheme) DarkAccentTextColor else Color.White,
            accent,
            MIN_TEXT_CONTRAST_RATIO,
        )
        val onAccentContainer = ensureContrast(
            if (darkTheme) DarkAccentContainerTextColor else LightAccentContainerTextColor,
            accentContainer,
            MIN_TEXT_CONTRAST_RATIO,
        )
        return base.copy(
            accent = accent,
            onAccent = onAccent,
            accentContainer = accentContainer,
            onAccentContainer = onAccentContainer,
        )
    }

    fun contrastRatio(foreground: Color, background: Color): Double {
        val lumA = relativeLuminance(foreground)
        val lumB = relativeLuminance(background)
        val lighter = max(lumA, lumB)
        val darker = min(lumA, lumB)
        return (lighter + CONTRAST_OFFSET) / (darker + CONTRAST_OFFSET)
    }

    fun ensureContrast(
        foreground: Color,
        background: Color,
        minRatio: Double = MIN_TEXT_CONTRAST_RATIO,
    ): Color {
        if (contrastRatio(foreground, background) >= minRatio) return foreground

        val hsl = colorToHsl(foreground)
        val moveLighter = relativeLuminance(background) < LUMINANCE_MIDPOINT

        var candidate = foreground
        for (step in 1..MAX_HSL_ADJUST_STEPS) {
            val nextL = if (moveLighter) {
                (hsl[2] + step * HSL_STEP).coerceAtMost(1f)
            } else {
                (hsl[2] - step * HSL_STEP).coerceAtLeast(0f)
            }
            candidate = hslColor(hsl[0], hsl[1], nextL)
            if (contrastRatio(candidate, background) >= minRatio) {
                break
            }
        }
        val bestExtreme = if (contrastRatio(Color.White, background) >= contrastRatio(Color.Black, background)) {
            Color.White
        } else {
            Color.Black
        }
        return if (contrastRatio(candidate, background) >= minRatio) {
            candidate
        } else {
            bestExtreme
        }
    }
}

private const val SRGB_THRESHOLD = 0.03928
private const val SRGB_LINEAR_DIVISOR = 12.92
private const val SRGB_OFFSET = 0.055
private const val SRGB_SCALE = 1.055
private const val SRGB_EXPONENT = 2.4
private const val LUMINANCE_R_COEFF = 0.2126
private const val LUMINANCE_G_COEFF = 0.7152
private const val LUMINANCE_B_COEFF = 0.0722
private const val HUE_CIRCLE_DEGREES = 360f
private const val HUE_SECTOR_DEGREES = 60f
private const val HUE_SECTORS = 6f
private const val GREEN_SECTOR_OFFSET = 2f
private const val BLUE_SECTOR_OFFSET = 4f
private const val HUE_SECTOR_1 = 60f
private const val HUE_SECTOR_2 = 120f
private const val HUE_SECTOR_3 = 180f
private const val HUE_SECTOR_4 = 240f
private const val HUE_SECTOR_5 = 300f

private fun relativeLuminance(color: Color): Double {
    fun linearize(channel: Float): Double {
        val c = channel.toDouble()
        return if (c <= SRGB_THRESHOLD) {
            c / SRGB_LINEAR_DIVISOR
        } else {
            ((c + SRGB_OFFSET) / SRGB_SCALE).pow(SRGB_EXPONENT)
        }
    }
    return LUMINANCE_R_COEFF * linearize(color.red) +
        LUMINANCE_G_COEFF * linearize(color.green) +
        LUMINANCE_B_COEFF * linearize(color.blue)
}

private fun colorToHsl(color: Color): FloatArray {
    val r = color.red
    val g = color.green
    val b = color.blue
    val maxChannel = max(r, max(g, b))
    val minChannel = min(r, min(g, b))
    val delta = maxChannel - minChannel
    val lightness = (maxChannel + minChannel) / 2f
    val hue = when {
        delta == 0f -> 0f
        maxChannel == r -> HUE_SECTOR_DEGREES * (((g - b) / delta) % HUE_SECTORS)
        maxChannel == g -> HUE_SECTOR_DEGREES * (((b - r) / delta) + GREEN_SECTOR_OFFSET)
        else -> HUE_SECTOR_DEGREES * (((r - g) / delta) + BLUE_SECTOR_OFFSET)
    }.let { if (it < 0f) it + HUE_CIRCLE_DEGREES else it }
    val saturation = if (delta == 0f) {
        0f
    } else {
        delta / (1f - abs(2f * lightness - 1f))
    }
    return floatArrayOf(hue, saturation.coerceIn(0f, 1f), lightness.coerceIn(0f, 1f))
}

private fun hslColor(hue: Float, saturation: Float, lightness: Float): Color {
    val c = (1f - abs(2f * lightness - 1f)) * saturation
    val x = c * (1f - abs(((hue / HUE_SECTOR_DEGREES) % 2f) - 1f))
    val m = lightness - c / 2f
    val (r1, g1, b1) = when {
        hue < HUE_SECTOR_1 -> Triple(c, x, 0f)
        hue < HUE_SECTOR_2 -> Triple(x, c, 0f)
        hue < HUE_SECTOR_3 -> Triple(0f, c, x)
        hue < HUE_SECTOR_4 -> Triple(0f, x, c)
        hue < HUE_SECTOR_5 -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    return Color(
        red = (r1 + m).coerceIn(0f, 1f),
        green = (g1 + m).coerceIn(0f, 1f),
        blue = (b1 + m).coerceIn(0f, 1f),
    )
}
