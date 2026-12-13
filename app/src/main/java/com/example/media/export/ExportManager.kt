package com.example.media.export

import android.content.Context
import android.content.Intent
import com.example.core.DeviceCapabilities
import com.example.core.ExportResolution
import com.example.data.local.ExportRecordEntity
import com.example.data.model.AspectRatioPreset
import com.example.data.repository.ProjectRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

sealed interface ExportJobState {
    data object Idle : ExportJobState

    data class Running(
        val projectId: Long,
        val projectTitle: String,
        val settings: ExportSettings,
        val progressPercent: Int,
        val stageLabel: String,
        val elapsedMs: Long,
        val isIndeterminate: Boolean = false,
    ) : ExportJobState

    data class Paused(
        val projectId: Long,
        val projectTitle: String,
        val settings: ExportSettings,
        val pausedAtPercent: Int,
        val note: String = "Hardware encoder paused cleanly to preserve device resources. Tap Resume to continue rendering.",
    ) : ExportJobState

    data class Completed(
        val record: ExportRecordEntity,
        val settings: ExportSettings,
        val width: Int,
        val height: Int,
        val elapsedMs: Long,
        val isSavingToGallery: Boolean = false,
        val galleryFeedback: String? = null,
    ) : ExportJobState

    data class Cancelled(
        val projectId: Long,
        val projectTitle: String,
        val settings: ExportSettings,
    ) : ExportJobState

    data class Failed(
        val projectId: Long,
        val projectTitle: String,
        val settings: ExportSettings,
        val errorMessage: String,
        val failedRecordId: Long? = null,
    ) : ExportJobState
}

/**
 * Application-scoped Export Manager orchestrating real Media3 Transformer renders,
 * background foreground service notifications, storage/memory preflight checks,
 * Room export history logging, Gallery MediaStore saving, Open/Share intents,
 * cancellation, pause/resume recovery, and failed export retries.
 */
class ExportManager(
    private val appContext: Context,
    private val projectRepository: ProjectRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val renderer = VideoRenderer(appContext)

    private val _jobState = MutableStateFlow<ExportJobState>(ExportJobState.Idle)
    val jobState: StateFlow<ExportJobState> = _jobState.asStateFlow()

    private var activeExportJob: Job? = null
    private var elapsedTimerJob: Job? = null
    private var lastPausedOrFailedSnapshot: Pair<Long, ExportSettings>? = null
    private var lastNotificationUpdateMs: Long = 0L

    fun isExportRunning(): Boolean = _jobState.value is ExportJobState.Running

    fun startExport(
        projectId: Long,
        requestedSettings: ExportSettings,
    ) {
        if (_jobState.value is ExportJobState.Running) return

        val capabilities = DeviceCapabilities.queryExportCapabilities()
        val settings = requestedSettings
            .copy(outroConfig = requestedSettings.outroConfig.enforced())
            .clampToDeviceCapabilities(capabilities)
        lastPausedOrFailedSnapshot = projectId to settings

        activeExportJob?.cancel()
        activeExportJob = scope.launch {
            val project = projectRepository.getProjectSnapshot(projectId)
            val clips = projectRepository.getClipsSnapshot(projectId)
            val trackItems = projectRepository.getTrackItemsSnapshot(projectId)

            if (project == null) {
                _jobState.value = ExportJobState.Failed(
                    projectId = projectId,
                    projectTitle = "Project #$projectId",
                    settings = settings,
                    errorMessage = "Project could not be loaded. It may have been deleted.",
                )
                return@launch
            }

            if (clips.isEmpty()) {
                _jobState.value = ExportJobState.Failed(
                    projectId = projectId,
                    projectTitle = project.title,
                    settings = settings,
                    errorMessage = "Import at least one video or photo clip to your timeline before exporting.",
                )
                return@launch
            }

            val totalTimelineDurationMs = maxOf(
                clips.sumOf { it.durationMs.coerceAtLeast(300L) },
                project.durationMs,
            )
            val totalExportDurationMs = settings.totalExportDurationMs(totalTimelineDurationMs)
            val estimatedBytes = settings.estimateFileSizeBytes(totalTimelineDurationMs)
            val preflight = ExportSettings.checkStorageAndMemory(appContext, estimatedBytes)
            if (!preflight.hasEnoughStorage) {
                val msg = preflight.warningMessage ?: "Insufficient free storage to export this video."
                val failedId = logFailedRecord(project.id, project.title, settings, totalExportDurationMs, msg)
                _jobState.value = ExportJobState.Failed(
                    projectId = project.id,
                    projectTitle = project.title,
                    settings = settings,
                    errorMessage = msg,
                    failedRecordId = failedId,
                )
                return@launch
            }

            val startWallMs = System.currentTimeMillis()
            _jobState.value = ExportJobState.Running(
                projectId = project.id,
                projectTitle = project.title,
                settings = settings,
                progressPercent = 2,
                stageLabel = "Preparing multi-track timeline…",
                elapsedMs = 0L,
                isIndeterminate = true,
            )

            ExportForegroundService.startOrUpdate(
                context = appContext,
                title = "Exporting ${project.title}",
                stage = "Preparing multi-track timeline…",
                progress = 2,
                indeterminate = true,
            )
            startElapsedTicker(startWallMs)

            val renderInput = RenderInputSnapshot(
                projectId = project.id,
                projectTitle = project.title,
                clips = clips,
                trackItems = trackItems,
                totalDurationMs = totalTimelineDurationMs,
            )

            renderer.startRender(
                input = renderInput,
                settings = settings,
                callback = object : RenderProgressCallback {
                    override fun onStageChanged(stageLabel: String, progressFraction: Float) {
                        val current = _jobState.value
                        if (current !is ExportJobState.Running) return
                        val pct = (progressFraction * 100f).toInt().coerceIn(current.progressPercent, 99)
                        _jobState.value = current.copy(
                            progressPercent = pct,
                            stageLabel = stageLabel,
                            isIndeterminate = pct < 15,
                        )
                        pushNotificationThrottled(project.title, stageLabel, pct, pct < 15)
                    }

                    override fun onProgress(percent: Int, stageLabel: String) {
                        val current = _jobState.value
                        if (current !is ExportJobState.Running) return
                        val clamped = percent.coerceIn(current.progressPercent, 100)
                        _jobState.value = current.copy(
                            progressPercent = clamped,
                            stageLabel = stageLabel,
                            isIndeterminate = false,
                        )
                        pushNotificationThrottled(project.title, stageLabel, clamped, false)
                    }

                    override fun onCompleted(info: RenderCompletionInfo) {
                        stopElapsedTicker()
                        ExportForegroundService.stop(appContext)
                        val elapsedMs = (System.currentTimeMillis() - startWallMs).coerceAtLeast(100L)

                        scope.launch {
                            var galleryUri = ""
                            var galleryMessage: String? = null
                            if (settings.autoSaveToGallery) {
                                val saved = ExportMediaStoreHelper.saveVideoToGallery(
                                    context = appContext,
                                    sourceFile = info.outputFile,
                                    displayName = info.outputFileName,
                                )
                                saved.onSuccess { uriStr ->
                                    galleryUri = uriStr
                                    galleryMessage = "Saved to Gallery (Movies/NCC Pro)"
                                }.onFailure { err ->
                                    galleryMessage = "Export ready in app library (Gallery save skipped: ${err.message})"
                                }
                            }

                            val record = ExportRecordEntity(
                                projectId = project.id,
                                projectTitle = project.title,
                                outputFileName = info.outputFileName,
                                outputUri = info.outputUriString,
                                resolution = settings.resolution.shortLabel,
                                fps = settings.fps,
                                bitrateMbps = settings.videoBitrateMbps,
                                durationMs = info.durationMs,
                                fileSizeBytes = info.fileSizeBytes,
                                exportedAtMs = System.currentTimeMillis(),
                                codecLabel = settings.format.codecBadge,
                                audioBitrateKbps = settings.audioBitrateKbps,
                                qualityPreset = settings.qualityPreset.label,
                                status = "completed",
                                errorMessage = "",
                                savedToGalleryUri = galleryUri,
                                aspectRatio = settings.aspectRatio.id,
                            )
                            val insertedId = projectRepository.insertExportRecord(record)
                            _jobState.value = ExportJobState.Completed(
                                record = record.copy(id = insertedId),
                                settings = settings,
                                width = info.width,
                                height = info.height,
                                elapsedMs = elapsedMs,
                                galleryFeedback = galleryMessage,
                            )
                        }
                    }

                    override fun onError(message: String, cause: Throwable?) {
                        stopElapsedTicker()
                        ExportForegroundService.stop(appContext)
                        scope.launch {
                            val failedId = logFailedRecord(
                                projectId = project.id,
                                projectTitle = project.title,
                                settings = settings,
                                durationMs = totalExportDurationMs,
                                errorMessage = message,
                            )
                            _jobState.value = ExportJobState.Failed(
                                projectId = project.id,
                                projectTitle = project.title,
                                settings = settings,
                                errorMessage = message,
                                failedRecordId = failedId,
                            )
                        }
                    }
                },
            )
        }
    }

    /**
     * Releases hardware MediaCodec cleanly and preserves export configuration for instant Resume.
     */
    fun pauseExport() {
        val current = _jobState.value as? ExportJobState.Running ?: return
        stopElapsedTicker()
        renderer.cancelRender()
        activeExportJob?.cancel()
        ExportForegroundService.stop(appContext)
        lastPausedOrFailedSnapshot = current.projectId to current.settings
        _jobState.value = ExportJobState.Paused(
            projectId = current.projectId,
            projectTitle = current.projectTitle,
            settings = current.settings,
            pausedAtPercent = current.progressPercent,
        )
    }

    fun resumeExport() {
        val paused = _jobState.value as? ExportJobState.Paused ?: return
        startExport(paused.projectId, paused.settings)
    }

    fun cancelExport() {
        val current = _jobState.value
        stopElapsedTicker()
        renderer.cancelRender()
        activeExportJob?.cancel()
        ExportForegroundService.stop(appContext)
        when (current) {
            is ExportJobState.Running -> {
                _jobState.value = ExportJobState.Cancelled(
                    projectId = current.projectId,
                    projectTitle = current.projectTitle,
                    settings = current.settings,
                )
            }
            is ExportJobState.Paused -> {
                _jobState.value = ExportJobState.Cancelled(
                    projectId = current.projectId,
                    projectTitle = current.projectTitle,
                    settings = current.settings,
                )
            }
            else -> _jobState.value = ExportJobState.Idle
        }
    }

    fun resetState() {
        if (_jobState.value !is ExportJobState.Running) {
            _jobState.value = ExportJobState.Idle
        }
    }

    fun saveCompletedToGallery(record: ExportRecordEntity, onResult: ((Result<String>) -> Unit)? = null) {
        scope.launch {
            val currentCompleted = _jobState.value as? ExportJobState.Completed
            if (currentCompleted?.record?.id == record.id) {
                _jobState.value = currentCompleted.copy(isSavingToGallery = true, galleryFeedback = null)
            }

            val parsedPath = android.net.Uri.parse(record.outputUri).path
            val file = parsedPath?.let { File(it) }
            val result = if (file != null && file.exists()) {
                ExportMediaStoreHelper.saveVideoToGallery(appContext, file, record.outputFileName)
            } else {
                Result.failure(IllegalStateException("Exported MP4 file was not found on device storage."))
            }

            result.onSuccess { galleryUri ->
                projectRepository.updateExportGalleryUri(record.id, galleryUri)
                val updated = _jobState.value as? ExportJobState.Completed
                if (updated?.record?.id == record.id) {
                    _jobState.value = updated.copy(
                        record = updated.record.copy(savedToGalleryUri = galleryUri),
                        isSavingToGallery = false,
                        galleryFeedback = "Saved to Gallery (Movies/NCC Pro)",
                    )
                }
            }.onFailure { err ->
                val updated = _jobState.value as? ExportJobState.Completed
                if (updated?.record?.id == record.id) {
                    _jobState.value = updated.copy(
                        isSavingToGallery = false,
                        galleryFeedback = "Could not save to Gallery: ${err.message}",
                    )
                }
            }
            onResult?.invoke(result)
        }
    }

    fun retryFailedRecord(record: ExportRecordEntity) {
        val reconstructed = ExportSettings(
            resolution = ExportResolution.fromId(record.resolution),
            fps = record.fps.coerceIn(24, 60),
            videoBitrateMbps = record.bitrateMbps.coerceIn(1.5f, 80f),
            audioBitrateKbps = record.audioBitrateKbps.coerceIn(96, 320),
            qualityPreset = ExportQualityPreset.fromId(record.qualityPreset),
            format = ExportFormat.fromCodecBadge(record.codecLabel),
            useHardwareEncoder = true,
            aspectRatio = AspectRatioPreset.fromId(record.aspectRatio),
            autoSaveToGallery = true,
        )
        startExport(record.projectId, reconstructed)
    }

    fun buildOpenIntent(record: ExportRecordEntity): Intent? =
        ExportMediaStoreHelper.buildOpenVideoIntent(
            context = appContext,
            outputUriString = record.outputUri,
            galleryUriString = record.savedToGalleryUri,
        )

    fun buildShareIntent(record: ExportRecordEntity): Intent? =
        ExportMediaStoreHelper.buildShareVideoIntent(
            context = appContext,
            outputUriString = record.outputUri,
            galleryUriString = record.savedToGalleryUri,
            title = record.projectTitle,
        )

    private suspend fun logFailedRecord(
        projectId: Long,
        projectTitle: String,
        settings: ExportSettings,
        durationMs: Long,
        errorMessage: String,
    ): Long {
        val record = ExportRecordEntity(
            projectId = projectId,
            projectTitle = projectTitle,
            outputFileName = "Failed_${settings.resolution.shortLabel}_${settings.fps}fps.mp4",
            outputUri = "",
            resolution = settings.resolution.shortLabel,
            fps = settings.fps,
            bitrateMbps = settings.videoBitrateMbps,
            durationMs = durationMs,
            fileSizeBytes = 0L,
            exportedAtMs = System.currentTimeMillis(),
            codecLabel = settings.format.codecBadge,
            audioBitrateKbps = settings.audioBitrateKbps,
            qualityPreset = settings.qualityPreset.label,
            status = "failed",
            errorMessage = errorMessage,
            savedToGalleryUri = "",
            aspectRatio = settings.aspectRatio.id,
        )
        return projectRepository.insertExportRecord(record)
    }

    private fun startElapsedTicker(startWallMs: Long) {
        elapsedTimerJob?.cancel()
        elapsedTimerJob = scope.launch {
            while (isActive) {
                delay(500L)
                val current = _jobState.value as? ExportJobState.Running ?: break
                _jobState.value = current.copy(elapsedMs = (System.currentTimeMillis() - startWallMs).coerceAtLeast(0L))
            }
        }
    }

    private fun stopElapsedTicker() {
        elapsedTimerJob?.cancel()
        elapsedTimerJob = null
    }

    private fun pushNotificationThrottled(
        title: String,
        stage: String,
        percent: Int,
        indeterminate: Boolean,
    ) {
        val now = System.currentTimeMillis()
        if (now - lastNotificationUpdateMs >= 450L || percent >= 99) {
            lastNotificationUpdateMs = now
            ExportForegroundService.startOrUpdate(
                context = appContext,
                title = "Exporting $title",
                stage = stage,
                progress = percent,
                indeterminate = indeterminate,
            )
        }
    }
}
