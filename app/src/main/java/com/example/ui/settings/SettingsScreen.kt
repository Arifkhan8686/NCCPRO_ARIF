package com.example.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.example.core.TimeFormatter
import com.example.data.model.AspectRatioPreset
import com.example.ui.exports.OutroBrandingStudioCard
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueContainer
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyBorderSubtle
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavyVoid
import com.example.ui.theme.ProGold
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val clearedText = stringResource(id = R.string.settings_cache_cleared)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(NavyVoid),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .statusBarsPadding(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            item(key = "settings_title") {
                Text(
                    text = stringResource(id = R.string.settings_screen_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                )
            }

            // Project Defaults Card
            item(key = "project_defaults") {
                SettingsSectionCard(title = stringResource(id = R.string.settings_section_defaults)) {
                    Text(
                        text = stringResource(id = R.string.settings_default_ratio),
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        AspectRatioPreset.entries.forEach { ratio ->
                            val selected = state.preferences.defaultAspectRatio == ratio
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.setDefaultAspectRatio(ratio) },
                                label = { Text(ratio.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = NavySurface,
                                    labelColor = TextSecondary,
                                    selectedContainerColor = ElectricBlueContainer,
                                    selectedLabelColor = TextPrimary,
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = NavyBorder,
                                    selectedBorderColor = ElectricBlue,
                                ),
                                modifier = Modifier.testTag("settings_ratio_${ratio.id}"),
                            )
                        }
                    }

                    HorizontalDivider(color = NavyBorderSubtle)

                    Text(
                        text = stringResource(id = R.string.settings_default_resolution),
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        state.capabilities.supportedResolutions.forEach { res ->
                            val selected = state.preferences.defaultResolution == res
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.setDefaultResolution(res) },
                                label = { Text(res.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = NavySurface,
                                    labelColor = TextSecondary,
                                    selectedContainerColor = ElectricBlueContainer,
                                    selectedLabelColor = TextPrimary,
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = NavyBorder,
                                    selectedBorderColor = ProGold,
                                ),
                                modifier = Modifier.testTag("settings_res_${res.id}"),
                            )
                        }
                    }

                    HorizontalDivider(color = NavyBorderSubtle)

                    Text(
                        text = stringResource(id = R.string.settings_default_fps),
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.capabilities.supportedFrameRates.forEach { fps ->
                            val selected = state.preferences.defaultFps == fps
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.setDefaultFps(fps) },
                                label = { Text("$fps FPS") },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = NavySurface,
                                    labelColor = TextSecondary,
                                    selectedContainerColor = ElectricBlueContainer,
                                    selectedLabelColor = TextPrimary,
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = NavyBorder,
                                    selectedBorderColor = ProGold,
                                ),
                                modifier = Modifier.testTag("settings_fps_$fps"),
                            )
                        }
                    }
                }
            }

            // Workflow & Recovery Toggles
            item(key = "workflow_toggles") {
                SettingsSectionCard(title = stringResource(id = R.string.settings_section_workflow)) {
                    SettingsToggleRow(
                        title = stringResource(id = R.string.settings_auto_save),
                        subtitle = stringResource(id = R.string.settings_auto_save_subtitle),
                        checked = state.preferences.autoSaveEnabled,
                        onCheckedChange = viewModel::setAutoSave,
                        testTag = "settings_autosave_switch",
                    )
                    HorizontalDivider(color = NavyBorderSubtle)
                    SettingsToggleRow(
                        title = stringResource(id = R.string.settings_haptics),
                        subtitle = stringResource(id = R.string.settings_haptics_subtitle),
                        checked = state.preferences.timelineHapticsEnabled,
                        onCheckedChange = viewModel::setHaptics,
                        testTag = "settings_haptics_switch",
                    )
                    HorizontalDivider(color = NavyBorderSubtle)
                    SettingsToggleRow(
                        title = stringResource(id = R.string.settings_hw_accel),
                        subtitle = stringResource(id = R.string.settings_hw_accel_subtitle),
                        checked = state.preferences.hardwareAccelerationEnabled,
                        onCheckedChange = viewModel::setHardwareAcceleration,
                        testTag = "settings_hw_accel_switch",
                    )
                }
            }

            // Phase 10: NCC PRO Custom Outro Branding Studio
            item(key = "outro_branding_studio") {
                OutroBrandingStudioCard(
                    config = state.preferences.outroConfig,
                    onToggleEnabled = viewModel::setOutroEnabled,
                    onDurationSelected = viewModel::setOutroDurationSeconds,
                    onBackgroundSelected = viewModel::setOutroBackgroundStyle,
                    onAnimationSelected = viewModel::setOutroAnimationStyle,
                    onBrandingTextChanged = viewModel::setOutroBrandingText,
                    onRestoreDefaults = viewModel::restoreOutroDefaults,
                )
            }

            // Storage & Engine Info
            item(key = "device_storage") {
                SettingsSectionCard(title = stringResource(id = R.string.settings_section_device)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(id = R.string.settings_clear_cache),
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                            )
                            Text(
                                text = "Current cache: ${TimeFormatter.formatFileSize(state.cacheSizeBytes)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted,
                            )
                        }
                        Button(
                            onClick = { viewModel.clearCache(clearedText) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NavySurface,
                                contentColor = ProGold,
                            ),
                            border = BorderStroke(1.dp, NavyBorder),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("settings_clear_cache_button"),
                        ) {
                            Text("Clear")
                        }
                    }

                    state.statusMessage?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.labelMedium,
                            color = StatusEmerald,
                        )
                    }

                    HorizontalDivider(color = NavyBorderSubtle)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(id = R.string.settings_version_label),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                        )
                        Text(
                            text = "v${BuildConfig.VERSION_NAME} · ${BuildConfig.APPLICATION_ID}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = NavyCard,
        border = BorderStroke(1.dp, NavyBorderSubtle),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = ProGold,
            )
            content()
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = NavyVoid,
                checkedTrackColor = ElectricBlue,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = NavySurface,
            ),
            modifier = Modifier.testTag(testTag),
        )
    }
}
