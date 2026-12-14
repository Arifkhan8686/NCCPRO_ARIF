package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.ExportResolution
import com.example.data.model.AspectRatioPreset
import com.example.media.export.OutroAnimationStyle
import com.example.media.export.OutroBackgroundStyle
import com.example.media.export.OutroConfig
import com.example.ui.theme.AppAccentColor
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

private val Context.studioSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "ncc_pro_settings"
)

data class StudioPreferences(
    val themeMode: AppThemeMode = AppThemeMode.DARK_NAVY,
    val accentColor: AppAccentColor = AppAccentColor.GOLD,
    val defaultAspectRatio: AspectRatioPreset = AspectRatioPreset.RATIO_9_16,
    val defaultResolution: ExportResolution = ExportResolution.FHD_1080P,
    val defaultFps: Int = 30,
    val autoSaveEnabled: Boolean = true,
    val timelineHapticsEnabled: Boolean = true,
    val hardwareAccelerationEnabled: Boolean = true,
    val outroConfig: OutroConfig = OutroConfig.defaultConfig(),
)

class UserPreferencesDataStore(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("app_theme_mode")
        val ACCENT_COLOR = stringPreferencesKey("app_accent_color")
        val DEFAULT_RATIO = stringPreferencesKey("default_aspect_ratio")
        val DEFAULT_RESOLUTION = stringPreferencesKey("default_resolution")
        val DEFAULT_FPS = intPreferencesKey("default_fps")
        val AUTO_SAVE = booleanPreferencesKey("auto_save_enabled")
        val HAPTICS = booleanPreferencesKey("timeline_haptics_enabled")
        val HW_ACCEL = booleanPreferencesKey("hw_acceleration_enabled")

        // Phase 10 Outro Branding Preferences
        val OUTRO_ENABLED = booleanPreferencesKey("outro_enabled")
        val OUTRO_DURATION_SEC = intPreferencesKey("outro_duration_sec")
        val OUTRO_PRIMARY_TEXT = stringPreferencesKey("outro_primary_text")
        val OUTRO_SUBTITLE_TEXT = stringPreferencesKey("outro_subtitle_text")
        val OUTRO_BACKGROUND = stringPreferencesKey("outro_background_style")
        val OUTRO_ANIMATION = stringPreferencesKey("outro_animation_style")
    }

    val preferencesFlow: Flow<StudioPreferences> = context.studioSettingsDataStore.data.map { prefs ->
        StudioPreferences(
            themeMode = AppThemeMode.fromId(prefs[Keys.THEME_MODE]),
            accentColor = AppAccentColor.fromId(prefs[Keys.ACCENT_COLOR]),
            defaultAspectRatio = AspectRatioPreset.fromId(
                prefs[Keys.DEFAULT_RATIO] ?: AspectRatioPreset.RATIO_9_16.id
            ),
            defaultResolution = ExportResolution.fromId(
                prefs[Keys.DEFAULT_RESOLUTION] ?: ExportResolution.FHD_1080P.id
            ),
            defaultFps = prefs[Keys.DEFAULT_FPS] ?: 30,
            autoSaveEnabled = prefs[Keys.AUTO_SAVE] ?: true,
            timelineHapticsEnabled = prefs[Keys.HAPTICS] ?: true,
            hardwareAccelerationEnabled = prefs[Keys.HW_ACCEL] ?: true,
            outroConfig = OutroConfig(
                enabled = true,
                durationSeconds = OutroConfig.MANDATORY_DURATION_SECONDS,
                primaryText = prefs[Keys.OUTRO_PRIMARY_TEXT] ?: OutroConfig.DEFAULT_PRIMARY_TEXT,
                subtitleText = prefs[Keys.OUTRO_SUBTITLE_TEXT] ?: OutroConfig.DEFAULT_SUBTITLE_TEXT,
                backgroundStyle = OutroBackgroundStyle.fromId(
                    prefs[Keys.OUTRO_BACKGROUND] ?: OutroBackgroundStyle.DEEP_NAVY_CINEMA.id
                ),
                animationStyle = OutroAnimationStyle.fromId(
                    prefs[Keys.OUTRO_ANIMATION] ?: OutroAnimationStyle.CINEMATIC_REVEAL.id
                ),
            ),
        )
    }

    private suspend fun editPreferences(transform: (MutablePreferences) -> Unit) {
        withContext(Dispatchers.IO) {
            context.studioSettingsDataStore.edit(transform)
        }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        editPreferences { it[Keys.THEME_MODE] = mode.id }
    }

    suspend fun setAccentColor(accent: AppAccentColor) {
        editPreferences { it[Keys.ACCENT_COLOR] = accent.id }
    }

    suspend fun setDefaultAspectRatio(ratio: AspectRatioPreset) {
        editPreferences { it[Keys.DEFAULT_RATIO] = ratio.id }
    }

    suspend fun setDefaultResolution(resolution: ExportResolution) {
        editPreferences { it[Keys.DEFAULT_RESOLUTION] = resolution.id }
    }

    suspend fun setDefaultFps(fps: Int) {
        editPreferences { it[Keys.DEFAULT_FPS] = fps }
    }

    suspend fun setAutoSaveEnabled(enabled: Boolean) {
        editPreferences { it[Keys.AUTO_SAVE] = enabled }
    }

    suspend fun setTimelineHapticsEnabled(enabled: Boolean) {
        editPreferences { it[Keys.HAPTICS] = enabled }
    }

    suspend fun setHardwareAccelerationEnabled(enabled: Boolean) {
        editPreferences { it[Keys.HW_ACCEL] = enabled }
    }

    suspend fun setOutroEnabled(enabled: Boolean) {
        editPreferences { it[Keys.OUTRO_ENABLED] = true }
    }

    suspend fun setOutroDurationSeconds(seconds: Int) {
        editPreferences { it[Keys.OUTRO_DURATION_SEC] = OutroConfig.MANDATORY_DURATION_SECONDS }
    }

    suspend fun setOutroBrandingText(primary: String, subtitle: String) {
        editPreferences {
            it[Keys.OUTRO_PRIMARY_TEXT] = primary
            it[Keys.OUTRO_SUBTITLE_TEXT] = subtitle
        }
    }

    suspend fun setOutroBackgroundStyle(style: OutroBackgroundStyle) {
        editPreferences { it[Keys.OUTRO_BACKGROUND] = style.id }
    }

    suspend fun setOutroAnimationStyle(style: OutroAnimationStyle) {
        editPreferences { it[Keys.OUTRO_ANIMATION] = style.id }
    }

    suspend fun updateOutroConfig(config: OutroConfig) {
        val enforced = config.enforced()
        editPreferences {
            it[Keys.OUTRO_ENABLED] = true
            it[Keys.OUTRO_DURATION_SEC] = OutroConfig.MANDATORY_DURATION_SECONDS
            it[Keys.OUTRO_PRIMARY_TEXT] = enforced.primaryText
            it[Keys.OUTRO_SUBTITLE_TEXT] = enforced.subtitleText
            it[Keys.OUTRO_BACKGROUND] = enforced.backgroundStyle.id
            it[Keys.OUTRO_ANIMATION] = enforced.animationStyle.id
        }
    }

    suspend fun restoreOutroDefaults() {
        updateOutroConfig(OutroConfig.defaultConfig())
    }
}
