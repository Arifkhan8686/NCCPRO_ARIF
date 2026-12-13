package com.example.ui.workspace.components

import android.net.Uri
import android.view.LayoutInflater
import androidx.annotation.OptIn
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.R
import com.example.core.TimeFormatter
import com.example.data.local.TimelineTrackItemEntity
import com.example.data.model.AspectRatioPreset
import com.example.data.model.CutoutMotionEvaluator
import com.example.data.model.CutoutMotionPreset
import com.example.data.model.MediaType
import com.example.data.model.TrackType
import com.example.data.model.TransitionType
import com.example.data.model.VideoAdjustments
import com.example.media.PlaybackSnapshot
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
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.workspace.SlideshowSettings
import kotlin.math.abs

@OptIn(UnstableApi::class)
@Composable
fun VideoPreviewStage(
    exoPlayer: ExoPlayer,
    snapshot: PlaybackSnapshot,
    activeTrackItems: List<TimelineTrackItemEntity>,
    audioTrackItems: List<TimelineTrackItemEntity> = emptyList(),
    liveAdjustmentsOverride: VideoAdjustments?,
    liveLookOverride: com.example.data.model.ClipLookOverride? = null,
    aspectRatio: AspectRatioPreset,
    targetFps: Int,
    slideshowSettings: SlideshowSettings,
    clipCount: Int,
    isImporting: Boolean,
    onTogglePlayPause: () -> Unit,
    onStepFrame: (Int) -> Unit,
    onPreviousClip: () -> Unit,
    onNextClip: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleLoop: () -> Unit,
    onImportVideos: () -> Unit,
    onImportPhotos: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var fillCanvas by remember { mutableStateOf(false) }
    val activeClip = snapshot.activeClip
    val currentFrameNumber = ((snapshot.positionMs * targetFps) / 1000L).coerceAtLeast(0L)

    val activeFilterId = liveLookOverride?.filterId ?: activeClip?.filterId ?: "none"
    val activeFilterIntensity = liveLookOverride?.filterIntensity ?: activeClip?.filterIntensity ?: 1f
    val activeEffectId = liveLookOverride?.effectId ?: activeClip?.effectId ?: "none"
    val activeEffectIntensity = liveLookOverride?.effectIntensity ?: activeClip?.effectIntensity ?: 0.8f

    val baseAdjustments = liveAdjustmentsOverride
        ?: activeClip?.let { VideoAdjustments.fromClip(it) }
        ?: VideoAdjustments()

    val activeAdjustments = remember(
        baseAdjustments,
        activeFilterId,
        activeFilterIntensity,
        activeEffectId,
        activeEffectIntensity,
    ) {
        baseAdjustments.compositeWithLook(
            filterId = activeFilterId,
            filterIntensity = activeFilterIntensity,
            effectId = activeEffectId,
            effectIntensity = activeEffectIntensity,
        )
    }

    val motion3d = computeEffect3dMotion(
        effectId = activeEffectId,
        effectIntensity = activeEffectIntensity,
        playheadMs = snapshot.positionMs,
    )

    // Compute live crop zoom & translation
    val cropWidth = ((activeClip?.cropRight ?: 1f) - (activeClip?.cropLeft ?: 0f)).coerceIn(0.2f, 1f)
    val cropHeight = ((activeClip?.cropBottom ?: 1f) - (activeClip?.cropTop ?: 0f)).coerceIn(0.2f, 1f)
    val cropScale = maxOf(1f / cropWidth, 1f / cropHeight).coerceIn(1f, 3.5f)
    val cropCenterX = ((activeClip?.cropLeft ?: 0f) + (activeClip?.cropRight ?: 1f)) / 2f
    val cropCenterY = ((activeClip?.cropTop ?: 0f) + (activeClip?.cropBottom ?: 1f)) / 2f

    // Compute live transition transforms for all 12 pro transitions
    val transP = snapshot.activeTransitionProgress.coerceIn(0f, 1f)
    val invTrans = 1f - transP
    val transitionAlpha = when (snapshot.activeTransition) {
        TransitionType.DISSOLVE, TransitionType.FADE_BLACK -> transP
        TransitionType.FLIP_3D -> if (transP < 0.25f) transP * 4f else 1f
        else -> 1f
    }
    val transitionScale = when (snapshot.activeTransition) {
        TransitionType.ZOOM_IN -> 1.28f - (0.28f * transP)
        TransitionType.ZOOM_OUT -> 0.72f + (0.28f * transP)
        TransitionType.SPIN_BLUR -> 0.82f + (0.18f * transP)
        else -> 1f
    }
    val transitionOffsetXFraction = when (snapshot.activeTransition) {
        TransitionType.SLIDE_LEFT -> invTrans
        TransitionType.SLIDE_RIGHT -> -invTrans
        TransitionType.GLITCH_CUT -> if (invTrans > 0.05f) (if ((snapshot.positionMs / 40L) % 2L == 0L) 0.06f else -0.06f) * invTrans else 0f
        else -> 0f
    }
    val transitionOffsetYFraction = when (snapshot.activeTransition) {
        TransitionType.SLIDE_UP -> invTrans
        else -> 0f
    }
    val transitionRotZ = when (snapshot.activeTransition) {
        TransitionType.SPIN_BLUR -> -42f * invTrans
        else -> 0f
    }
    val transitionRotY = when (snapshot.activeTransition) {
        TransitionType.FLIP_3D -> 88f * invTrans
        else -> 0f
    }

    val flipX = if (activeAdjustments.flipHorizontal) -1f else 1f
    val flipY = if (activeAdjustments.flipVertical) -1f else 1f

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Canvas Viewport Box
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = NavySurface,
            border = BorderStroke(1.dp, NavyBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(236.dp)
                    .padding(10.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (clipCount == 0 && !isImporting) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 12.dp),
                    ) {
                        Text(
                            text = stringResource(id = R.string.media_empty_stage_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                        )
                        Text(
                            text = stringResource(id = R.string.media_empty_stage_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onImportVideos,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("stage_import_videos_button"),
                            ) {
                                Icon(Icons.Rounded.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(id = R.string.media_import_videos))
                            }
                            OutlinedButton(
                                onClick = onImportPhotos,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, ProGold.copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("stage_import_photos_button"),
                            ) {
                                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = ProGold, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(id = R.string.media_import_photos), color = ProGold)
                            }
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .height(214.dp)
                            .aspectRatio(aspectRatio.ratioFloat.coerceIn(0.54f, 1.85f))
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black)
                            .border(1.dp, ElectricBlue.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                            .clickable(onClick = onTogglePlayPause)
                            .testTag("video_preview_canvas"),
                        contentAlignment = Alignment.Center,
                    ) {
                        // Video or Photo Base Layer with Crop + 12 Transitions + 3D Perspective + Rotation + Flip + Opacity
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    alpha = (transitionAlpha * activeAdjustments.opacity).coerceIn(0f, 1f)
                                    rotationX = motion3d.rotationX
                                    rotationY = motion3d.rotationY + transitionRotY
                                    rotationZ = activeAdjustments.rotationDegrees + motion3d.rotationZ + transitionRotZ
                                    cameraDistance = 12f * density
                                    scaleX = cropScale * transitionScale * motion3d.scaleBoost * flipX
                                    scaleY = cropScale * transitionScale * motion3d.scaleBoost * flipY
                                    translationX = ((0.5f - cropCenterX) * size.width * cropScale) +
                                        ((transitionOffsetXFraction + motion3d.jitterXFraction) * size.width)
                                    translationY = ((0.5f - cropCenterY) * size.height * cropScale) +
                                        (transitionOffsetYFraction * size.height)
                                },
                        ) {
                            val isVideoActive = activeClip?.mediaType == MediaType.VIDEO.id
                            if (isVideoActive) {
                                AndroidView(
                                    factory = { ctx ->
                                        (LayoutInflater.from(ctx).inflate(
                                            R.layout.view_studio_player,
                                            null,
                                            false,
                                        ) as PlayerView).apply {
                                            player = exoPlayer
                                        }
                                    },
                                    update = { playerView ->
                                        playerView.player = exoPlayer
                                        playerView.resizeMode = if (fillCanvas) {
                                            AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                        } else {
                                            AspectRatioFrameLayout.RESIZE_MODE_FIT
                                        }
                                    },
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else if (activeClip != null) {
                                val kenBurnsScale = if (slideshowSettings.kenBurnsEnabled) {
                                    1.0f + (0.12f * snapshot.activeClipProgress)
                                } else 1.0f
                                val colorFilter = remember(activeAdjustments) {
                                    if (activeAdjustments.hasColorGrading) {
                                        ColorFilter.colorMatrix(activeAdjustments.toComposeColorMatrix())
                                    } else null
                                }
                                Crossfade(
                                    targetState = activeClip.uri,
                                    animationSpec = tween(
                                        durationMillis = if (slideshowSettings.crossfadeEnabled) 260 else 0
                                    ),
                                    label = "photo_slide_crossfade",
                                ) { uriString ->
                                    AsyncImage(
                                        model = Uri.parse(uriString),
                                        contentDescription = activeClip.displayName,
                                        contentScale = if (fillCanvas) ContentScale.Crop else ContentScale.Fit,
                                        colorFilter = colorFilter,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .then(
                                                if (activeAdjustments.blurRadius > 0.25f) {
                                                    Modifier.blur(activeAdjustments.blurRadius.dp)
                                                } else Modifier
                                            )
                                            .graphicsLayer {
                                                scaleX = kenBurnsScale
                                                scaleY = kenBurnsScale
                                            },
                                    )
                                }
                            }
                        }

                        // Phase 7 Live Effects, Filter Vignettes & Transition Overlays
                        VideoFxOverlayLayer(
                            filterId = activeFilterId,
                            filterIntensity = activeFilterIntensity,
                            effectId = activeEffectId,
                            effectIntensity = activeEffectIntensity,
                            playheadMs = snapshot.positionMs,
                            activeTransition = snapshot.activeTransition,
                            transitionProgress = transP,
                        )

                        // Active Overlay & Reel Cutout Media Track Items (non-cartoon)
                        val activeOverlays = activeTrackItems.filter {
                            it.trackType == TrackType.OVERLAY.id && !it.isCartoonLayer
                        }
                        if (activeOverlays.isNotEmpty()) {
                            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                                val stageW = maxWidth
                                val stageH = maxHeight
                                activeOverlays.forEach { overlay ->
                                    if (overlay.isReelCutout) {
                                        val motion = CutoutMotionPreset.fromId(overlay.cutoutMotionId)
                                        val anim = CutoutMotionEvaluator.evaluate(
                                            motion = motion,
                                            elapsedMs = (snapshot.positionMs - overlay.startMs).coerceAtLeast(0L),
                                            durationMs = overlay.durationMs.coerceAtLeast(300L),
                                        )
                                        val baseHeight = (stageH * 0.72f * overlay.scale.coerceIn(0.35f, 2.2f))
                                        val baseWidth = (stageW * 0.72f * overlay.scale.coerceIn(0.35f, 2.2f))
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .graphicsLayer {
                                                    alpha = anim.alpha.coerceIn(0f, 1f)
                                                    scaleX = anim.scaleMultiplier
                                                    scaleY = anim.scaleMultiplier
                                                    rotationZ = overlay.rotationDegrees + anim.extraRotationDeg
                                                    translationX = ((overlay.posX - 0.5f) + anim.offsetXFraction) * size.width
                                                    translationY = ((overlay.posY - 0.5f) + anim.offsetYFraction) * size.height
                                                },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            AsyncImage(
                                                model = Uri.parse(overlay.content),
                                                contentDescription = overlay.label,
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier
                                                    .size(width = baseWidth, height = baseHeight)
                                                    .testTag("preview_reel_cutout_${overlay.id}"),
                                            )
                                        }
                                    } else {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, ProGold.copy(alpha = 0.7f)),
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(10.dp)
                                                .size(width = 64.dp, height = 48.dp),
                                        ) {
                                            AsyncImage(
                                                model = Uri.parse(overlay.content),
                                                contentDescription = overlay.label,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Active Cartoon Video Maker Layers (Characters, Props, Speech Bubbles sorted by zOrder with AUD Lip-Sync)
                        val activeCartoonSpecs = remember(activeTrackItems) {
                            activeTrackItems
                                .filter { it.isCartoonLayer }
                                .mapNotNull { it.parsedCartoonSpec() }
                                .sortedBy { it.zOrder }
                        }
                        if (activeCartoonSpecs.isNotEmpty()) {
                            Canvas(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("preview_cartoon_layers_canvas"),
                            ) {
                                drawIntoCanvas { composeCanvas ->
                                    val native = composeCanvas.nativeCanvas
                                    activeCartoonSpecs.forEach { spec ->
                                        com.example.cartoon.CartoonRenderer.drawCartoonLayer(
                                            canvas = native,
                                            width = size.width,
                                            height = size.height,
                                            spec = spec,
                                            globalTimeMs = snapshot.positionMs,
                                            audioItems = audioTrackItems,
                                            isSelected = false,
                                        )
                                    }
                                }
                            }
                        }

                        // Active Sticker Track Items (Phase 6 Animated & Positioned, non-cartoon)
                        activeTrackItems.filter { it.trackType == TrackType.STICKER.id && !it.isCartoonLayer }.forEach { sticker ->
                            StyledAnimatedStickerLayer(
                                item = sticker,
                                playheadMs = snapshot.positionMs,
                            )
                        }

                        // Active Text & Subtitle Track Items (Phase 6 Fonts, Stroke, Shadow, BG & Animations, non-cartoon)
                        activeTrackItems.filter { it.trackType == TrackType.TEXT.id && !it.isCartoonLayer }.forEach { textItem ->
                            StyledAnimatedTextLayer(
                                item = textItem,
                                playheadMs = snapshot.positionMs,
                            )
                        }

                        // Top-left Ratio + Active Clip + Speed/Rev Indicator Pills
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(6.dp),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(5.dp),
                                color = NavyVoid.copy(alpha = 0.72f),
                            ) {
                                Text(
                                    text = aspectRatio.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ProGold,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                )
                            }
                            if (activeClip != null) {
                                Surface(
                                    shape = RoundedCornerShape(5.dp),
                                    color = NavyVoid.copy(alpha = 0.72f),
                                ) {
                                    Text(
                                        text = "${snapshot.activeClipIndex + 1}/$clipCount",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextPrimary,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                    )
                                }
                                if (activeClip.hasSpeedCurve) {
                                    Surface(
                                        shape = RoundedCornerShape(5.dp),
                                        color = ElectricBlueContainer.copy(alpha = 0.92f),
                                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.7f)),
                                    ) {
                                        Text(
                                            text = "CURVE · ${"%.2f".format(snapshot.activePlaybackSpeed)}x",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ElectricCyan,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                        )
                                    }
                                } else if (abs(activeClip.speed - 1f) > 0.04f) {
                                    Surface(
                                        shape = RoundedCornerShape(5.dp),
                                        color = ElectricBlueContainer.copy(alpha = 0.9f),
                                    ) {
                                        Text(
                                            text = "${"%.2f".format(activeClip.speed)}x",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ElectricBlueBright,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                                if (activeClip.isReversed) {
                                    Surface(
                                        shape = RoundedCornerShape(5.dp),
                                        color = ProGoldContainer.copy(alpha = 0.9f),
                                    ) {
                                        Text(
                                            text = "REV",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ProGold,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                        }

                        snapshot.playerError?.let { err ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = NavyVoid.copy(alpha = 0.88f),
                                border = BorderStroke(1.dp, StatusCrimson),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(8.dp),
                            ) {
                                Text(
                                    text = err,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StatusCrimson,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }

                if (isImporting) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = NavyVoid.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.6f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CircularProgressIndicator(
                                color = ElectricBlueBright,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = stringResource(id = R.string.media_importing_progress),
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary,
                            )
                        }
                    }
                }
            }
        }

        // Compact Pro Transport Bar with Frame-by-Frame Stepping (-1f / +1f)
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = NavyCard,
            border = BorderStroke(1.dp, NavyBorderSubtle),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = TimeFormatter.formatTimecodePrecise(snapshot.positionMs),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = ElectricBlueBright,
                        )
                        Surface(
                            shape = RoundedCornerShape(5.dp),
                            color = NavySurface,
                        ) {
                            Text(
                                text = "F$currentFrameNumber",
                                style = MaterialTheme.typography.labelSmall,
                                color = ProGold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Text(
                        text = TimeFormatter.formatTimecodePrecise(snapshot.totalDurationMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onToggleMute,
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("preview_mute_button"),
                        ) {
                            Icon(
                                imageVector = if (snapshot.isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = stringResource(id = R.string.cd_toggle_mute),
                                tint = if (snapshot.isMuted) StatusCrimson else TextSecondary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        IconButton(
                            onClick = { fillCanvas = !fillCanvas },
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("preview_scale_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AspectRatio,
                                contentDescription = stringResource(id = R.string.cd_toggle_scale),
                                tint = if (fillCanvas) ProGold else TextSecondary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        IconButton(
                            onClick = onPreviousClip,
                            enabled = clipCount > 0,
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("preview_prev_clip_button"),
                        ) {
                            Icon(
                                Icons.Rounded.SkipPrevious,
                                contentDescription = stringResource(id = R.string.cd_prev_clip),
                                tint = if (clipCount > 0) TextSecondary else TextMuted,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        IconButton(
                            onClick = { onStepFrame(-1) },
                            enabled = clipCount > 0,
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("preview_prev_frame_button"),
                        ) {
                            Icon(
                                Icons.Rounded.ChevronLeft,
                                contentDescription = "Previous frame",
                                tint = if (clipCount > 0) ProGold else TextMuted,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(if (clipCount > 0) ElectricBlue else NavySurface)
                                .clickable(enabled = clipCount > 0, onClick = onTogglePlayPause)
                                .testTag("preview_play_pause_button"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (snapshot.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = stringResource(id = R.string.cd_play_pause),
                                tint = if (clipCount > 0) Color.White else TextMuted,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                        IconButton(
                            onClick = { onStepFrame(1) },
                            enabled = clipCount > 0,
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("preview_next_frame_button"),
                        ) {
                            Icon(
                                Icons.Rounded.ChevronRight,
                                contentDescription = "Next frame",
                                tint = if (clipCount > 0) ProGold else TextMuted,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        IconButton(
                            onClick = onNextClip,
                            enabled = clipCount > 0,
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("preview_next_clip_button"),
                        ) {
                            Icon(
                                Icons.Rounded.SkipNext,
                                contentDescription = stringResource(id = R.string.cd_next_clip),
                                tint = if (clipCount > 0) TextSecondary else TextMuted,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(5.dp),
                            color = if (fillCanvas) ProGoldContainer else ElectricBlueContainer,
                        ) {
                            Text(
                                text = if (fillCanvas) "FILL" else "FIT",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (fillCanvas) ProGold else ElectricBlueBright,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                            )
                        }
                        IconButton(
                            onClick = onToggleLoop,
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("preview_loop_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Repeat,
                                contentDescription = stringResource(id = R.string.cd_toggle_loop),
                                tint = if (snapshot.isLooping) ElectricBlueBright else TextMuted,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
