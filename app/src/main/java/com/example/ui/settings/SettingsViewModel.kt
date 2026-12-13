package com.example.ui.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.DeviceCapabilities
import com.example.core.DeviceExportCapabilities
import com.example.core.ExportResolution
import com.example.data.local.StudioPreferences
import com.example.data.local.UserPreferencesDataStore
import com.example.data.model.AspectRatioPreset
import com.example.ui.theme.AppAccentColor
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class SettingsUiState(
    val preferences: StudioPreferences = StudioPreferences(),
    val capabilities: DeviceExportCapabilities = DeviceCapabilities.queryExportCapabilities(),
    val cacheSizeBytes: Long = 0L,
    val statusMessage: String? = null,
)

class SettingsViewModel(
    private val preferencesDataStore: UserPreferencesDataStore,
    private val appContext: Context,
) : ViewModel() {

    private val capabilities = DeviceCapabilities.queryExportCapabilities()
    private val cacheSizeFlow = MutableStateFlow(0L)
    private val statusMessageFlow = MutableStateFlow<String?>(null)

    val uiState: StateFlow<SettingsUiState> = combine(
        preferencesDataStore.preferencesFlow,
        cacheSizeFlow,
        statusMessageFlow,
    ) { prefs, cacheBytes, msg ->
        SettingsUiState(
            preferences = prefs,
            capabilities = capabilities,
            cacheSizeBytes = cacheBytes,
            statusMessage = msg,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = SettingsUiState(capabilities = capabilities),
    )

    init {
        refreshCacheSize()
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { preferencesDataStore.setThemeMode(mode) }
    }

    fun setAccentColor(accent: AppAccentColor) {
        viewModelScope.launch { preferencesDataStore.setAccentColor(accent) }
    }

    fun setDefaultAspectRatio(ratio: AspectRatioPreset) {
        viewModelScope.launch { preferencesDataStore.setDefaultAspectRatio(ratio) }
    }

    fun setDefaultResolution(resolution: ExportResolution) {
        viewModelScope.launch { preferencesDataStore.setDefaultResolution(resolution) }
    }

    fun setDefaultFps(fps: Int) {
        viewModelScope.launch { preferencesDataStore.setDefaultFps(fps) }
    }

    fun setAutoSave(enabled: Boolean) {
        viewModelScope.launch { preferencesDataStore.setAutoSaveEnabled(enabled) }
    }

    fun setHaptics(enabled: Boolean) {
        viewModelScope.launch { preferencesDataStore.setTimelineHapticsEnabled(enabled) }
    }

    fun setHardwareAcceleration(enabled: Boolean) {
        viewModelScope.launch { preferencesDataStore.setHardwareAccelerationEnabled(enabled) }
    }

    fun setOutroEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesDataStore.setOutroEnabled(enabled) }
    }

    fun setOutroDurationSeconds(seconds: Int) {
        viewModelScope.launch { preferencesDataStore.setOutroDurationSeconds(seconds) }
    }

    fun setOutroBackgroundStyle(style: com.example.media.export.OutroBackgroundStyle) {
        viewModelScope.launch { preferencesDataStore.setOutroBackgroundStyle(style) }
    }

    fun setOutroAnimationStyle(style: com.example.media.export.OutroAnimationStyle) {
        viewModelScope.launch { preferencesDataStore.setOutroAnimationStyle(style) }
    }

    fun setOutroBrandingText(primary: String, subtitle: String) {
        viewModelScope.launch { preferencesDataStore.setOutroBrandingText(primary, subtitle) }
    }

    fun restoreOutroDefaults() {
        viewModelScope.launch {
            preferencesDataStore.restoreOutroDefaults()
            statusMessageFlow.value = "Restored default outro (NCC PRO · ARIF SKP · 3s)"
        }
    }

    fun clearCache(clearedText: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                appContext.cacheDir?.listFiles()?.forEach { it.deleteRecursively() }
            }
            refreshCacheSize()
            statusMessageFlow.value = clearedText
        }
    }

    fun consumeStatusMessage() {
        statusMessageFlow.value = null
    }

    private fun refreshCacheSize() {
        viewModelScope.launch {
            val bytes = withContext(Dispatchers.IO) {
                appContext.cacheDir?.walkTopDown()?.filter { it.isFile }?.sumOf { it.length() } ?: 0L
            }
            cacheSizeFlow.value = bytes
        }
    }

    class Factory(
        private val preferencesDataStore: UserPreferencesDataStore,
        private val appContext: Context,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(preferencesDataStore, appContext) as T
        }
    }
}
