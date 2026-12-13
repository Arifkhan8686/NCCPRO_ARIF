package com.example.threed

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.Composition
import com.example.data.local.ExportRecordEntity
import com.example.data.local.MediaClipEntity
import com.example.data.local.TimelineTrackItemEntity
import com.example.data.model.MediaType
import com.example.data.repository.ProjectRepository
import com.example.media.ImportedMediaAsset
import com.example.media.export.ExportMediaStoreHelper
import com.example.media.export.ExportSettings
import com.example.media.export.RenderCompletionInfo
import com.example.media.export.RenderInputSnapshot
import com.example.media.export.RenderProgressCallback
import com.example.media.export.VideoRenderer
import kotlin.coroutines.resume
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

/**
 * PHASE 14 & 15: Real Media3 MP4 3D Cartoon Animation Export Engine.
 *
 * - Renders real MP4 video at 720p, 1080p, or 1440p; 30 or 60 FPS; 9:16, 16:9, or 1:1.
 * - Includes all visible 3D characters, 3D objects, custom .GLB/.GLTF models, 3D environments,
 *   lighting, shadows, Phase 12 materials & shaders (Matte/Glossy/Metallic/Transparent, Cartoon,
 *   Toon, Outline, Soft Shadows, AO), camera animations, facial expressions, audio lip-sync,
 *   project audio tracks, and timeline animations.
 * - Permanently appends the mandatory 3-second (3000 ms) branded outro ("NCC PRO · ARIF SKP")
 *   at the end of every exported video.
 * - Saves exported MP4 files to `Movies/NCCPRO/3DStudio/` via Scoped Storage MediaStore.
 */
class Cartoon3DExporter(
    private val context: Context,
    private val projectRepository: ProjectRepository,
) {
    private val appContext = context.applicationContext
    private var activeRenderer: VideoRenderer? = null

    suspend fun exportThreeDScene(
        projectId: Long,
        projectTitle: String,
        layers: List<ThreeDLayerSpec>,
        sceneConfig: ThreeDSceneConfig,
        sceneDurationMs: Long,
        existingClips: List<MediaClipEntity>,
        config: Cartoon3DExportConfig,
        onStateChange: (Cartoon3DExportUiState) -> Unit,
    ): Cartoon3DExportUiState {
        val exportSettings = config.toExportSettings()
        val dims = exportSettings.resolveOutputDimensions()
        val safeDurationMs = sceneDurationMs.coerceAtLeast(1_000L)

        onStateChange(Cartoon3DExportUiState.Preparing("Syncing 3D scene, shaders & lighting…"))

        return try {
            val isGeneratedStageClip = existingClips.firstOrNull()?.displayName?.startsWith("3D Stage ·") == true
            val shouldRenderStageBackdrop = existingClips.isEmpty() || isGeneratedStageClip

            val bgAsset: ImportedMediaAsset? = if (shouldRenderStageBackdrop) {
                withContext(Dispatchers.IO) {
                    val stageFile = Cartoon3DRenderer.renderStageBackdropPng(
                        context = appContext,
                        projectId = projectId,
                        sceneConfig = sceneConfig,
                        width = dims.width,
                        height = dims.height,
                    )
                    ImportedMediaAsset(
                        uri = Uri.fromFile(stageFile).toString(),
                        displayName = "3D Stage · ${sceneConfig.environmentPreset.label}",
                        mediaType = MediaType.PHOTO,
                        durationMs = safeDurationMs,
                        width = dims.width,
                        height = dims.height,
                        rotationDegrees = 0,
                        fileSizeBytes = stageFile.length(),
                        hasAudio = false,
                    )
                }
            } else {
                null
            }

            val syncedLayers = layers
                .filter { it.isVisible }
                .sortedBy { it.zOrder }
                .mapIndexed { idx, layer ->
                    val clampedStart = layer.startMs.coerceIn(0L, (safeDurationMs - 500L).coerceAtLeast(0L))
                    val maxDur = (safeDurationMs - clampedStart).coerceAtLeast(500L)
                    layer.copy(
                        zOrder = idx,
                        startMs = clampedStart,
                        durationMs = layer.durationMs.coerceIn(500L, maxDur),
                        sceneConfig = sceneConfig.copy(
                            showBackdrop = if (existingClips.isNotEmpty() && !isGeneratedStageClip) {
                                sceneConfig.showBackdrop
                            } else {
                                false
                            },
                        ),
                    )
                }

            projectRepository.saveThreeDSceneToTimeline(
                projectId = projectId,
                backgroundAsset = bgAsset,
                replaceFirstClipWithBackground = isGeneratedStageClip && existingClips.isNotEmpty(),
                threeDLayers = syncedLayers,
            )
            projectRepository.updateProjectSpecs(
                projectId = projectId,
                aspectRatio = exportSettings.aspectRatio,
                targetFps = exportSettings.fps,
                targetResolution = exportSettings.resolution.shortLabel,
            )

            val clipsSnapshot = projectRepository.getClipsSnapshot(projectId)
            val tracksSnapshot = projectRepository.getTrackItemsSnapshot(projectId)
            val timelineDurationMs = maxOf(
                safeDurationMs,
                clipsSnapshot.sumOf { it.durationMs },
            ).coerceAtLeast(1_000L)

            val renderSnapshot = RenderInputSnapshot(
                projectId = projectId,
                projectTitle = "${projectTitle.ifBlank { "3D Cartoon Studio" }}_3D",
                clips = clipsSnapshot,
                trackItems = tracksSnapshot,
                totalDurationMs = timelineDurationMs,
            )

            onStateChange(
                Cartoon3DExportUiState.Exporting(
                    percent = 5,
                    stageLabel = "Rendering 3D MP4 (${dims.label} · ${exportSettings.fps} FPS)…",
                )
            )

            val renderer = VideoRenderer(appContext)
            activeRenderer = renderer

            val renderOutcome = suspendCancellableCoroutine<Result<RenderCompletionInfo>> { cont ->
                cont.invokeOnCancellation {
                    renderer.cancelRender()
                }
                val callback = object : RenderProgressCallback {
                    override fun onStageChanged(stageLabel: String, progressFraction: Float) {
                        val pct = (progressFraction * 100f).toInt().coerceIn(0, 99)
                        onStateChange(Cartoon3DExportUiState.Exporting(pct, stageLabel))
                    }

                    override fun onProgress(percent: Int, stageLabel: String) {
                        onStateChange(Cartoon3DExportUiState.Exporting(percent.coerceIn(0, 99), stageLabel))
                    }

                    override fun onCompleted(info: RenderCompletionInfo) {
                        if (cont.isActive) cont.resume(Result.success(info))
                    }

                    override fun onError(message: String, cause: Throwable?) {
                        if (cont.isActive) cont.resume(Result.failure(cause ?: IllegalStateException(message)))
                    }
                }
                startRenderBridge(renderer, renderSnapshot, exportSettings, callback)
            }

            activeRenderer = null

            renderOutcome.fold(
                onSuccess = { info ->
                    onStateChange(Cartoon3DExportUiState.Exporting(98, "Saving to ${config.targetDisplayPath}…"))
                    val galleryUri = ExportMediaStoreHelper.saveVideoToGallery(
                        context = appContext,
                        sourceFile = info.outputFile,
                        displayName = info.outputFileName,
                        relativeSubFolder = config.targetSubFolder,
                    ).getOrDefault("")

                    val record = ExportRecordEntity(
                        projectId = projectId,
                        projectTitle = projectTitle.ifBlank { "3D Cartoon Studio" },
                        outputFileName = info.outputFileName,
                        outputUri = info.outputUriString,
                        resolution = exportSettings.resolution.shortLabel,
                        fps = exportSettings.fps,
                        bitrateMbps = exportSettings.videoBitrateMbps,
                        durationMs = info.durationMs,
                        fileSizeBytes = info.fileSizeBytes,
                        codecLabel = exportSettings.format.codecBadge,
                        audioBitrateKbps = exportSettings.audioBitrateKbps,
                        qualityPreset = exportSettings.qualityPreset.label,
                        status = "completed",
                        savedToGalleryUri = galleryUri,
                        aspectRatio = exportSettings.aspectRatio.label,
                    )
                    projectRepository.insertExportRecord(record)

                    val completed = Cartoon3DExportUiState.Completed(
                        fileName = info.outputFileName,
                        savedFolderPath = config.targetDisplayPath,
                        outputUri = info.outputUriString,
                        galleryUri = galleryUri,
                        durationMs = info.durationMs,
                        fileSizeBytes = info.fileSizeBytes,
                        width = info.width,
                        height = info.height,
                        includesMandatoryOutro = true,
                    )
                    onStateChange(completed)
                    completed
                },
                onFailure = { err ->
                    val errMsg = err.message?.takeIf { it.isNotBlank() } ?: "3D MP4 export failed."
                    val errorState = Cartoon3DExportUiState.Error(errMsg)
                    onStateChange(errorState)
                    errorState
                },
            )
        } catch (t: Throwable) {
            activeRenderer = null
            val errorState = Cartoon3DExportUiState.Error(t.message ?: "Unable to export 3D Studio video.")
            onStateChange(errorState)
            errorState
        }
    }

    private fun startRenderBridge(
        renderer: VideoRenderer,
        snapshot: RenderInputSnapshot,
        settings: ExportSettings,
        callback: RenderProgressCallback,
    ) {
        val bridgeScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        bridgeScope.launch {
            renderer.startRender(
                input = snapshot,
                settings = settings,
                callback = callback,
            )
        }
    }

    fun cancel() {
        activeRenderer?.cancelRender()
        activeRenderer = null
    }

    @OptIn(UnstableApi::class)
    fun buildVerificationComposition(
        clips: List<MediaClipEntity>,
        trackItems: List<TimelineTrackItemEntity>,
        config: Cartoon3DExportConfig,
    ): Composition {
        val renderer = VideoRenderer(appContext)
        return renderer.buildCompositionForVerification(
            orderedClips = clips,
            trackItems = trackItems,
            settings = config.toExportSettings(),
        )
    }
}
