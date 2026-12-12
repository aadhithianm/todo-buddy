package io.github.aadhithianm.taskbuddy.core.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import io.github.aadhithianm.taskbuddy.R

@Immutable
data class ThemePalettePreset(
    val id: String,
    val name: String,
    val subtitle: String,
    val seedColor: Long,
    val accentColor: Long,
    val lightColorScheme: ColorScheme,
    val darkColorScheme: ColorScheme,
    val lightExtendedColors: TaskBuddyColors,
    val darkExtendedColors: TaskBuddyColors,
)

@Immutable
data class ThemeFontOption(
    val key: String,
    val displayName: String,
    val subtitle: String,
)

object ThemePresets {
    const val PRESET_LAVENDER_ID = "lavender"
    const val PRESET_SAGE_PEACH_ID = "sage_peach"
    const val PRESET_SKY_MINT_ID = "sky_mint"
    const val PRESET_ROSE_HONEY_ID = "rose_honey"

    const val FONT_SYSTEM = "system"
    const val FONT_NUNITO = "nunito"
    const val FONT_PLUS_JAKARTA = "plus_jakarta_sans"
    const val FONT_DM_SANS = "dm_sans"
    const val FONT_QUICKSAND = "quicksand"

    val LavenderLightColorScheme = lightColorScheme(
        primary = Color(0xFF5D4ED6),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFEBE7FF),
        onPrimaryContainer = Color(0xFF21176B),
        secondary = Color(0xFFA85719),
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
        error = Color(0xFFC4314B),
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFFFFE5EA),
        onErrorContainer = Color(0xFF5D1322),
    )

    val LavenderDarkColorScheme = darkColorScheme(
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

    private val SagePeachLightColorScheme = lightColorScheme(
        primary = Color(0xFF2E6F52),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFD7F2E3),
        onPrimaryContainer = Color(0xFF0B3824),
        secondary = Color(0xFFA65432),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFFFE8DD),
        onSecondaryContainer = Color(0xFF4A1E0D),
        background = Color(0xFFF9FBF8),
        onBackground = Color(0xFF1A201C),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF1A201C),
        surfaceVariant = Color(0xFFECF3EE),
        onSurfaceVariant = Color(0xFF47544C),
        outline = Color(0xFFD5E2D9),
        error = Color(0xFFC4314B),
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFFFFE5EA),
        onErrorContainer = Color(0xFF5D1322),
    )

    private val SagePeachDarkColorScheme = darkColorScheme(
        primary = Color(0xFF8FD9B3),
        onPrimary = Color(0xFF0A3823),
        primaryContainer = Color(0xFF1D543B),
        onPrimaryContainer = Color(0xFFD7F2E3),
        secondary = Color(0xFFFFB596),
        onSecondary = Color(0xFF4E210E),
        secondaryContainer = Color(0xFF6D331B),
        onSecondaryContainer = Color(0xFFFFE8DD),
        background = Color(0xFF111613),
        onBackground = Color(0xFFE5ECE7),
        surface = Color(0xFF19201C),
        onSurface = Color(0xFFE5ECE7),
        surfaceVariant = Color(0xFF242E28),
        onSurfaceVariant = Color(0xFFBDCCC2),
        outline = Color(0xFF36443B),
        error = Color(0xFFFF8FA3),
        onError = Color(0xFF5D1322),
        errorContainer = Color(0xFF6E1E2E),
        onErrorContainer = Color(0xFFFFE5EA),
    )

    private val SkyMintLightColorScheme = lightColorScheme(
        primary = Color(0xFF23649E),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFDCEEFF),
        onPrimaryContainer = Color(0xFF0B2F52),
        secondary = Color(0xFF23705B),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFD7F4EA),
        onSecondaryContainer = Color(0xFF09382B),
        background = Color(0xFFF7FAFD),
        onBackground = Color(0xFF171D24),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF171D24),
        surfaceVariant = Color(0xFFEAF1F8),
        onSurfaceVariant = Color(0xFF475463),
        outline = Color(0xFFD3DFEC),
        error = Color(0xFFC4314B),
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFFFFE5EA),
        onErrorContainer = Color(0xFF5D1322),
    )

    private val SkyMintDarkColorScheme = darkColorScheme(
        primary = Color(0xFF94CAFF),
        onPrimary = Color(0xFF0A3156),
        primaryContainer = Color(0xFF194B7A),
        onPrimaryContainer = Color(0xFFDCEEFF),
        secondary = Color(0xFF7FD9BE),
        onSecondary = Color(0xFF07382A),
        secondaryContainer = Color(0xFF175241),
        onSecondaryContainer = Color(0xFFD7F4EA),
        background = Color(0xFF10151B),
        onBackground = Color(0xFFE3EAF2),
        surface = Color(0xFF181F27),
        onSurface = Color(0xFFE3EAF2),
        surfaceVariant = Color(0xFF232C36),
        onSurfaceVariant = Color(0xFFBAC8D6),
        outline = Color(0xFF354250),
        error = Color(0xFFFF8FA3),
        onError = Color(0xFF5D1322),
        errorContainer = Color(0xFF6E1E2E),
        onErrorContainer = Color(0xFFFFE5EA),
    )

    private val RoseHoneyLightColorScheme = lightColorScheme(
        primary = Color(0xFFA83C5C),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFFFE3EB),
        onPrimaryContainer = Color(0xFF4D1024),
        secondary = Color(0xFF8C5D11),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFFFEFD1),
        onSecondaryContainer = Color(0xFF422A04),
        background = Color(0xFFFFF9FA),
        onBackground = Color(0xFF23191D),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF23191D),
        surfaceVariant = Color(0xFFF8ECF0),
        onSurfaceVariant = Color(0xFF5E4A51),
        outline = Color(0xFFEBD6DD),
        error = Color(0xFFC4314B),
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFFFFE5EA),
        onErrorContainer = Color(0xFF5D1322),
    )

    private val RoseHoneyDarkColorScheme = darkColorScheme(
        primary = Color(0xFFFF9BB7),
        onPrimary = Color(0xFF541429),
        primaryContainer = Color(0xFF7A2641),
        onPrimaryContainer = Color(0xFFFFE3EB),
        secondary = Color(0xFFF2C572),
        onSecondary = Color(0xFF422A02),
        secondaryContainer = Color(0xFF5E3F0A),
        onSecondaryContainer = Color(0xFFFFEFD1),
        background = Color(0xFF191215),
        onBackground = Color(0xFFF2E5E9),
        surface = Color(0xFF23191D),
        onSurface = Color(0xFFF2E5E9),
        surfaceVariant = Color(0xFF31242A),
        onSurfaceVariant = Color(0xFFD5BFC6),
        outline = Color(0xFF49373E),
        error = Color(0xFFFF8FA3),
        onError = Color(0xFF5D1322),
        errorContainer = Color(0xFF6E1E2E),
        onErrorContainer = Color(0xFFFFE5EA),
    )

    val palettes: List<ThemePalettePreset> = listOf(
        ThemePalettePreset(
            id = PRESET_LAVENDER_ID,
            name = "Lavender",
            subtitle = "Soft lavender & warm peach",
            seedColor = 0xFF5D4ED6L,
            accentColor = 0xFFF4A261L,
            lightColorScheme = LavenderLightColorScheme,
            darkColorScheme = LavenderDarkColorScheme,
            lightExtendedColors = LightExtendedColors,
            darkExtendedColors = DarkExtendedColors,
        ),
        ThemePalettePreset(
            id = PRESET_SAGE_PEACH_ID,
            name = "Sage & Peach",
            subtitle = "Botanical green & clay peach",
            seedColor = 0xFF2E6F52L,
            accentColor = 0xFFA65432L,
            lightColorScheme = SagePeachLightColorScheme,
            darkColorScheme = SagePeachDarkColorScheme,
            lightExtendedColors = LightExtendedColors.copy(
                accent = Color(0xFFA65432),
                onAccent = Color.White,
                accentContainer = Color(0xFFFFE8DD),
                onAccentContainer = Color(0xFF4A1E0D),
            ),
            darkExtendedColors = DarkExtendedColors.copy(
                accent = Color(0xFFFFB596),
                onAccent = Color(0xFF4E210E),
                accentContainer = Color(0xFF6D331B),
                onAccentContainer = Color(0xFFFFE8DD),
            ),
        ),
        ThemePalettePreset(
            id = PRESET_SKY_MINT_ID,
            name = "Sky & Mint",
            subtitle = "Clear sky blue & seafoam mint",
            seedColor = 0xFF23649EL,
            accentColor = 0xFF23705BL,
            lightColorScheme = SkyMintLightColorScheme,
            darkColorScheme = SkyMintDarkColorScheme,
            lightExtendedColors = LightExtendedColors.copy(
                accent = Color(0xFF23705B),
                onAccent = Color.White,
                accentContainer = Color(0xFFD7F4EA),
                onAccentContainer = Color(0xFF09382B),
            ),
            darkExtendedColors = DarkExtendedColors.copy(
                accent = Color(0xFF7FD9BE),
                onAccent = Color(0xFF07382A),
                accentContainer = Color(0xFF175241),
                onAccentContainer = Color(0xFFD7F4EA),
            ),
        ),
        ThemePalettePreset(
            id = PRESET_ROSE_HONEY_ID,
            name = "Rose & Honey",
            subtitle = "Dusty berry rose & warm honey",
            seedColor = 0xFFA83C5CL,
            accentColor = 0xFF8C5D11L,
            lightColorScheme = RoseHoneyLightColorScheme,
            darkColorScheme = RoseHoneyDarkColorScheme,
            lightExtendedColors = LightExtendedColors.copy(
                accent = Color(0xFF8C5D11),
                onAccent = Color.White,
                accentContainer = Color(0xFFFFEFD1),
                onAccentContainer = Color(0xFF422A04),
            ),
            darkExtendedColors = DarkExtendedColors.copy(
                accent = Color(0xFFF2C572),
                onAccent = Color(0xFF422A02),
                accentContainer = Color(0xFF5E3F0A),
                onAccentContainer = Color(0xFFFFEFD1),
            ),
        ),
    )

    val fonts: List<ThemeFontOption> = listOf(
        ThemeFontOption(
            key = FONT_SYSTEM,
            displayName = "System Default",
            subtitle = "Clean device sans-serif",
        ),
        ThemeFontOption(
            key = FONT_NUNITO,
            displayName = "Nunito",
            subtitle = "Soft, rounded, friendly",
        ),
        ThemeFontOption(
            key = FONT_PLUS_JAKARTA,
            displayName = "Plus Jakarta Sans",
            subtitle = "Crisp modern geometric",
        ),
        ThemeFontOption(
            key = FONT_DM_SANS,
            displayName = "DM Sans",
            subtitle = "Calm, readable, minimal",
        ),
        ThemeFontOption(
            key = FONT_QUICKSAND,
            displayName = "Quicksand",
            subtitle = "Airy, playful, rounded",
        ),
    )

    fun findPresetBySeed(seedColor: Long?): ThemePalettePreset? =
        seedColor?.let { target -> palettes.firstOrNull { it.seedColor == target } }

    fun resolveFontFamily(fontKey: String): FontFamily = when (fontKey) {
        FONT_NUNITO -> variableFontFamily(R.font.nunito_variable)
        FONT_PLUS_JAKARTA -> variableFontFamily(R.font.plus_jakarta_sans_variable)
        FONT_DM_SANS -> variableFontFamily(R.font.dm_sans_variable)
        FONT_QUICKSAND -> variableFontFamily(R.font.quicksand_variable)
        else -> FontFamily.SansSerif
    }

    @OptIn(ExperimentalTextApi::class)
    private fun variableFontFamily(resId: Int): FontFamily = FontFamily(
        Font(
            resId = resId,
            weight = FontWeight.Normal,
            variationSettings = FontVariation.Settings(FontVariation.weight(WEIGHT_REGULAR)),
        ),
        Font(
            resId = resId,
            weight = FontWeight.Medium,
            variationSettings = FontVariation.Settings(FontVariation.weight(WEIGHT_MEDIUM)),
        ),
        Font(
            resId = resId,
            weight = FontWeight.SemiBold,
            variationSettings = FontVariation.Settings(FontVariation.weight(WEIGHT_SEMI_BOLD)),
        ),
        Font(
            resId = resId,
            weight = FontWeight.Bold,
            variationSettings = FontVariation.Settings(FontVariation.weight(WEIGHT_BOLD)),
        ),
    )

    private const val WEIGHT_REGULAR = 400
    private const val WEIGHT_MEDIUM = 500
    private const val WEIGHT_SEMI_BOLD = 600
    private const val WEIGHT_BOLD = 700
}
