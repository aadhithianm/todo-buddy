package io.github.aadhithianm.taskbuddy.feature.themes

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.aadhithianm.taskbuddy.R
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddyRadius
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddySpacing
import io.github.aadhithianm.taskbuddy.core.designsystem.ThemeFontOption
import io.github.aadhithianm.taskbuddy.core.designsystem.ThemePalettePreset
import io.github.aadhithianm.taskbuddy.core.designsystem.ThemePresets

private val SelectedBorderWidth = 2.dp
private val DefaultBorderWidth = 1.dp
private val SwatchSize = 24.dp
private val WallpaperPreviewShortHeight = 140.dp
private val WallpaperPreviewTallHeight = 188.dp
private val ActiveWallpaperPreviewHeight = 180.dp
private val ColourCardShortHeight = 136.dp
private val ColourCardTallHeight = 168.dp
private val FontCardShortHeight = 140.dp
private val FontCardTallHeight = 172.dp
private const val PREVIEW_BADGE_ALPHA = 0.88f
private const val SUBTITLE_MUTED_ALPHA = 0.8f

@Composable
internal fun WallpaperTabGrid(
    uiState: ThemeUiState,
    actions: ThemeActions,
) {
    val context = LocalContext.current
    val wallpaperStorage = remember(context) { WallpaperStorage(context) }
    var activeBitmap by remember { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(uiState.wallpaperPath) {
        activeBitmap = uiState.wallpaperPath?.let { path ->
            wallpaperStorage.loadWallpaperBitmap(path)
        }
    }

    LazyVerticalStaggeredGrid(
        columns = StaggeredGridCells.Fixed(2),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(TaskBuddySpacing.Lg),
        horizontalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Md),
        verticalItemSpacing = TaskBuddySpacing.Md,
    ) {
        item(span = StaggeredGridItemSpan.FullLine, key = "wallpaper_actions") {
            WallpaperActionsHeader(uiState = uiState, actions = actions)
        }
        val bitmap = activeBitmap
        if (bitmap != null) {
            item(span = StaggeredGridItemSpan.FullLine, key = "active_wallpaper_preview") {
                ActiveWallpaperPreviewCard(bitmap = bitmap)
            }
        }
        item(span = StaggeredGridItemSpan.FullLine, key = "wallpaper_moods_heading") {
            Text(
                text = stringResource(R.string.themes_wallpaper_presets_heading),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
        }
        itemsIndexed(
            items = ThemePresets.palettes,
            key = { _, preset -> "mood_${preset.id}" },
        ) { index, preset ->
            val isSelected = uiState.wallpaperPath == null && uiState.selectedSeedColor == preset.seedColor
            MoodPresetCard(
                preset = preset,
                isTall = index % 2 == 0,
                isSelected = isSelected,
                onClick = {
                    actions.onClearWallpaper()
                    actions.onSelectPreset(preset)
                },
            )
        }
    }
}

@Composable
private fun WallpaperActionsHeader(
    uiState: ThemeUiState,
    actions: ThemeActions,
) {
    Column(verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Sm)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Sm),
        ) {
            Button(
                onClick = actions.onPickWallpaper,
                modifier = Modifier
                    .weight(1f)
                    .sizeIn(minHeight = TaskBuddySpacing.TouchTargetMin),
            ) {
                Text(text = stringResource(R.string.themes_pick_wallpaper), maxLines = 1)
            }
            if (uiState.wallpaperPath != null) {
                OutlinedButton(
                    onClick = actions.onClearWallpaper,
                    modifier = Modifier.sizeIn(minHeight = TaskBuddySpacing.TouchTargetMin),
                ) {
                    Text(text = stringResource(R.string.themes_clear_wallpaper), maxLines = 1)
                }
            }
        }
        if (uiState.isImportingWallpaper) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            Text(
                text = stringResource(R.string.themes_wallpaper_importing),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (uiState.wallpaperImportFailed) {
            Text(
                text = stringResource(R.string.themes_wallpaper_error),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun MoodPresetCard(
    preset: ThemePalettePreset,
    isTall: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val cardHeight = if (isTall) WallpaperPreviewTallHeight else WallpaperPreviewShortHeight
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(TaskBuddyRadius.Medium),
        color = preset.lightColorScheme.primaryContainer,
        border = BorderStroke(
            width = if (isSelected) SelectedBorderWidth else DefaultBorderWidth,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(cardHeight)
            .semantics(mergeDescendants = true) { selected = isSelected },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(TaskBuddySpacing.Md),
        ) {
            Row(
                modifier = Modifier.align(Alignment.TopStart),
                horizontalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Xs),
            ) {
                ColorDot(color = preset.lightColorScheme.primary)
                ColorDot(color = preset.lightExtendedColors.accent)
            }
            Column(
                modifier = Modifier.align(Alignment.BottomStart),
                verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Xs),
            ) {
                Text(
                    text = preset.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = preset.lightColorScheme.onPrimaryContainer,
                )
                Text(
                    text = preset.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = preset.lightColorScheme.onPrimaryContainer.copy(alpha = SUBTITLE_MUTED_ALPHA),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun ActiveWallpaperPreviewCard(bitmap: Bitmap) {
    Surface(
        shape = RoundedCornerShape(TaskBuddyRadius.Medium),
        border = BorderStroke(SelectedBorderWidth, MaterialTheme.colorScheme.primary),
        modifier = Modifier
            .fillMaxWidth()
            .height(ActiveWallpaperPreviewHeight),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = stringResource(R.string.themes_wallpaper_active),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Surface(
                shape = RoundedCornerShape(TaskBuddyRadius.Small),
                color = MaterialTheme.colorScheme.surface.copy(alpha = PREVIEW_BADGE_ALPHA),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(TaskBuddySpacing.Md),
            ) {
                Text(
                    text = stringResource(R.string.themes_wallpaper_active),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(
                        horizontal = TaskBuddySpacing.Sm,
                        vertical = TaskBuddySpacing.Xs,
                    ),
                )
            }
        }
    }
}

@Composable
internal fun ColourTabGrid(
    uiState: ThemeUiState,
    onSelectPreset: (ThemePalettePreset) -> Unit,
) {
    LazyVerticalStaggeredGrid(
        columns = StaggeredGridCells.Fixed(2),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(TaskBuddySpacing.Lg),
        horizontalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Md),
        verticalItemSpacing = TaskBuddySpacing.Md,
    ) {
        itemsIndexed(
            items = ThemePresets.palettes,
            key = { _, preset -> preset.id },
        ) { index, preset ->
            val isSelected = !uiState.dynamicColorEnabled && uiState.selectedSeedColor == preset.seedColor
            ColourPresetCard(
                preset = preset,
                isTall = index % 2 != 0,
                isSelected = isSelected,
                onClick = { onSelectPreset(preset) },
            )
        }
    }
}

@Composable
private fun ColourPresetCard(
    preset: ThemePalettePreset,
    isTall: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val cardHeight = if (isTall) ColourCardTallHeight else ColourCardShortHeight
    val a11yLabel = stringResource(R.string.a11y_theme_preset_card, preset.name)

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(TaskBuddyRadius.Medium),
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isSelected) SelectedBorderWidth else DefaultBorderWidth,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(cardHeight)
            .semantics(mergeDescendants = true) {
                selected = isSelected
                contentDescription = a11yLabel
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(TaskBuddySpacing.Md),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Sm)) {
                ColorDot(color = preset.lightColorScheme.primary)
                ColorDot(color = preset.lightColorScheme.primaryContainer)
                ColorDot(color = preset.lightExtendedColors.accent)
            }
            Column(verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Xs)) {
                Text(
                    text = preset.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = preset.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
internal fun FontTabGrid(
    selectedFontKey: String,
    onSelectFont: (String) -> Unit,
) {
    LazyVerticalStaggeredGrid(
        columns = StaggeredGridCells.Fixed(2),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(TaskBuddySpacing.Lg),
        horizontalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Md),
        verticalItemSpacing = TaskBuddySpacing.Md,
    ) {
        itemsIndexed(
            items = ThemePresets.fonts,
            key = { _, font -> font.key },
        ) { index, font ->
            FontPreviewCard(
                font = font,
                isTall = index % 2 == 0,
                isSelected = selectedFontKey == font.key,
                onClick = { onSelectFont(font.key) },
            )
        }
    }
}

@Composable
private fun FontPreviewCard(
    font: ThemeFontOption,
    isTall: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val cardHeight = if (isTall) FontCardTallHeight else FontCardShortHeight
    val previewFamily = remember(font.key) { ThemePresets.resolveFontFamily(font.key) }
    val a11yLabel = stringResource(R.string.a11y_theme_font_card, font.displayName)

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(TaskBuddyRadius.Medium),
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isSelected) SelectedBorderWidth else DefaultBorderWidth,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(cardHeight)
            .semantics(mergeDescendants = true) {
                selected = isSelected
                contentDescription = a11yLabel
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(TaskBuddySpacing.Md),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.themes_font_sample),
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = previewFamily),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Column(verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Xs)) {
                Text(
                    text = font.displayName,
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = previewFamily),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = font.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun ColorDot(color: Color) {
    Box(
        modifier = Modifier
            .size(SwatchSize)
            .clip(CircleShape)
            .background(color),
    )
}
