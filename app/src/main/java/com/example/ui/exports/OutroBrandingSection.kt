package com.example.ui.exports

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.media.export.OutroAnimationStyle
import com.example.media.export.OutroBackgroundStyle
import com.example.media.export.OutroConfig
import com.example.media.export.OutroFramePainter
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueBright
import com.example.ui.theme.ElectricBlueContainer
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyBorderSubtle
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavyVoid
import com.example.ui.theme.ProGold
import com.example.ui.theme.ProGoldContainer
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Interactive live canvas preview of the NCC PRO branded outro.
 * Calls the exact same [OutroFramePainter.drawFrame] renderer used by Media3 export.
 */
@Composable
fun OutroLivePreviewPlayer(
    config: OutroConfig,
    isPlaying: Boolean,
    onPlayingChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val primaryTypeface = remember(context) { OutroFramePainter.loadPrimaryTypeface(context) }
    val subtitleTypeface = remember(context) { OutroFramePainter.loadSubtitleTypeface(context) }

    var progress by remember { mutableFloatStateOf(0.52f) }

    LaunchedEffect(isPlaying, config.sanitizedDurationSeconds, config.animationStyle) {
        if (!isPlaying) return@LaunchedEffect
        val durationNanos = config.sanitizedDurationSeconds * 1_000_000_000L
        var startNanos = -1L
        progress = 0f
        while (isPlaying) {
            val frameNanos = withFrameNanos { it }
            if (startNanos < 0L) startNanos = frameNanos
            val elapsed = frameNanos - startNanos
            val next = (elapsed.toFloat() / durationNanos.toFloat()).coerceIn(0f, 1f)
            progress = next
            if (next >= 1f) {
                onPlayingChanged(false)
                progress = 0.52f
                break
            }
        }
    }

    val smoothProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(durationMillis = 32, easing = LinearEasing),
        label = "outro_preview_progress",
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = NavyVoid,
            border = BorderStroke(1.dp, ProGold.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .testTag("outro_preview_canvas"),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width.toInt().coerceAtLeast(1)
                    val h = size.height.toInt().coerceAtLeast(1)
                    drawIntoCanvas { canvas ->
                        OutroFramePainter.drawFrame(
                            canvas = canvas.nativeCanvas,
                            width = w,
                            height = h,
                            progress = if (isPlaying) progress else smoothProgress,
                            config = config,
                            primaryTypeface = primaryTypeface,
                            subtitleTypeface = subtitleTypeface,
                        )
                    }
                }

                // Live Preview Badge
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = NavyVoid.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, NavyBorderSubtle),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp),
                ) {
                    Text(
                        text = "${config.sanitizedDurationSeconds}s · ${config.animationStyle.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ProGold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
        }

        LinearProgressIndicator(
            progress = { if (isPlaying) progress else 0f },
            color = ProGold,
            trackColor = NavySurface,
            strokeCap = StrokeCap.Round,
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp)),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(
                onClick = { onPlayingChanged(!isPlaying) },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isPlaying) NavySurface else ElectricBlue,
                    contentColor = Color.White,
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("outro_preview_play_button"),
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(if (isPlaying) "Stop Preview" else "Preview Outro")
            }

            if (isPlaying) {
                OutlinedButton(
                    onClick = {
                        onPlayingChanged(false)
                        onPlayingChanged(true)
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, NavyBorder),
                    modifier = Modifier.height(48.dp),
                ) {
                    Icon(Icons.Rounded.Replay, contentDescription = "Replay outro", tint = ProGold)
                }
            }
        }
    }
}

/**
 * NCC PRO Mandatory 3s Outro Branding card used in Export Studio and Studio Settings.
 * Detailed customization controls (Outro Duration, Background Lighting, Text Animation
 * including Cinematic Reveal / Gold Shimmer / Spotlight Zoom / Elegant Fade, Branding Text,
 * and Restore Default Settings) stay collapsed/hidden by default until opened via Settings.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OutroBrandingStudioCard(
    config: OutroConfig,
    onToggleEnabled: (Boolean) -> Unit,
    onDurationSelected: (Int) -> Unit,
    onBackgroundSelected: (OutroBackgroundStyle) -> Unit,
    onAnimationSelected: (OutroAnimationStyle) -> Unit,
    onBrandingTextChanged: (String, String) -> Unit,
    onRestoreDefaults: () -> Unit,
    modifier: Modifier = Modifier,
    collapsible: Boolean = true,
    initiallyExpanded: Boolean = false,
) {
    val enforcedConfig = config.enforced()
    var isPreviewPlaying by remember { mutableStateOf(false) }
    var isSettingsExpanded by remember { mutableStateOf(if (collapsible) initiallyExpanded else true) }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = NavyCard,
        border = BorderStroke(1.dp, ProGold.copy(alpha = 0.5f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("outro_branding_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Compact Header: Mandatory +3s Badge & Collapsible Settings Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(ProGoldContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = ProGold,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column {
                        Text(
                            text = "NCC PRO Outro Branding",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                        )
                        Text(
                            text = "${enforcedConfig.resolvedPrimaryText} · ${enforcedConfig.resolvedSubtitleText} · Mandatory 3s",
                            style = MaterialTheme.typography.labelSmall,
                            color = ProGold,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ProGoldContainer,
                    border = BorderStroke(1.dp, ProGold.copy(alpha = 0.45f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Mandatory 3 second outro",
                            tint = ProGold,
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = "+3s Outro",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = ProGold,
                        )
                    }
                }
            }

            if (collapsible) {
                OutlinedButton(
                    onClick = {
                        val next = !isSettingsExpanded
                        isSettingsExpanded = next
                        if (!next) isPreviewPlaying = false
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, NavyBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("outro_settings_toggle_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = ElectricBlueBright,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isSettingsExpanded) "Hide Outro Settings" else "Outro Settings",
                        color = TextPrimary,
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Spacer(Modifier.weight(1f))
                    Icon(
                        imageVector = if (isSettingsExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (isSettingsExpanded) "Collapse outro settings" else "Expand outro settings",
                        tint = TextSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            // Detailed Customization Options (Hidden/Collapsed by Default until Opened in Settings)
            if (isSettingsExpanded) {
                // Live Interactive Preview
                OutroLivePreviewPlayer(
                    config = enforcedConfig,
                    isPlaying = isPreviewPlaying,
                    onPlayingChanged = { isPreviewPlaying = it },
                )

                HorizontalDivider(color = NavyBorderSubtle)

                // Mandatory Locked 3s Outro Duration
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Outro Duration",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary,
                    )
                    Text(
                        text = "Mandatory 3s at end of video",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = true,
                        onClick = {
                            onToggleEnabled(true)
                            onDurationSelected(OutroConfig.MANDATORY_DURATION_SECONDS)
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = ProGold,
                                modifier = Modifier.size(15.dp),
                            )
                        },
                        label = {
                            Text(
                                text = "3s (Mandatory)",
                                fontWeight = FontWeight.Bold,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = NavySurface,
                            labelColor = TextSecondary,
                            selectedContainerColor = ElectricBlueContainer,
                            selectedLabelColor = TextPrimary,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = true,
                            borderColor = NavyBorder,
                            selectedBorderColor = ProGold,
                        ),
                        modifier = Modifier.testTag("outro_duration_3"),
                    )
                }

                HorizontalDivider(color = NavyBorderSubtle)

                // Background Selection
                Text(
                    text = "Background Lighting",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    OutroBackgroundStyle.entries.forEach { bg ->
                        val selected = enforcedConfig.backgroundStyle == bg
                        FilterChip(
                            selected = selected,
                            onClick = { onBackgroundSelected(bg) },
                            label = { Text(bg.label) },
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
                                selectedBorderColor = ElectricBlueBright,
                            ),
                            modifier = Modifier.testTag("outro_bg_${bg.id}"),
                        )
                    }
                }

                HorizontalDivider(color = NavyBorderSubtle)

                // Animation Selection (Cinematic Reveal, Gold Shimmer, Spotlight Zoom, Elegant Fade)
                Text(
                    text = "Text Animation",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    OutroAnimationStyle.entries.forEach { anim ->
                        val selected = enforcedConfig.animationStyle == anim
                        FilterChip(
                            selected = selected,
                            onClick = { onAnimationSelected(anim) },
                            label = { Text(anim.label) },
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
                            modifier = Modifier.testTag("outro_anim_${anim.id}"),
                        )
                    }
                }

                HorizontalDivider(color = NavyBorderSubtle)

                // Editable Branding Text
                Text(
                    text = "Branding Text",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary,
                )
                OutlinedTextField(
                    value = enforcedConfig.primaryText,
                    onValueChange = { next -> onBrandingTextChanged(next.take(28), enforcedConfig.subtitleText) },
                    label = { Text("Main Brand Title") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ProGold,
                        unfocusedBorderColor = NavyBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedLabelColor = ProGold,
                        unfocusedLabelColor = TextMuted,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("outro_primary_text_input"),
                )
                OutlinedTextField(
                    value = enforcedConfig.subtitleText,
                    onValueChange = { next -> onBrandingTextChanged(enforcedConfig.primaryText, next.take(28)) },
                    label = { Text("Creator / Studio Credit") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricBlueBright,
                        unfocusedBorderColor = NavyBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedLabelColor = ElectricBlueBright,
                        unfocusedLabelColor = TextMuted,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("outro_subtitle_text_input"),
                )

                // Restore Default Settings button (restores NCC PRO / ARIF SKP / 3s / Deep Navy Cinema / Cinematic Reveal)
                OutlinedButton(
                    onClick = {
                        isPreviewPlaying = false
                        onRestoreDefaults()
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, NavyBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("outro_restore_defaults_button"),
                ) {
                    Icon(Icons.Rounded.Restore, contentDescription = null, tint = ProGold, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Restore Default Settings (NCC PRO · ARIF SKP)", color = ProGold)
                }
            }
        }
    }
}
