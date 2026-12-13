package com.example.cartoon

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.Composition
import com.example.core.ExportResolution
import com.example.data.local.ExportRecordEntity
import com.example.data.local.MediaClipEntity
import com.example.data.local.TimelineTrackItemEntity
import com.example.data.model.AspectRatioPreset
import com.example.data.model.MediaType
import com.example.data.repository.ProjectRepository
import com.example.media.ImportedMediaAsset
import com.example.media.export.ExportDimensions
import com.example.media.export.ExportFormat
import com.example.media.export.ExportMediaStoreHelper
import com.example.media.export.ExportQualityPreset
import com.example.media.export.ExportSettings
import com.example.media.export.OutroConfig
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
 * PHASE 10: Cartoon Studio MP4 Export Configuration.
 * Supports 9:16, 16:9, 1:1; 720p, 1080p, 1440p; 30/60 FPS; and always enforces
 * the mandatory 3-second (3000 ms) NCC PRO · ARIF SKP branded outro clip at video end.
 */
data class CartoonExportConfig(
    val aspectRatio: AspectRatioPreset = AspectRatioPreset.RATIO_9_16,
    val resolution: ExportResolution = ExportResolution.FHD_1080P,
    val fps: Int = 30,
    val outroConfig: OutroConfig = OutroConfig.defaultConfig(),
) {
    /** Mandatory 3-second branded outro ("NCC PRO · ARIF SKP"), permanently locked enabled. */
    val enforcedOutro: OutroConfig
        get() = outroConfig.enforced()

    val outroDurationSeconds: Int
        get() = OutroConfig.MANDATORY_DURATION_SECONDS

    val targetSubFolder: String
        get() = CARTOON_EXPORT_SUBFOLDER

    val targetDisplayPath: String
        get() = CARTOON_EXPORT_DISPLAY_PATH

    fun resolveDimensions(): ExportDimensions = toExportSettings().resolveOutputDimensions()

    fun totalOutputDurationMs(sceneDurationMs: Long): Long {
        val safeScene = sceneDurationMs.coerceAtLeast(1_000L)
        return safeScene + OutroConfig.MANDATORY_DURATION_MS
    }

    fun toExportSettings(): ExportSettings {
        val safeResolution = when (resolution) {
            ExportResolution.HD_720P,
            ExportResolution.FHD_1080P,
            ExportResolution.QHD_2K,
            -> resolution
            else -> ExportResolution.FHD_1080P
        }
        val safeAspect = when (aspectRatio) {
            AspectRatioPreset.RATIO_9_16,
            AspectRatioPreset.RATIO_16_9,
            AspectRatioPreset.RATIO_1_1,
            -> aspectRatio
            else -> AspectRatioPreset.RATIO_9_16
        }
        val safeFps = if (fps >= 60) 60 else 30
        val bitrate = ExportSettings.recommendedVideoBitrateMbps(
            resolution = safeResolution,
            fps = safeFps,
            quality = ExportQualityPreset.HIGH,
            format = ExportFormat.MP4_H264_AAC,
        )
        return ExportSettings(
            resolution = safeResolution,
            fps = safeFps,
            videoBitrateMbps = bitrate,
            audioBitrateKbps = 192,
            qualityPreset = ExportQualityPreset.HIGH,
            format = ExportFormat.MP4_H264_AAC,
            useHardwareEncoder = true,
            aspectRatio = safeAspect,
            autoSaveToGallery = true,
            outroConfig = enforcedOutro,
        )
    }

    companion object {
        const val CARTOON_EXPORT_SUBFOLDER = "NCCPRO/CartoonStudio"
        const val CARTOON_EXPORT_DISPLAY_PATH = "Movies/NCCPRO/CartoonStudio"

        val supportedAspectRatios: List<AspectRatioPreset> = listOf(
            AspectRatioPreset.RATIO_9_16,
            AspectRatioPreset.RATIO_16_9,
            AspectRatioPreset.RATIO_1_1,
        )

        val supportedResolutions: List<ExportResolution> = listOf(
            ExportResolution.HD_720P,
            ExportResolution.FHD_1080P,
            ExportResolution.QHD_2K,
        )

        val supportedFrameRates: List<Int> = listOf(30, 60)
    }
}

sealed class CartoonExportUiState {
    data object Idle : CartoonExportUiState()

    data class Preparing(val stageLabel: String) : CartoonExportUiState()

    data class Exporting(
        val percent: Int,
        val stageLabel: String,
    ) : CartoonExportUiState()

    data class Completed(
        val fileName: String,
        val savedFolderPath: String,
        val outputUri: String,
        val galleryUri: String,
        val durationMs: Long,
        val fileSizeBytes: Long,
        val width: Int,
        val height: Int,
        val includesMandatoryOutro: Boolean = true,
    ) : CartoonExportUiState()

    data class Error(val message: String) : CartoonExportUiState()
}

/**
 * PHASE 10: Real Media3 MP4 Cartoon Export Engine.
 *
 * Syncs the Cartoon Studio scene (procedural or custom image/video background + all visible
 * cartoon layers + animations + speech bubbles + project audio tracks) into the NCC PRO
 * timeline and renders an MP4 via [VideoRenderer] with the mandatory 3s NCC PRO · ARIF SKP
 * outro appended at the end, saving directly to `Movies/NCCPRO/CartoonStudio`.
 */
class CartoonExporter(
    private val context: Context,
    private val projectRepository: ProjectRepository,
) {
    private val appContext = context.applicationContext
    private var activeRenderer: VideoRenderer? = null

    suspend fun exportCartoonScene(
        projectId: Long,
        projectTitle: String,
        scene: CartoonSceneSpec,
        customBgAsset: ImportedMediaAsset?,
        existingClips: List<MediaClipEntity>,
        backgroundDirty: Boolean,
        config: CartoonExportConfig,
        onStateChange: (CartoonExportUiState) -> Unit,
    ): CartoonExportUiState {
        val exportSettings = config.toExportSettings()
        val dims = exportSettings.resolveOutputDimensions()

        onStateChange(CartoonExportUiState.Preparing("Syncing Cartoon Studio layers & background…"))

        return try {
            val bgAsset: ImportedMediaAsset? = withContext(Dispatchers.IO) {
                when {
                    scene.backgroundStyle == CartoonBackgroundStyle.CUSTOM_MEDIA && customBgAsset != null -> {
                        if (customBgAsset.mediaType == MediaType.PHOTO) {
                            customBgAsset.copy(durationMs = scene.durationMs)
                        } else {
                            customBgAsset
                        }
                    }
                    backgroundDirty || existingClips.isEmpty() -> {
                        val safeStyle = if (scene.backgroundStyle == CartoonBackgroundStyle.CUSTOM_MEDIA) {
                            CartoonBackgroundStyle.VILLAGE_HILLS
                        } else {
                            scene.backgroundStyle
                        }
                        val bgFile = CartoonRenderer.renderBackgroundBitmapToFile(
                            context = appContext,
                            projectId = projectId,
                            style = safeStyle,
                            width = dims.width,
                            height = dims.height,
                        )
                        ImportedMediaAsset(
                            uri = Uri.fromFile(bgFile).toString(),
                            displayName = "Cartoon · ${safeStyle.label}",
                            mediaType = MediaType.PHOTO,
                            durationMs = scene.durationMs,
                            width = dims.width,
                            height = dims.height,
                            rotationDegrees = 0,
                            fileSizeBytes = bgFile.length(),
                            hasAudio = false,
                        )
                    }
                    else -> null
                }
            }

            // Persist all visible layers in strict z-order and update project specs to match export config
            val visibleLayers = scene.layers
                .filter { it.isVisible }
                .sortedBy { it.zOrder }

            projectRepository.saveCartoonSceneToTimeline(
                projectId = projectId,
                backgroundAsset = bgAsset,
                replaceFirstClipWithBackground = backgroundDirty && existingClips.isNotEmpty(),
                cartoonLayers = visibleLayers,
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
                scene.durationMs,
                clipsSnapshot.sumOf { it.durationMs },
            ).coerceAtLeast(1_000L)

            val renderSnapshot = RenderInputSnapshot(
                projectId = projectId,
                projectTitle = "${projectTitle.ifBlank { "Cartoon Studio" }}_${scene.name}",
                clips = clipsSnapshot,
                trackItems = tracksSnapshot,
                totalDurationMs = timelineDurationMs,
            )

            onStateChange(CartoonExportUiState.Exporting(5, "Encoding MP4 (${dims.label} · ${exportSettings.fps} FPS)…"))

            val renderer = VideoRenderer(appContext)
            activeRenderer = renderer

            val renderOutcome = suspendCancellableCoroutine<Result<RenderCompletionInfo>> { cont ->
                cont.invokeOnCancellation {
                    renderer.cancelRender()
                }
                // Launch Media3 Transformer via VideoRenderer on a coroutine bridge
                val callback = object : RenderProgressCallback {
                    override fun onStageChanged(stageLabel: String, progressFraction: Float) {
                        val pct = (progressFraction * 100f).toInt().coerceIn(0, 99)
                        onStateChange(CartoonExportUiState.Exporting(pct, stageLabel))
                    }

                    override fun onProgress(percent: Int, stageLabel: String) {
                        onStateChange(CartoonExportUiState.Exporting(percent.coerceIn(0, 99), stageLabel))
                    }

                    override fun onCompleted(info: RenderCompletionInfo) {
                        if (cont.isActive) cont.resume(Result.success(info))
                    }

                    override fun onError(message: String, cause: Throwable?) {
                        if (cont.isActive) cont.resume(Result.failure(cause ?: IllegalStateException(message)))
                    }
                }

                // Start render via helper suspend call below; cannot call suspend inside non-suspend lambda
                // so we use startRenderAsync bridge
                startRenderBridge(renderer, renderSnapshot, exportSettings, callback)
            }

            activeRenderer = null

            renderOutcome.fold(
                onSuccess = { info ->
                    onStateChange(CartoonExportUiState.Exporting(98, "Saving to ${config.targetDisplayPath}…"))
                    val galleryUri = ExportMediaStoreHelper.saveVideoToGallery(
                        context = appContext,
                        sourceFile = info.outputFile,
                        displayName = info.outputFileName,
                        relativeSubFolder = config.targetSubFolder,
                    ).getOrDefault("")

                    val record = ExportRecordEntity(
                        projectId = projectId,
                        projectTitle = projectTitle.ifBlank { "Cartoon Studio" },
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

                    val completed = CartoonExportUiState.Completed(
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
                    val errMsg = err.message?.takeIf { it.isNotBlank() } ?: "Cartoon MP4 export failed."
                    val errorState = CartoonExportUiState.Error(errMsg)
                    onStateChange(errorState)
                    errorState
                },
            )
        } catch (t: Throwable) {
            activeRenderer = null
            val errorState = CartoonExportUiState.Error(t.message ?: "Unable to export Cartoon Studio video.")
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
        config: CartoonExportConfig,
    ): Composition {
        val renderer = VideoRenderer(appContext)
        return renderer.buildCompositionForVerification(
            orderedClips = clips,
            trackItems = trackItems,
            settings = config.toExportSettings(),
        )
    }
}
