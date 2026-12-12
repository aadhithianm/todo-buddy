package io.github.aadhithianm.taskbuddy.feature.themes

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.aadhithianm.taskbuddy.R
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddyRadius
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddySpacing
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddyThemeTokens
import io.github.aadhithianm.taskbuddy.core.designsystem.ThemePalettePreset
import io.github.aadhithianm.taskbuddy.core.designsystem.components.TaskBuddyCard
import io.github.aadhithianm.taskbuddy.data.repository.DarkModePreference

private const val TOP_BAR_SURFACE_ALPHA = 0.92f

private enum class ThemeTab(@StringRes val labelRes: Int) {
    WALLPAPER(R.string.themes_tab_wallpaper),
    COLOUR(R.string.themes_tab_colour),
    FONT(R.string.themes_tab_font),
}

@Immutable
data class ThemeActions(
    val onBack: () -> Unit,
    val onSetDarkMode: (DarkModePreference) -> Unit,
    val onSetDynamicColor: (Boolean) -> Unit,
    val onSelectPreset: (ThemePalettePreset) -> Unit,
    val onSelectFont: (String) -> Unit,
    val onPickWallpaper: () -> Unit,
    val onClearWallpaper: () -> Unit,
)

@Composable
fun ThemeRoute(
    viewModel: ThemeViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            viewModel.importWallpaper(uri)
        }
    }

    val actions = remember(viewModel, onBack, photoPickerLauncher) {
        ThemeActions(
            onBack = onBack,
            onSetDarkMode = viewModel::setDarkMode,
            onSetDynamicColor = viewModel::setDynamicColorEnabled,
            onSelectPreset = viewModel::selectPalettePreset,
            onSelectFont = viewModel::selectFont,
            onPickWallpaper = {
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
            },
            onClearWallpaper = viewModel::clearWallpaper,
        )
    }

    ThemeScreen(
        uiState = uiState,
        actions = actions,
        modifier = modifier,
    )
}

@Composable
fun ThemeScreen(
    uiState: ThemeUiState,
    actions: ThemeActions,
    modifier: Modifier = Modifier,
) {
    var selectedTab by remember { mutableStateOf(ThemeTab.WALLPAPER) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        topBar = { ThemeTopAppBar(onBack = actions.onBack) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            ThemeQuickControls(uiState = uiState, actions = actions)
            PrimaryTabRow(selectedTabIndex = selectedTab.ordinal) {
                ThemeTab.entries.forEach { tab ->
                    Tab(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        modifier = Modifier.sizeIn(minHeight = TaskBuddySpacing.TouchTargetMin),
                        text = { Text(text = stringResource(tab.labelRes), maxLines = 1) },
                    )
                }
            }
            when (selectedTab) {
                ThemeTab.WALLPAPER -> WallpaperTabGrid(uiState = uiState, actions = actions)
                ThemeTab.COLOUR -> ColourTabGrid(uiState = uiState, onSelectPreset = actions.onSelectPreset)
                ThemeTab.FONT -> FontTabGrid(selectedFontKey = uiState.fontKey, onSelectFont = actions.onSelectFont)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ThemeTopAppBar(onBack: () -> Unit) {
    val backA11y = stringResource(R.string.a11y_themes_back)
    TopAppBar(
        title = {
            Text(
                text = stringResource(R.string.themes_title),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() },
            )
        },
        navigationIcon = {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .sizeIn(
                        minWidth = TaskBuddySpacing.TouchTargetMin,
                        minHeight = TaskBuddySpacing.TouchTargetMin,
                    )
                    .semantics { contentDescription = backA11y },
            ) {
                Icon(imageVector = Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = TOP_BAR_SURFACE_ALPHA),
        ),
    )
}

@Composable
private fun ThemeQuickControls(
    uiState: ThemeUiState,
    actions: ThemeActions,
) {
    TaskBuddyCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = TaskBuddySpacing.Lg, vertical = TaskBuddySpacing.Md),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Sm)) {
            DarkModeSelectorRow(
                selectedMode = uiState.darkMode,
                onSelectMode = actions.onSetDarkMode,
            )
            AdaptiveColorRow(
                dynamicColorEnabled = uiState.dynamicColorEnabled,
                onSetDynamicColor = actions.onSetDynamicColor,
            )
        }
    }
}

@Composable
private fun DarkModeSelectorRow(
    selectedMode: DarkModePreference,
    onSelectMode: (DarkModePreference) -> Unit,
) {
    Text(
        text = stringResource(R.string.themes_dark_mode_label),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Sm),
    ) {
        DarkModePreference.entries.forEach { mode ->
            FilterChip(
                selected = selectedMode == mode,
                onClick = { onSelectMode(mode) },
                modifier = Modifier.sizeIn(minHeight = TaskBuddySpacing.TouchTargetMin),
                shape = RoundedCornerShape(TaskBuddyRadius.Small),
                label = { Text(text = stringResource(mode.labelRes()), maxLines = 1) },
            )
        }
    }
}

@Composable
private fun AdaptiveColorRow(
    dynamicColorEnabled: Boolean,
    onSetDynamicColor: (Boolean) -> Unit,
) {
    val supportsDynamic = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .sizeIn(minHeight = TaskBuddySpacing.TouchTargetMin),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = TaskBuddySpacing.Md),
            verticalArrangement = Arrangement.spacedBy(TaskBuddySpacing.Xs),
        ) {
            Text(
                text = stringResource(R.string.themes_adaptive_title),
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                text = stringResource(
                    if (supportsDynamic) {
                        R.string.themes_adaptive_subtitle_supported
                    } else {
                        R.string.themes_adaptive_subtitle_legacy
                    },
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = supportsDynamic && dynamicColorEnabled,
            onCheckedChange = onSetDynamicColor,
            enabled = supportsDynamic,
            modifier = Modifier.sizeIn(
                minWidth = TaskBuddySpacing.TouchTargetMin,
                minHeight = TaskBuddySpacing.TouchTargetMin,
            ),
        )
    }
}

@Composable
fun WallpaperBackdrop(
    wallpaperPath: String?,
    modifier: Modifier = Modifier,
) {
    if (wallpaperPath == null) return
    val context = LocalContext.current
    val wallpaperStorage = remember(context) { WallpaperStorage(context) }
    var bitmap by remember(wallpaperPath) { mutableStateOf<android.graphics.Bitmap?>(null) }

    LaunchedEffect(wallpaperPath) {
        bitmap = wallpaperStorage.loadWallpaperBitmap(wallpaperPath)
    }

    val loaded = bitmap ?: return
    Box(modifier = modifier.fillMaxSize()) {
        Image(
            bitmap = loaded.asImageBitmap(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(TaskBuddyThemeTokens.wallpaperScrimColor),
        )
    }
}

@StringRes
private fun DarkModePreference.labelRes(): Int = when (this) {
    DarkModePreference.SYSTEM -> R.string.themes_dark_mode_system
    DarkModePreference.LIGHT -> R.string.themes_dark_mode_light
    DarkModePreference.DARK -> R.string.themes_dark_mode_dark
}
