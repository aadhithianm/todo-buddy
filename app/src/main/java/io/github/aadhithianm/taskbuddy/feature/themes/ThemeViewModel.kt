package io.github.aadhithianm.taskbuddy.feature.themes

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.github.aadhithianm.taskbuddy.AppContainer
import io.github.aadhithianm.taskbuddy.core.designsystem.ThemePalettePreset
import io.github.aadhithianm.taskbuddy.core.designsystem.ThemePresets
import io.github.aadhithianm.taskbuddy.data.repository.DarkModePreference
import io.github.aadhithianm.taskbuddy.data.repository.PreferencesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val STATE_STOP_TIMEOUT_MS = 5_000L

@Immutable
data class ThemeUiState(
    val darkMode: DarkModePreference = DarkModePreference.SYSTEM,
    val dynamicColorEnabled: Boolean = true,
    val selectedSeedColor: Long? = null,
    val wallpaperPath: String? = null,
    val fontKey: String = ThemePresets.FONT_SYSTEM,
    val isImportingWallpaper: Boolean = false,
    val wallpaperImportFailed: Boolean = false,
)

class ThemeViewModel(
    private val preferencesRepository: PreferencesRepository,
    private val wallpaperStorage: WallpaperStorage,
) : ViewModel() {

    private val isImporting = MutableStateFlow(false)
    private val importFailed = MutableStateFlow(false)

    val uiState: StateFlow<ThemeUiState> = combine(
        preferencesRepository.preferences,
        isImporting,
        importFailed,
    ) { prefs, importing, failed ->
        ThemeUiState(
            darkMode = prefs.darkMode,
            dynamicColorEnabled = prefs.dynamicColorEnabled,
            selectedSeedColor = prefs.themeSeedColor,
            wallpaperPath = prefs.wallpaperUri,
            fontKey = prefs.fontKey,
            isImportingWallpaper = importing,
            wallpaperImportFailed = failed,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STATE_STOP_TIMEOUT_MS),
        initialValue = ThemeUiState(),
    )

    fun setDarkMode(mode: DarkModePreference) {
        viewModelScope.launch {
            preferencesRepository.update { current ->
                current.copy(darkMode = mode)
            }
        }
    }

    fun setDynamicColorEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.update { current ->
                current.copy(
                    dynamicColorEnabled = enabled,
                    themeSeedColor = if (enabled) null else current.themeSeedColor,
                )
            }
        }
    }

    fun selectPalettePreset(preset: ThemePalettePreset) {
        viewModelScope.launch {
            preferencesRepository.update { current ->
                current.copy(
                    themeSeedColor = preset.seedColor,
                    dynamicColorEnabled = false,
                )
            }
        }
    }

    fun selectFont(fontKey: String) {
        viewModelScope.launch {
            preferencesRepository.update { current ->
                current.copy(fontKey = fontKey)
            }
        }
    }

    fun importWallpaper(uri: Uri) {
        viewModelScope.launch {
            isImporting.value = true
            importFailed.value = false
            val result = wallpaperStorage.importWallpaper(uri)
            if (result == null) {
                importFailed.value = true
            } else {
                preferencesRepository.update { current ->
                    current.copy(
                        wallpaperUri = result.localPath,
                        themeSeedColor = result.extractedSeedColor ?: current.themeSeedColor,
                        dynamicColorEnabled = if (result.extractedSeedColor != null) {
                            false
                        } else {
                            current.dynamicColorEnabled
                        },
                    )
                }
            }
            isImporting.value = false
        }
    }

    fun clearWallpaper() {
        viewModelScope.launch {
            wallpaperStorage.clearWallpaper()
            preferencesRepository.update { current ->
                current.copy(wallpaperUri = null)
            }
        }
    }

    fun dismissImportError() {
        importFailed.value = false
    }

    companion object {
        fun factory(container: AppContainer, context: Context): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return ThemeViewModel(
                        preferencesRepository = container.preferencesRepository,
                        wallpaperStorage = WallpaperStorage(context),
                    ) as T
                }
            }
    }
}
