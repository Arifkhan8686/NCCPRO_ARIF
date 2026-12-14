package com.example.threed

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.TimeFormatter
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueBright
import com.example.ui.theme.ElectricBlueContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavyBorderSubtle
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavyVoid
import com.example.ui.theme.ProGold
import com.example.ui.theme.ProGoldContainer
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * PART 2 · SECTION 1: Timeline Actions + All 18 Animation & Motion Tools Panel.
 *
 * Includes:
 * - Quick Timeline Editing Strip: Split, Duplicate, Delete, + Keyframe, Copy KF, Paste KF, Undo, Redo, Zoom.
 * - All 18 Animation & Motion Tools:
 *   Walk Cycle, Run Cycle, Jump Animation, Dance Animation, Facial Animation, Lip Sync,
 *   Hand Animation, Body Animation, Motion Capture, Motion Path, Animation Curves, Graph Editor,
 *   Animation Loop, Pose Library, Animation Retargeting, Dope Sheet, Nonlinear Animation, Animation Preview.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThreeDPart2AnimationToolsPanel(
    layers: List<ThreeDLayerSpec>,
    selectedLayer: ThreeDLayerSpec?,
    sceneConfig: ThreeDSceneConfig,
    sceneDurationMs: Long,
    playheadMs: Long,
    isPlaying: Boolean,
    isLooping: Boolean,
    playbackSpeed: Float,
    timelineZoom: Float,
    canUndo: Boolean,
    canRedo: Boolean,
    hasCopiedKeyframe: Boolean,
    onSplitSelectedClip: () -> Unit,
    onDuplicateSelectedClip: () -> Unit,
    onDeleteSelectedClip: () -> Unit,
    onAddKeyframe: () -> Unit,
    onCopyKeyframe: () -> Unit,
    onPasteKeyframe: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onSetTimelineZoom: (Float) -> Unit,
    onSelectActionPreset: (ThreeDActionPreset) -> Unit,
    onUpdateFacialExpression: (ThreeDFacialExpression, Float) -> Unit,
    onUpdateLipSync: ((ThreeDLipSyncConfig) -> ThreeDLipSyncConfig) -> Unit,
    onUpdateAnimationEngine: (Boolean, (ThreeDAnimationEngineConfig) -> ThreeDAnimationEngineConfig) -> Unit,
    onApplyPosePreset: (ThreeDPosePreset) -> Unit,
    onRetargetFromLayer: (String) -> Unit,
    onAddNlaStrip: (ThreeDActionPreset) -> Unit,
    onDeleteNlaStrip: (String) -> Unit,
    onSeekTo: (Long) -> Unit,
    onTogglePlay: () -> Unit,
    onStop: () -> Unit,
    onStepFrame: (Int) -> Unit,
    onSetSpeed: (Float) -> Unit,
    onToggleLoop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var activeTool by remember { mutableStateOf(ThreeDAnimationTool.WALK_CYCLE) }
    val animEng = sceneConfig.animationEngine

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("threed_p2_animation_panel"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Animation, contentDescription = null, tint = ProGold, modifier = Modifier.size(18.dp))
                Text("Timeline & Motion Studio (18 Tools)", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            }
            Text(
                text = selectedLayer?.action?.label ?: "No Layer",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = ElectricCyan,
            )
        }

        // Quick Timeline Action Strip (Split, Duplicate, Delete, +KF, Copy/Paste KF, Undo/Redo, Zoom)
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = NavyCard,
            border = BorderStroke(1.dp, NavyBorderSubtle),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Multi-Track Clip & Keyframe Operations", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = onSplitSelectedClip,
                        enabled = selectedLayer != null,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, ProGold.copy(alpha = 0.7f)),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("threed_p2_tl_split_btn"),
                    ) {
                        Icon(Icons.Rounded.ContentCut, contentDescription = null, tint = ProGold, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Split", fontSize = 11.sp, color = ProGold)
                    }
                    OutlinedButton(
                        onClick = onDuplicateSelectedClip,
                        enabled = selectedLayer != null,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.7f)),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("threed_p2_tl_dup_btn"),
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Duplicate", fontSize = 11.sp, color = ElectricCyan)
                    }
                    OutlinedButton(
                        onClick = onDeleteSelectedClip,
                        enabled = layers.size > 1 && selectedLayer != null,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, StatusCrimson.copy(alpha = 0.7f)),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("threed_p2_tl_delete_btn"),
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = StatusCrimson, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Delete", fontSize = 11.sp, color = StatusCrimson)
                    }
                    OutlinedButton(
                        onClick = onAddKeyframe,
                        enabled = selectedLayer != null,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, ProGold),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("threed_p2_tl_add_kf_btn"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = ProGold, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("Keyframe", fontSize = 11.sp, color = ProGold)
                    }
                    OutlinedButton(
                        onClick = onCopyKeyframe,
                        enabled = selectedLayer != null,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, NavyBorder),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("threed_p2_tl_copy_kf_btn"),
                    ) {
                        Text("Copy KF", fontSize = 11.sp, color = TextPrimary)
                    }
                    OutlinedButton(
                        onClick = onPasteKeyframe,
                        enabled = hasCopiedKeyframe && selectedLayer != null,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, NavyBorder),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("threed_p2_tl_paste_kf_btn"),
                    ) {
                        Icon(Icons.Rounded.ContentPaste, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(13.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("Paste KF", fontSize = 11.sp, color = TextPrimary)
                    }
                    OutlinedButton(
                        onClick = onUndo,
                        enabled = canUndo,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, NavyBorder),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("threed_p2_tl_undo_btn"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo", tint = TextPrimary, modifier = Modifier.size(14.dp))
                    }
                    OutlinedButton(
                        onClick = onRedo,
                        enabled = canRedo,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, NavyBorder),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("threed_p2_tl_redo_btn"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Redo", tint = TextPrimary, modifier = Modifier.size(14.dp))
                    }
                }
                ThreeDAxisSliderRow(
                    label = "TL Zoom",
                    value = timelineZoom,
                    range = 0.5f..4.0f,
                    tag = "threed_p2_tl_zoom_slider",
                    suffix = "x",
                    onChange = onSetTimelineZoom,
                )
            }
        }

        // All 18 Animation & Motion Tools Selector
        Text("Animation & Motion Tools (All 18)", style = MaterialTheme.typography.labelMedium, color = ProGold)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ThreeDAnimationTool.entries.forEach { tool ->
                StudioFilterChip(
                    label = tool.label,
                    selected = activeTool == tool,
                    testTag = "threed_p2_anim_tool_${tool.id}",
                    onClick = {
                        activeTool = tool
                        when (tool) {
                            ThreeDAnimationTool.WALK_CYCLE -> onSelectActionPreset(ThreeDActionPreset.WALK)
                            ThreeDAnimationTool.RUN_CYCLE -> onSelectActionPreset(ThreeDActionPreset.RUN)
                            ThreeDAnimationTool.JUMP_ANIMATION -> onSelectActionPreset(ThreeDActionPreset.JUMP)
                            ThreeDAnimationTool.DANCE_ANIMATION -> onSelectActionPreset(ThreeDActionPreset.DANCE)
                            else -> Unit
                        }
                    },
                )
            }
        }

        // Active Tool Live Inspector Card
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = NavySurface,
            border = BorderStroke(1.dp, NavyBorder),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("threed_p2_anim_inspector"),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(activeTool.label, style = MaterialTheme.typography.titleSmall, color = ProGold)
                Text(activeTool.shortHint, style = MaterialTheme.typography.labelSmall, color = TextSecondary)

                when (activeTool) {
                    ThreeDAnimationTool.WALK_CYCLE,
                    ThreeDAnimationTool.RUN_CYCLE,
                    ThreeDAnimationTool.JUMP_ANIMATION,
                    ThreeDAnimationTool.DANCE_ANIMATION,
                    -> {
                        val targetPreset = when (activeTool) {
                            ThreeDAnimationTool.WALK_CYCLE -> ThreeDActionPreset.WALK
                            ThreeDAnimationTool.RUN_CYCLE -> ThreeDActionPreset.RUN
                            ThreeDAnimationTool.JUMP_ANIMATION -> ThreeDActionPreset.JUMP
                            else -> ThreeDActionPreset.DANCE
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    onSelectActionPreset(targetPreset)
                                    if (!isPlaying) onTogglePlay()
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = TextPrimary),
                                modifier = Modifier.testTag("threed_p2_apply_cycle_btn"),
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Run ${activeTool.label}", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = onAddKeyframe,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, ProGold),
                            ) {
                                Text("Bake Keyframe", fontSize = 11.sp, color = ProGold)
                            }
                        }
                        Text("All 20 Action Cycles", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            ThreeDActionPreset.entries.forEach { act ->
                                StudioFilterChip(
                                    label = act.label,
                                    selected = selectedLayer?.action == act,
                                    testTag = "threed_ws_action_${act.id}",
                                    onClick = { onSelectActionPreset(act) },
                                )
                            }
                        }
                    }

                    ThreeDAnimationTool.FACIAL_ANIMATION -> {
                        val expr = selectedLayer?.characterConfig?.expression ?: ThreeDFacialExpression.HAPPY
                        val intensity = selectedLayer?.characterConfig?.expressionIntensity ?: 0.85f
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ThreeDFacialExpression.entries.forEach { e ->
                                StudioFilterChip(
                                    label = e.label,
                                    selected = expr == e,
                                    testTag = "threed_p2_expr_${e.id}",
                                    onClick = { onUpdateFacialExpression(e, intensity) },
                                )
                            }
                        }
                        ThreeDAxisSliderRow(
                            label = "Intensity",
                            value = intensity,
                            range = 0.1f..1.0f,
                            tag = "threed_p2_expr_intensity",
                        ) { v -> onUpdateFacialExpression(expr, v) }
                    }

                    ThreeDAnimationTool.LIP_SYNC -> {
                        val lip = selectedLayer?.characterConfig?.lipSync ?: ThreeDLipSyncConfig()
                        Part2ToggleRow(
                            label = "Auto Audio Lip-Sync",
                            checked = lip.autoLipSyncEnabled,
                            tag = "threed_p2_lipsync_auto",
                        ) { on -> onUpdateLipSync { it.copy(autoLipSyncEnabled = on) } }
                        Part2ToggleRow(
                            label = "Live Talking Mouth Motion",
                            checked = lip.talkingEnabled,
                            tag = "threed_p2_lipsync_talk",
                        ) { on -> onUpdateLipSync { it.copy(talkingEnabled = on) } }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ThreeDMouthShape.entries.forEach { shape ->
                                StudioFilterChip(
                                    label = shape.label,
                                    selected = lip.mouthShapeOverride == shape,
                                    testTag = "threed_p2_mouth_${shape.id}",
                                    onClick = { onUpdateLipSync { it.copy(mouthShapeOverride = shape) } },
                                )
                            }
                        }
                    }

                    ThreeDAnimationTool.HAND_ANIMATION -> {
                        ThreeDAxisSliderRow(
                            label = "Hand Amp",
                            value = animEng.handGestureIntensity,
                            range = 0f..1f,
                            tag = "threed_p2_hand_amp",
                        ) { v -> onUpdateAnimationEngine(false) { it.copy(handGestureIntensity = v) } }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StudioFilterChip("Wave Hand", selectedLayer?.action == ThreeDActionPreset.WAVE, "threed_p2_hand_wave") {
                                onSelectActionPreset(ThreeDActionPreset.WAVE)
                            }
                            StudioFilterChip("Cheer", selectedLayer?.action == ThreeDActionPreset.HAPPY, "threed_p2_hand_cheer") {
                                onSelectActionPreset(ThreeDActionPreset.HAPPY)
                            }
                            StudioFilterChip("Bounce", selectedLayer?.action == ThreeDActionPreset.BOUNCE, "threed_p2_hand_bounce") {
                                onSelectActionPreset(ThreeDActionPreset.BOUNCE)
                            }
                        }
                    }

                    ThreeDAnimationTool.BODY_ANIMATION -> {
                        ThreeDAxisSliderRow(
                            label = "Body Sway",
                            value = animEng.bodySwayIntensity,
                            range = 0f..1f,
                            tag = "threed_p2_body_sway",
                        ) { v -> onUpdateAnimationEngine(false) { it.copy(bodySwayIntensity = v) } }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StudioFilterChip("Idle Breath", selectedLayer?.action == ThreeDActionPreset.IDLE, "threed_p2_body_idle") {
                                onSelectActionPreset(ThreeDActionPreset.IDLE)
                            }
                            StudioFilterChip("Sit Pose", selectedLayer?.action == ThreeDActionPreset.SIT, "threed_p2_body_sit") {
                                onSelectActionPreset(ThreeDActionPreset.SIT)
                            }
                            StudioFilterChip("Body Turn", selectedLayer?.action == ThreeDActionPreset.TURN, "threed_p2_body_turn") {
                                onSelectActionPreset(ThreeDActionPreset.TURN)
                            }
                        }
                    }

                    ThreeDAnimationTool.MOTION_CAPTURE -> {
                        Part2ToggleRow(
                            label = "Live Motion Capture Kinetic Drive",
                            checked = animEng.mocapLiveEnabled,
                            tag = "threed_p2_mocap_toggle",
                        ) { on ->
                            onUpdateAnimationEngine(true) { it.copy(mocapLiveEnabled = on) }
                            if (on && !isPlaying) onTogglePlay()
                        }
                        Text(
                            text = if (animEng.mocapLiveEnabled) {
                                "Active: Procedural kinetic capture is driving head, torso & sway in real time."
                            } else {
                                "Enable to drive live procedural body & torso capture onto the selected 3D rig."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (animEng.mocapLiveEnabled) StatusEmerald else TextMuted,
                        )
                    }

                    ThreeDAnimationTool.MOTION_PATH -> {
                        Part2ToggleRow(
                            label = "Show & Follow 3D Motion Path Spline",
                            checked = animEng.motionPathEnabled,
                            tag = "threed_p2_motion_path_toggle",
                        ) { on -> onUpdateAnimationEngine(true) { it.copy(motionPathEnabled = on) } }
                        ThreeDAxisSliderRow(
                            label = "Arc Height",
                            value = animEng.motionPathArcHeight,
                            range = 0f..2.2f,
                            tag = "threed_p2_motion_path_arc",
                            suffix = "m",
                        ) { v -> onUpdateAnimationEngine(false) { it.copy(motionPathArcHeight = v) } }
                    }

                    ThreeDAnimationTool.ANIMATION_CURVES -> {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ThreeDAnimationCurveType.entries.forEach { curve ->
                                StudioFilterChip(
                                    label = curve.label,
                                    selected = animEng.curveType == curve,
                                    testTag = "threed_p2_curve_${curve.id}",
                                    onClick = { onUpdateAnimationEngine(true) { it.copy(curveType = curve) } },
                                )
                            }
                        }
                        AnimationCurvePreviewCanvas(
                            curveType = animEng.curveType,
                            playheadProgress = (playheadMs.toFloat() / sceneDurationMs.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(92.dp),
                        )
                    }

                    ThreeDAnimationTool.GRAPH_EDITOR -> {
                        Text(
                            text = "F-Curve Graph Editor · ${animEng.curveType.label}",
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricCyan,
                        )
                        AnimationCurvePreviewCanvas(
                            curveType = animEng.curveType,
                            playheadProgress = (playheadMs.toFloat() / sceneDurationMs.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(126.dp)
                                .testTag("threed_p2_graph_editor_canvas"),
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ThreeDAnimationCurveType.entries.forEach { curve ->
                                StudioFilterChip(
                                    label = curve.label,
                                    selected = animEng.curveType == curve,
                                    testTag = "threed_p2_graph_curve_${curve.id}",
                                    onClick = { onUpdateAnimationEngine(true) { it.copy(curveType = curve) } },
                                )
                            }
                        }
                    }

                    ThreeDAnimationTool.ANIMATION_LOOP -> {
                        Part2ToggleRow(
                            label = "Loop Timeline & Action Cycles",
                            checked = isLooping && animEng.loopAnimation,
                            tag = "threed_p2_anim_loop_toggle",
                        ) { on ->
                            onUpdateAnimationEngine(true) { it.copy(loopAnimation = on) }
                            if (isLooping != on) onToggleLoop()
                        }
                    }

                    ThreeDAnimationTool.POSE_LIBRARY -> {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ThreeDPosePreset.entries.forEach { pose ->
                                StudioFilterChip(
                                    label = pose.label,
                                    selected = animEng.activePose == pose,
                                    testTag = "threed_p2_pose_${pose.id}",
                                    onClick = { onApplyPosePreset(pose) },
                                )
                            }
                        }
                    }

                    ThreeDAnimationTool.ANIMATION_RETARGETING -> {
                        val candidates = layers.filter { it.layerId != selectedLayer?.layerId }
                        if (candidates.isEmpty()) {
                            Text(
                                text = "Add a second character or object in Scene Hierarchy to retarget animations between rigs.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted,
                            )
                        } else {
                            Text("Tap a source layer to retarget its action, keyframes & bone pose to '${selectedLayer?.label}':", fontSize = 11.sp, color = TextSecondary)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                candidates.forEach { src ->
                                    OutlinedButton(
                                        onClick = { onRetargetFromLayer(src.layerId) },
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, ElectricCyan),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.testTag("threed_p2_retarget_${src.layerId}"),
                                    ) {
                                        Text("From ${src.label} (${src.action.label})", fontSize = 11.sp, color = ElectricCyan)
                                    }
                                }
                            }
                        }
                    }

                    ThreeDAnimationTool.DOPE_SHEET -> {
                        Text(
                            text = "Multi-Layer Dope Sheet (${layers.sumOf { it.keyframes.size }} total keyframes)",
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricCyan,
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("threed_p2_dope_sheet"),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            layers.forEach { layer ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(NavyVoid, RoundedCornerShape(8.dp))
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = layer.label,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (layer.layerId == selectedLayer?.layerId) ProGold else TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.width(86.dp),
                                    )
                                    if (layer.keyframes.isEmpty()) {
                                        Text("No keyframes", fontSize = 10.sp, color = TextMuted)
                                    } else {
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            layer.keyframes.forEach { kf ->
                                                val globalMs = layer.startMs + kf.timeMs
                                                Surface(
                                                    onClick = { onSeekTo(globalMs) },
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = ProGoldContainer,
                                                    border = BorderStroke(1.dp, ProGold),
                                                ) {
                                                    Text(
                                                        text = "◆ ${TimeFormatter.formatDuration(globalMs)}",
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = ProGold,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    ThreeDAnimationTool.NONLINEAR_ANIMATION -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("NLA Motion Strips (${animEng.nlaStrips.size})", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                            OutlinedButton(
                                onClick = { onAddNlaStrip(selectedLayer?.action ?: ThreeDActionPreset.WALK) },
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, ProGold),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.testTag("threed_p2_nla_add_btn"),
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, tint = ProGold, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("Add Strip", fontSize = 11.sp, color = ProGold)
                            }
                        }
                        if (animEng.nlaStrips.isEmpty()) {
                            Text("Stack reusable Walk, Run, Dance, or Wave NLA motion strips across the timeline.", fontSize = 11.sp, color = TextMuted)
                        } else {
                            animEng.nlaStrips.forEach { strip ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(NavyCard, RoundedCornerShape(8.dp))
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(strip.name, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                                        Text(
                                            "${TimeFormatter.formatDuration(strip.startMs)} · ${(strip.durationMs / 1000f)}s · ${strip.action.label}",
                                            fontSize = 10.sp,
                                            color = ElectricCyan,
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteNlaStrip(strip.id) },
                                        modifier = Modifier.size(32.dp),
                                    ) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete NLA strip", tint = StatusCrimson, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }

                    ThreeDAnimationTool.ANIMATION_PREVIEW -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = onTogglePlay,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = TextPrimary),
                                modifier = Modifier.testTag("threed_p2_preview_play_btn"),
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (isPlaying) "Pause" else "Play Preview", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            IconButton(onClick = onStop, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Rounded.Stop, contentDescription = "Stop", tint = TextPrimary)
                            }
                            IconButton(onClick = { onStepFrame(-1) }, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Rounded.SkipPrevious, contentDescription = "Step Back", tint = ElectricCyan)
                            }
                            IconButton(onClick = { onStepFrame(1) }, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Rounded.SkipNext, contentDescription = "Step Forward", tint = ElectricCyan)
                            }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(0.25f, 0.5f, 1.0f, 1.5f, 2.0f).forEach { spd ->
                                StudioFilterChip(
                                    label = "${spd}x",
                                    selected = kotlin.math.abs(playbackSpeed - spd) < 0.05f,
                                    testTag = "threed_p2_speed_${(spd * 100).toInt()}",
                                    onClick = { onSetSpeed(spd) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun AnimationCurvePreviewCanvas(
    curveType: ThreeDAnimationCurveType,
    playheadProgress: Float,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = NavyVoid,
        border = BorderStroke(1.dp, NavyBorderSubtle),
        modifier = modifier,
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
            val w = size.width
            val h = size.height
            // Grid lines
            for (i in 0..4) {
                val y = h * (i / 4f)
                drawLine(Color(0xFF1E293B), Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                val x = w * (i / 4f)
                drawLine(Color(0xFF1E293B), Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
            }
            // Curve path
            val path = Path()
            val samples = 48
            for (i in 0..samples) {
                val t = i / samples.toFloat()
                val v = curveType.evaluate(t)
                val x = t * w
                val y = h * (0.88f - v * 0.72f)
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path, color = ElectricCyan, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))

            // Keyframe end handles
            val startPt = Offset(0f, h * (0.88f - curveType.evaluate(0f) * 0.72f))
            val endPt = Offset(w, h * (0.88f - curveType.evaluate(1f) * 0.72f))
            drawCircle(ProGold, radius = 5.dp.toPx(), center = startPt)
            drawCircle(ProGold, radius = 5.dp.toPx(), center = endPt)

            // Live playhead dot on curve
            val curV = curveType.evaluate(playheadProgress)
            val curPt = Offset(playheadProgress * w, h * (0.88f - curV * 0.72f))
            drawLine(ProGold.copy(alpha = 0.55f), Offset(curPt.x, 0f), Offset(curPt.x, h), strokeWidth = 1.5f)
            drawCircle(ElectricBlueBright, radius = 5.dp.toPx(), center = curPt)
            drawCircle(Color.White, radius = 2.dp.toPx(), center = curPt)
        }
    }
}

@Composable
internal fun Part2ToggleRow(
    label: String,
    checked: Boolean,
    tag: String,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = TextPrimary, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = NavyVoid, checkedTrackColor = ProGold),
            modifier = Modifier.testTag(tag),
        )
    }
}
