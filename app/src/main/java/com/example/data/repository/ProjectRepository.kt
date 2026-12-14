package com.example.data.repository

import com.example.data.local.ExportRecordDao
import com.example.data.local.ExportRecordEntity
import com.example.data.local.MediaClipDao
import com.example.data.local.MediaClipEntity
import com.example.data.local.ProjectDao
import com.example.data.local.ProjectEntity
import com.example.data.local.TimelineTrackItemDao
import com.example.data.local.TimelineTrackItemEntity
import com.example.data.model.AspectRatioPreset
import com.example.data.model.MediaType
import com.example.data.model.ProjectType
import com.example.data.model.TrackType
import com.example.data.model.TransitionType
import com.example.media.ImportedMediaAsset
import kotlinx.coroutines.flow.Flow

class ProjectRepository(
    private val projectDao: ProjectDao,
    private val exportRecordDao: ExportRecordDao,
    private val mediaClipDao: MediaClipDao,
    private val timelineTrackItemDao: TimelineTrackItemDao,
) {
    val allProjects: Flow<List<ProjectEntity>> = projectDao.observeAllProjects()
    val recentProjects: Flow<List<ProjectEntity>> = projectDao.observeRecentProjects()
    val draftProjects: Flow<List<ProjectEntity>> = projectDao.observeDraftProjects()
    val exportHistory: Flow<List<ExportRecordEntity>> = exportRecordDao.observeAllExports()

    fun observeProject(projectId: Long): Flow<ProjectEntity?> = projectDao.observeProjectById(projectId)

    fun observeClips(projectId: Long): Flow<List<MediaClipEntity>> =
        mediaClipDao.observeClipsForProject(projectId)

    fun observeTrackItems(projectId: Long): Flow<List<TimelineTrackItemEntity>> =
        timelineTrackItemDao.observeTrackItems(projectId)

    suspend fun getClipsSnapshot(projectId: Long): List<MediaClipEntity> =
        mediaClipDao.getClipsForProject(projectId)

    suspend fun getTrackItemsSnapshot(projectId: Long): List<TimelineTrackItemEntity> =
        timelineTrackItemDao.getTrackItems(projectId)

    suspend fun restoreTimelineSnapshot(
        projectId: Long,
        clips: List<MediaClipEntity>,
        trackItems: List<TimelineTrackItemEntity>,
    ) {
        mediaClipDao.deleteAllClipsForProject(projectId)
        if (clips.isNotEmpty()) {
            mediaClipDao.insertClips(
                clips.mapIndexed { idx, clip -> clip.copy(projectId = projectId, orderIndex = idx) }
            )
        }
        timelineTrackItemDao.deleteAllForProject(projectId)
        if (trackItems.isNotEmpty()) {
            timelineTrackItemDao.insertItems(
                trackItems.map { item -> item.copy(projectId = projectId) }
            )
        }
        syncProjectSummary(projectId)
    }

    suspend fun createProject(
        title: String,
        projectType: ProjectType,
        aspectRatio: AspectRatioPreset,
        targetFps: Int,
        targetResolution: String,
        workflowPreset: String = "Standard Edit",
        thumbnailResName: String? = null,
        isDraft: Boolean = false,
    ): Long {
        val now = System.currentTimeMillis()
        val sanitizedTitle = title.trim().ifEmpty { "Untitled Sequence" }
        val entity = ProjectEntity(
            title = sanitizedTitle,
            projectType = projectType.id,
            aspectRatio = aspectRatio.id,
            targetFps = targetFps,
            targetResolution = targetResolution,
            workflowPreset = workflowPreset,
            thumbnailResName = thumbnailResName,
            isDraft = isDraft,
            createdAtMs = now,
            updatedAtMs = now,
        )
        return projectDao.insertProject(entity)
    }

    suspend fun addImportedClips(projectId: Long, assets: List<ImportedMediaAsset>) {
        if (assets.isEmpty()) return
        val existing = mediaClipDao.getClipsForProject(projectId)
        val startOrder = (existing.maxOfOrNull { it.orderIndex } ?: -1) + 1
        val now = System.currentTimeMillis()
        val entities = assets.mapIndexed { idx, asset ->
            MediaClipEntity(
                projectId = projectId,
                uri = asset.uri,
                displayName = asset.displayName,
                mediaType = asset.mediaType.id,
                durationMs = asset.durationMs,
                sourceDurationMs = asset.durationMs,
                trimStartMs = 0L,
                trimEndMs = asset.durationMs,
                width = asset.width,
                height = asset.height,
                rotationDegrees = asset.rotationDegrees,
                fileSizeBytes = asset.fileSizeBytes,
                hasAudio = asset.hasAudio,
                orderIndex = startOrder + idx,
                addedAtMs = now,
            )
        }
        mediaClipDao.insertClips(entities)
        syncProjectSummary(projectId)
    }

    suspend fun addStoryboardClips(
        projectId: Long,
        assetsWithTransitions: List<Pair<ImportedMediaAsset, TransitionType>>,
    ) {
        if (assetsWithTransitions.isEmpty()) return
        val existing = mediaClipDao.getClipsForProject(projectId)
        val startOrder = (existing.maxOfOrNull { it.orderIndex } ?: -1) + 1
        val now = System.currentTimeMillis()
        val entities = assetsWithTransitions.mapIndexed { idx, (asset, transition) ->
            MediaClipEntity(
                projectId = projectId,
                uri = asset.uri,
                displayName = asset.displayName,
                mediaType = asset.mediaType.id,
                durationMs = asset.durationMs,
                sourceDurationMs = asset.durationMs,
                trimStartMs = 0L,
                trimEndMs = asset.durationMs,
                width = asset.width,
                height = asset.height,
                rotationDegrees = asset.rotationDegrees,
                fileSizeBytes = asset.fileSizeBytes,
                hasAudio = asset.hasAudio,
                transitionType = if (startOrder + idx == 0) TransitionType.NONE.id else transition.id,
                transitionDurationMs = 550L,
                orderIndex = startOrder + idx,
                addedAtMs = now + idx,
            )
        }
        mediaClipDao.insertClips(entities)
        syncProjectSummary(projectId)
    }

    suspend fun replaceClipMedia(
        projectId: Long,
        clipId: Long,
        newAsset: ImportedMediaAsset,
    ) {
        val existing = mediaClipDao.getClipById(clipId) ?: return
        mediaClipDao.updateClip(
            existing.copy(
                uri = newAsset.uri,
                displayName = newAsset.displayName,
                mediaType = newAsset.mediaType.id,
                width = newAsset.width,
                height = newAsset.height,
                fileSizeBytes = newAsset.fileSizeBytes,
            )
        )
        syncProjectSummary(projectId)
    }

    suspend fun splitClipAtOffset(projectId: Long, clipId: Long, offsetInClipMs: Long): Boolean {
        val clips = mediaClipDao.getClipsForProject(projectId).toMutableList()
        val index = clips.indexOfFirst { it.id == clipId }
        if (index == -1) return false
        val clip = clips[index]
        val minPartMs = 300L
        if (offsetInClipMs < minPartMs || (clip.durationMs - offsetInClipMs) < minPartMs) {
            return false
        }

        val now = System.currentTimeMillis()
        val splitPointInSource = if (clip.mediaType == MediaType.VIDEO.id) {
            val sourceDelta = clip.parsedSpeedCurve().sourceOffsetForTimelineOffset(
                timelineOffsetMs = offsetInClipMs,
                sourceSpanMs = clip.trimmedSourceSpanMs,
                isReversed = false,
            )
            (clip.trimStartMs + sourceDelta)
                .coerceIn(clip.trimStartMs + 150L, (clip.effectiveTrimEndMs - 150L).coerceAtLeast(clip.trimStartMs + 150L))
        } else {
            clip.trimStartMs + offsetInClipMs
        }
        val firstPart = clip.copy(
            durationMs = offsetInClipMs,
            trimEndMs = splitPointInSource,
        )
        val secondPart = clip.copy(
            id = 0L,
            displayName = "${clip.displayName} (B)",
            durationMs = clip.durationMs - offsetInClipMs,
            trimStartMs = if (clip.mediaType == MediaType.VIDEO.id) splitPointInSource else 0L,
            trimEndMs = if (clip.mediaType == MediaType.VIDEO.id) clip.effectiveTrimEndMs else (clip.durationMs - offsetInClipMs),
            transitionType = TransitionType.NONE.id,
            orderIndex = index + 1,
            addedAtMs = now,
        )
        mediaClipDao.updateClip(firstPart)
        val insertedId = mediaClipDao.insertClip(secondPart)
        clips[index] = firstPart
        clips.add(index + 1, secondPart.copy(id = insertedId))
        mediaClipDao.updateClips(clips.mapIndexed { idx, c -> c.copy(orderIndex = idx) })
        syncProjectSummary(projectId)
        return true
    }

    suspend fun trimClip(projectId: Long, clipId: Long, newTrimStartMs: Long, newTrimEndMs: Long) {
        val clip = mediaClipDao.getClipById(clipId) ?: return
        val minDuration = 300L
        val updated = if (clip.mediaType == MediaType.VIDEO.id) {
            val maxSource = clip.effectiveSourceDurationMs.coerceAtLeast(minDuration)
            val clampedStart = newTrimStartMs.coerceIn(0L, (maxSource - minDuration).coerceAtLeast(0L))
            val clampedEnd = newTrimEndMs.coerceIn(clampedStart + minDuration, maxSource)
            val newSourceSpan = (clampedEnd - clampedStart).coerceAtLeast(minDuration)
            val outDuration = clip.parsedSpeedCurve().computeOutputDurationMs(newSourceSpan)
            clip.copy(
                trimStartMs = clampedStart,
                trimEndMs = clampedEnd,
                durationMs = outDuration,
            )
        } else {
            val newDuration = (newTrimEndMs - newTrimStartMs).coerceIn(500L, 20_000L)
            clip.copy(
                trimStartMs = 0L,
                trimEndMs = newDuration,
                sourceDurationMs = newDuration,
                durationMs = newDuration,
            )
        }
        mediaClipDao.updateClip(updated)
        syncProjectSummary(projectId)
    }

    suspend fun updateClipCrop(
        projectId: Long,
        clipId: Long,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
    ) {
        val clip = mediaClipDao.getClipById(clipId) ?: return
        val clampedLeft = left.coerceIn(0f, 0.8f)
        val clampedTop = top.coerceIn(0f, 0.8f)
        val clampedRight = right.coerceIn((clampedLeft + 0.2f).coerceAtMost(1f), 1f)
        val clampedBottom = bottom.coerceIn((clampedTop + 0.2f).coerceAtMost(1f), 1f)
        mediaClipDao.updateClip(
            clip.copy(
                cropLeft = clampedLeft,
                cropTop = clampedTop,
                cropRight = clampedRight,
                cropBottom = clampedBottom,
            )
        )
        syncProjectSummary(projectId)
    }

    suspend fun updateClipTransition(
        projectId: Long,
        clipId: Long,
        transitionType: TransitionType,
        durationMs: Long,
    ) {
        val clip = mediaClipDao.getClipById(clipId) ?: return
        mediaClipDao.updateClip(
            clip.copy(
                transitionType = transitionType.id,
                transitionDurationMs = durationMs.coerceIn(150L, 1_500L),
            )
        )
        syncProjectSummary(projectId)
    }

    suspend fun applyTransitionToAllCuts(
        projectId: Long,
        transitionType: TransitionType,
        durationMs: Long,
    ): Int {
        val clips = mediaClipDao.getClipsForProject(projectId)
        if (clips.size < 2) return 0
        val updated = clips.mapIndexed { idx, clip ->
            if (idx == 0) clip else clip.copy(
                transitionType = transitionType.id,
                transitionDurationMs = durationMs.coerceIn(150L, 1_500L),
            )
        }
        mediaClipDao.updateClips(updated)
        syncProjectSummary(projectId)
        return clips.size - 1
    }

    suspend fun updateClipFilter(
        projectId: Long,
        clipId: Long,
        filterId: String,
        intensity: Float,
    ) {
        val clip = mediaClipDao.getClipById(clipId) ?: return
        mediaClipDao.updateClip(
            clip.copy(
                filterId = filterId,
                filterIntensity = intensity.coerceIn(0f, 1f),
            )
        )
        syncProjectSummary(projectId)
    }

    suspend fun applyFilterToAllClips(
        projectId: Long,
        filterId: String,
        intensity: Float,
    ): Int {
        val clips = mediaClipDao.getClipsForProject(projectId)
        if (clips.isEmpty()) return 0
        mediaClipDao.updateClips(
            clips.map { it.copy(filterId = filterId, filterIntensity = intensity.coerceIn(0f, 1f)) }
        )
        syncProjectSummary(projectId)
        return clips.size
    }

    suspend fun updateClipEffect(
        projectId: Long,
        clipId: Long,
        effectId: String,
        intensity: Float,
    ) {
        val clip = mediaClipDao.getClipById(clipId) ?: return
        mediaClipDao.updateClip(
            clip.copy(
                effectId = effectId,
                effectIntensity = intensity.coerceIn(0f, 1f),
            )
        )
        syncProjectSummary(projectId)
    }

    suspend fun applyEffectToAllClips(
        projectId: Long,
        effectId: String,
        intensity: Float,
    ): Int {
        val clips = mediaClipDao.getClipsForProject(projectId)
        if (clips.isEmpty()) return 0
        mediaClipDao.updateClips(
            clips.map { it.copy(effectId = effectId, effectIntensity = intensity.coerceIn(0f, 1f)) }
        )
        syncProjectSummary(projectId)
        return clips.size
    }

    suspend fun updateClipAdjustments(
        projectId: Long,
        clipId: Long,
        adjustments: com.example.data.model.VideoAdjustments,
    ) {
        val clip = mediaClipDao.getClipById(clipId) ?: return
        val speedCurve = adjustments.resolvedSpeedCurve()
        val effectiveAvgSpeed = if (speedCurve.isUniform) {
            adjustments.speed.coerceIn(0.25f, 4.0f)
        } else {
            speedCurve.averageSpeed.coerceIn(0.25f, 4.0f)
        }
        val newDurationMs = if (clip.mediaType == MediaType.VIDEO.id) {
            speedCurve.computeOutputDurationMs(clip.trimmedSourceSpanMs)
        } else {
            clip.durationMs
        }
        mediaClipDao.updateClip(
            clip.copy(
                durationMs = newDurationMs,
                brightness = adjustments.brightness.coerceIn(-1f, 1f),
                contrast = adjustments.contrast.coerceIn(-1f, 1f),
                saturation = adjustments.saturation.coerceIn(-1f, 1f),
                exposure = adjustments.exposure.coerceIn(-1f, 1f),
                temperature = adjustments.temperature.coerceIn(-1f, 1f),
                tint = adjustments.tint.coerceIn(-1f, 1f),
                sharpness = adjustments.sharpness.coerceIn(0f, 1f),
                highlights = adjustments.highlights.coerceIn(-1f, 1f),
                shadows = adjustments.shadows.coerceIn(-1f, 1f),
                blurRadius = adjustments.blurRadius.coerceIn(0f, 25f),
                opacity = adjustments.opacity.coerceIn(0.05f, 1f),
                editRotationDegrees = adjustments.rotationDegrees.coerceIn(-180f, 360f),
                flipHorizontal = adjustments.flipHorizontal,
                flipVertical = adjustments.flipVertical,
                speed = effectiveAvgSpeed,
                speedCurveData = if (speedCurve.isUniform) "" else speedCurve.serialize(),
                isReversed = adjustments.isReversed,
            )
        )
        syncProjectSummary(projectId)
    }

    suspend fun insertFreezeFrame(
        projectId: Long,
        clipId: Long,
        offsetInClipMs: Long,
        freezeAsset: ImportedMediaAsset,
    ): Long? {
        val clips = mediaClipDao.getClipsForProject(projectId).toMutableList()
        val index = clips.indexOfFirst { it.id == clipId }
        if (index == -1) return null
        val sourceClip = clips[index]
        val now = System.currentTimeMillis()

        val freezeEntity = MediaClipEntity(
            projectId = projectId,
            uri = freezeAsset.uri,
            displayName = freezeAsset.displayName,
            mediaType = MediaType.PHOTO.id,
            durationMs = freezeAsset.durationMs,
            sourceDurationMs = freezeAsset.durationMs,
            trimStartMs = 0L,
            trimEndMs = freezeAsset.durationMs,
            width = freezeAsset.width,
            height = freezeAsset.height,
            fileSizeBytes = freezeAsset.fileSizeBytes,
            hasAudio = false,
            orderIndex = index + 1,
            addedAtMs = now,
            cropLeft = sourceClip.cropLeft,
            cropTop = sourceClip.cropTop,
            cropRight = sourceClip.cropRight,
            cropBottom = sourceClip.cropBottom,
            brightness = sourceClip.brightness,
            contrast = sourceClip.contrast,
            saturation = sourceClip.saturation,
            exposure = sourceClip.exposure,
            temperature = sourceClip.temperature,
            tint = sourceClip.tint,
            sharpness = sourceClip.sharpness,
            highlights = sourceClip.highlights,
            shadows = sourceClip.shadows,
            blurRadius = sourceClip.blurRadius,
            opacity = sourceClip.opacity,
            editRotationDegrees = sourceClip.editRotationDegrees,
            flipHorizontal = sourceClip.flipHorizontal,
            flipVertical = sourceClip.flipVertical,
        )

        val minSplitMs = 300L
        val insertedFreezeId: Long
        if (sourceClip.mediaType == MediaType.VIDEO.id &&
            offsetInClipMs >= minSplitMs &&
            (sourceClip.durationMs - offsetInClipMs) >= minSplitMs
        ) {
            val sourceDeltaMs = (offsetInClipMs * sourceClip.speed).toLong()
            val splitSourceMs = (sourceClip.trimStartMs + sourceDeltaMs)
                .coerceIn(sourceClip.trimStartMs + 150L, sourceClip.effectiveTrimEndMs - 150L)

            val firstHalf = sourceClip.copy(
                trimEndMs = splitSourceMs,
                durationMs = ((splitSourceMs - sourceClip.trimStartMs) / sourceClip.speed).toLong().coerceAtLeast(300L),
            )
            val secondHalf = sourceClip.copy(
                id = 0L,
                displayName = "${sourceClip.displayName} (B)",
                trimStartMs = splitSourceMs,
                trimEndMs = sourceClip.effectiveTrimEndMs,
                durationMs = ((sourceClip.effectiveTrimEndMs - splitSourceMs) / sourceClip.speed).toLong().coerceAtLeast(300L),
                transitionType = TransitionType.NONE.id,
                addedAtMs = now,
            )
            mediaClipDao.updateClip(firstHalf)
            insertedFreezeId = mediaClipDao.insertClip(freezeEntity)
            val secondId = mediaClipDao.insertClip(secondHalf)

            clips[index] = firstHalf
            clips.add(index + 1, freezeEntity.copy(id = insertedFreezeId))
            clips.add(index + 2, secondHalf.copy(id = secondId))
        } else {
            insertedFreezeId = mediaClipDao.insertClip(freezeEntity)
            clips.add(index + 1, freezeEntity.copy(id = insertedFreezeId))
        }

        mediaClipDao.updateClips(clips.mapIndexed { idx, c -> c.copy(orderIndex = idx) })
        syncProjectSummary(projectId)
        return insertedFreezeId
    }

    suspend fun removeClip(projectId: Long, clipId: Long) {
        mediaClipDao.deleteClipById(clipId)
        reindexClips(projectId)
        syncProjectSummary(projectId)
    }

    suspend fun duplicateClip(projectId: Long, clipId: Long) {
        val clips = mediaClipDao.getClipsForProject(projectId).toMutableList()
        val index = clips.indexOfFirst { it.id == clipId }
        if (index == -1) return
        val source = clips[index]
        val copy = source.copy(
            id = 0L,
            displayName = "${source.displayName} (Copy)",
            orderIndex = index + 1,
            addedAtMs = System.currentTimeMillis(),
        )
        val insertedId = mediaClipDao.insertClip(copy)
        clips.add(index + 1, copy.copy(id = insertedId))
        val reindexed = clips.mapIndexed { idx, clip -> clip.copy(orderIndex = idx) }
        mediaClipDao.updateClips(reindexed)
        syncProjectSummary(projectId)
    }

    suspend fun moveClip(projectId: Long, fromIndex: Int, toIndex: Int) {
        val clips = mediaClipDao.getClipsForProject(projectId).toMutableList()
        if (fromIndex !in clips.indices || toIndex !in clips.indices || fromIndex == toIndex) return
        val item = clips.removeAt(fromIndex)
        clips.add(toIndex, item)
        val reindexed = clips.mapIndexed { idx, clip -> clip.copy(orderIndex = idx) }
        mediaClipDao.updateClips(reindexed)
        syncProjectSummary(projectId)
    }

    suspend fun updateClipDuration(projectId: Long, clipId: Long, durationMs: Long) {
        val clip = mediaClipDao.getClipById(clipId) ?: return
        val clamped = durationMs.coerceIn(500L, 20_000L)
        mediaClipDao.updateClip(
            clip.copy(
                durationMs = clamped,
                sourceDurationMs = if (clip.mediaType == MediaType.PHOTO.id) clamped else clip.effectiveSourceDurationMs,
                trimEndMs = if (clip.mediaType == MediaType.PHOTO.id) clamped else (clip.trimStartMs + clamped),
            )
        )
        syncProjectSummary(projectId)
    }

    suspend fun applyPhotoSlideshowDuration(projectId: Long, durationMs: Long) {
        val clamped = durationMs.coerceIn(1_000L, 15_000L)
        val clips = mediaClipDao.getClipsForProject(projectId)
        val updatedPhotos = clips
            .filter { it.mediaType == MediaType.PHOTO.id }
            .map {
                it.copy(
                    durationMs = clamped,
                    sourceDurationMs = clamped,
                    trimStartMs = 0L,
                    trimEndMs = clamped,
                )
            }
        if (updatedPhotos.isNotEmpty()) {
            mediaClipDao.updateClips(updatedPhotos)
            syncProjectSummary(projectId)
        }
    }

    // --- Secondary Multi-Track Items (Overlay, Text, Sticker, Audio) ---

    suspend fun addTrackItem(
        projectId: Long,
        trackType: TrackType,
        label: String,
        content: String,
        startMs: Long,
        durationMs: Long,
    ): Long {
        val item = TimelineTrackItemEntity(
            projectId = projectId,
            trackType = trackType.id,
            label = label.ifBlank { trackType.label },
            content = content,
            startMs = startMs.coerceAtLeast(0L),
            durationMs = durationMs.coerceAtLeast(500L),
        )
        val id = timelineTrackItemDao.insertItem(item)
        syncProjectSummary(projectId)
        return id
    }

    suspend fun addReelCutoutTrackItem(
        projectId: Long,
        label: String,
        uri: String,
        startMs: Long,
        durationMs: Long,
        posX: Float,
        posY: Float,
        scale: Float,
        cutoutStyleId: String,
        cutoutAccentArgb: Long,
        cutoutMotionId: String,
    ): Long {
        val item = TimelineTrackItemEntity(
            projectId = projectId,
            trackType = TrackType.OVERLAY.id,
            label = label.ifBlank { "Reel Cutout" },
            content = uri,
            originalContent = uri,
            startMs = startMs.coerceAtLeast(0L),
            durationMs = durationMs.coerceIn(500L, 60_000L),
            posX = posX.coerceIn(0.05f, 0.95f),
            posY = posY.coerceIn(0.05f, 0.95f),
            scale = scale.coerceIn(0.35f, 2.2f),
            cutoutStyleId = cutoutStyleId,
            cutoutAccentArgb = cutoutAccentArgb,
            cutoutMotionId = cutoutMotionId,
        )
        val id = timelineTrackItemDao.insertItem(item)
        syncProjectSummary(projectId)
        return id
    }

    suspend fun updateReelCutoutTrackItem(
        projectId: Long,
        itemId: Long,
        label: String,
        uri: String,
        durationMs: Long,
        posX: Float,
        posY: Float,
        scale: Float,
        cutoutStyleId: String,
        cutoutAccentArgb: Long,
        cutoutMotionId: String,
    ) {
        val existing = timelineTrackItemDao.getTrackItems(projectId).firstOrNull { it.id == itemId } ?: return
        timelineTrackItemDao.updateItem(
            existing.copy(
                label = label.ifBlank { existing.label },
                content = uri,
                durationMs = durationMs.coerceIn(500L, 60_000L),
                posX = posX.coerceIn(0.05f, 0.95f),
                posY = posY.coerceIn(0.05f, 0.95f),
                scale = scale.coerceIn(0.35f, 2.2f),
                cutoutStyleId = cutoutStyleId,
                cutoutAccentArgb = cutoutAccentArgb,
                cutoutMotionId = cutoutMotionId,
            )
        )
        syncProjectSummary(projectId)
    }

    // --- Essential Editing Tools: Overlay, Mask, Keyframes, Remove BG ---

    suspend fun updateOverlayTrackProperties(
        projectId: Long,
        itemId: Long,
        posX: Float,
        posY: Float,
        scale: Float,
        rotationDegrees: Float,
        opacity: Float,
        blendMode: com.example.data.model.OverlayBlendMode,
        startMs: Long,
        durationMs: Long,
    ) {
        val existing = timelineTrackItemDao.getTrackItems(projectId).firstOrNull { it.id == itemId } ?: return
        timelineTrackItemDao.updateItem(
            existing.copy(
                posX = posX.coerceIn(0.05f, 0.95f),
                posY = posY.coerceIn(0.05f, 0.95f),
                scale = scale.coerceIn(0.20f, 3.0f),
                rotationDegrees = rotationDegrees.coerceIn(-360f, 360f),
                opacity = opacity.coerceIn(0f, 1f),
                blendMode = blendMode.id,
                startMs = startMs.coerceAtLeast(0L),
                durationMs = durationMs.coerceIn(300L, 120_000L),
            )
        )
        syncProjectSummary(projectId)
    }

    suspend fun reorderTrackItemZOrder(
        projectId: Long,
        itemId: Long,
        bringForward: Boolean,
    ) {
        val items = timelineTrackItemDao.getTrackItems(projectId)
            .filter { it.trackType == TrackType.OVERLAY.id }
            .sortedWith(compareBy<TimelineTrackItemEntity> { it.zOrder }.thenBy { it.id })
        val idx = items.indexOfFirst { it.id == itemId }
        if (idx < 0) return
        val targetIdx = if (bringForward) (idx + 1).coerceAtMost(items.lastIndex) else (idx - 1).coerceAtLeast(0)
        val mutable = items.toMutableList()
        if (targetIdx != idx) {
            val moved = mutable.removeAt(idx)
            mutable.add(targetIdx, moved)
        }
        mutable.forEachIndexed { order, item ->
            if (item.zOrder != order) {
                timelineTrackItemDao.updateItem(item.copy(zOrder = order))
            }
        }
        syncProjectSummary(projectId)
    }

    suspend fun updateClipMask(
        projectId: Long,
        clipId: Long,
        mask: com.example.data.model.LayerMaskSpec,
    ) {
        val clip = mediaClipDao.getClipById(clipId) ?: return
        mediaClipDao.updateClip(clip.copy(maskData = mask.toJsonString()))
        syncProjectSummary(projectId)
    }

    suspend fun updateTrackItemMask(
        projectId: Long,
        itemId: Long,
        mask: com.example.data.model.LayerMaskSpec,
    ) {
        val existing = timelineTrackItemDao.getTrackItems(projectId).firstOrNull { it.id == itemId } ?: return
        timelineTrackItemDao.updateItem(existing.copy(maskData = mask.toJsonString()))
        syncProjectSummary(projectId)
    }

    suspend fun updateClipKeyframes(
        projectId: Long,
        clipId: Long,
        track: com.example.data.model.LayerKeyframeTrack,
    ) {
        val clip = mediaClipDao.getClipById(clipId) ?: return
        mediaClipDao.updateClip(clip.copy(keyframesData = track.toJsonString()))
        syncProjectSummary(projectId)
    }

    suspend fun updateTrackItemKeyframes(
        projectId: Long,
        itemId: Long,
        track: com.example.data.model.LayerKeyframeTrack,
    ) {
        val existing = timelineTrackItemDao.getTrackItems(projectId).firstOrNull { it.id == itemId } ?: return
        timelineTrackItemDao.updateItem(existing.copy(keyframesData = track.toJsonString()))
        syncProjectSummary(projectId)
    }

    suspend fun updateClipRemoveBg(
        projectId: Long,
        clipId: Long,
        config: com.example.data.model.RemoveBgConfig,
    ) {
        val clip = mediaClipDao.getClipById(clipId) ?: return
        mediaClipDao.updateClip(clip.copy(removeBgData = config.toJsonString()))
        syncProjectSummary(projectId)
    }

    suspend fun updateTrackItemRemoveBg(
        projectId: Long,
        itemId: Long,
        config: com.example.data.model.RemoveBgConfig,
    ) {
        val existing = timelineTrackItemDao.getTrackItems(projectId).firstOrNull { it.id == itemId } ?: return
        timelineTrackItemDao.updateItem(existing.copy(removeBgData = config.toJsonString()))
        syncProjectSummary(projectId)
    }

    suspend fun addAudioTrackItem(
        projectId: Long,
        label: String,
        uri: String,
        startMs: Long,
        durationMs: Long,
        waveformPeaks: String,
        audioCategory: String,
    ): Long {
        val item = TimelineTrackItemEntity(
            projectId = projectId,
            trackType = TrackType.AUDIO.id,
            label = label.ifBlank { "Audio Clip" },
            content = uri,
            originalContent = uri,
            startMs = startMs.coerceAtLeast(0L),
            durationMs = durationMs.coerceAtLeast(350L),
            volume = 1f,
            isMuted = false,
            fadeInMs = 0L,
            fadeOutMs = 0L,
            noiseReductionLevel = 0f,
            waveformPeaks = waveformPeaks,
            audioCategory = audioCategory,
        )
        val id = timelineTrackItemDao.insertItem(item)
        syncProjectSummary(projectId)
        return id
    }

    suspend fun updateAudioTrackSettings(
        projectId: Long,
        itemId: Long,
        volume: Float,
        isMuted: Boolean,
        fadeInMs: Long,
        fadeOutMs: Long,
        noiseReductionLevel: Float,
        newContentUri: String? = null,
        newWaveformPeaks: String? = null,
    ) {
        val existing = timelineTrackItemDao.getTrackItems(projectId).firstOrNull { it.id == itemId } ?: return
        val maxFade = (existing.durationMs / 2L).coerceAtLeast(0L)
        val resolvedOriginal = existing.originalContent.ifBlank { existing.content }
        timelineTrackItemDao.updateItem(
            existing.copy(
                volume = volume.coerceIn(0f, 2f),
                isMuted = isMuted,
                fadeInMs = fadeInMs.coerceIn(0L, maxFade),
                fadeOutMs = fadeOutMs.coerceIn(0L, maxFade),
                noiseReductionLevel = noiseReductionLevel.coerceIn(0f, 1f),
                originalContent = resolvedOriginal,
                content = newContentUri ?: existing.content,
                waveformPeaks = newWaveformPeaks ?: existing.waveformPeaks,
            )
        )
        syncProjectSummary(projectId)
    }

    suspend fun updateVideoClipAudioSettings(
        projectId: Long,
        clipId: Long,
        volume: Float,
        isMuted: Boolean,
        fadeInMs: Long,
        fadeOutMs: Long,
        noiseReductionLevel: Float = 0f,
    ) {
        val clip = mediaClipDao.getClipById(clipId) ?: return
        val maxFade = (clip.durationMs / 2L).coerceAtLeast(0L)
        mediaClipDao.updateClip(
            clip.copy(
                volume = volume.coerceIn(0f, 2f),
                isMuted = isMuted,
                fadeInMs = fadeInMs.coerceIn(0L, maxFade),
                fadeOutMs = fadeOutMs.coerceIn(0L, maxFade),
                noiseReductionLevel = noiseReductionLevel.coerceIn(0f, 1f),
            )
        )
        syncProjectSummary(projectId)
    }

    // --- Phase 6 Styled Text, Stickers & Subtitles ---

    suspend fun addStyledTextTrackItem(
        projectId: Long,
        style: com.example.data.model.TextStyleConfig,
        startMs: Long,
        durationMs: Long,
    ): Long {
        val cleanText = style.text.trim()
        val item = TimelineTrackItemEntity(
            projectId = projectId,
            trackType = TrackType.TEXT.id,
            label = cleanText.take(28).ifBlank { if (style.isSubtitle) "Subtitle" else "Text" },
            content = cleanText,
            startMs = startMs.coerceAtLeast(0L),
            durationMs = durationMs.coerceAtLeast(400L),
            posX = style.posX.coerceIn(0.08f, 0.92f),
            posY = style.posY.coerceIn(0.08f, 0.92f),
            fontId = style.fontId,
            fontSizeSp = style.fontSizeSp.coerceIn(11f, 44f),
            textColorArgb = style.textColorArgb,
            strokeColorArgb = style.strokeColorArgb,
            strokeWidth = style.strokeWidth.coerceIn(0f, 12f),
            shadowEnabled = style.shadowEnabled,
            bgColorArgb = style.bgColorArgb,
            bgAlpha = style.bgAlpha.coerceIn(0f, 1f),
            animationType = style.animationType,
            rotationDegrees = style.rotationDegrees.coerceIn(-180f, 180f),
            isSubtitle = style.isSubtitle,
        )
        val id = timelineTrackItemDao.insertItem(item)
        syncProjectSummary(projectId)
        return id
    }

    suspend fun updateTextTrackItemStyle(
        projectId: Long,
        itemId: Long,
        style: com.example.data.model.TextStyleConfig,
    ) {
        val existing = timelineTrackItemDao.getTrackItems(projectId).firstOrNull { it.id == itemId } ?: return
        val cleanText = style.text.trim().ifBlank { existing.content }
        timelineTrackItemDao.updateItem(
            existing.copy(
                label = cleanText.take(28),
                content = cleanText,
                posX = style.posX.coerceIn(0.08f, 0.92f),
                posY = style.posY.coerceIn(0.08f, 0.92f),
                fontId = style.fontId,
                fontSizeSp = style.fontSizeSp.coerceIn(11f, 44f),
                textColorArgb = style.textColorArgb,
                strokeColorArgb = style.strokeColorArgb,
                strokeWidth = style.strokeWidth.coerceIn(0f, 12f),
                shadowEnabled = style.shadowEnabled,
                bgColorArgb = style.bgColorArgb,
                bgAlpha = style.bgAlpha.coerceIn(0f, 1f),
                animationType = style.animationType,
                rotationDegrees = style.rotationDegrees.coerceIn(-180f, 180f),
                isSubtitle = style.isSubtitle,
            )
        )
        syncProjectSummary(projectId)
    }

    suspend fun addStyledStickerTrackItem(
        projectId: Long,
        label: String,
        glyph: String,
        accentArgb: Long,
        startMs: Long,
        durationMs: Long,
        scale: Float = 1f,
        rotationDegrees: Float = 0f,
        posX: Float = 0.5f,
        posY: Float = 0.28f,
        animationType: String = com.example.data.model.TextAnimationType.POP_BOUNCE.id,
    ): Long {
        val item = TimelineTrackItemEntity(
            projectId = projectId,
            trackType = TrackType.STICKER.id,
            label = label,
            content = glyph,
            startMs = startMs.coerceAtLeast(0L),
            durationMs = durationMs.coerceAtLeast(400L),
            posX = posX.coerceIn(0.1f, 0.9f),
            posY = posY.coerceIn(0.1f, 0.9f),
            scale = scale.coerceIn(0.5f, 2.5f),
            textColorArgb = accentArgb,
            rotationDegrees = rotationDegrees.coerceIn(-180f, 180f),
            animationType = animationType,
        )
        val id = timelineTrackItemDao.insertItem(item)
        syncProjectSummary(projectId)
        return id
    }

    suspend fun updateStickerTrackItem(
        projectId: Long,
        itemId: Long,
        scale: Float,
        rotationDegrees: Float,
        posX: Float,
        posY: Float,
        animationType: String,
        accentArgb: Long,
    ) {
        val existing = timelineTrackItemDao.getTrackItems(projectId).firstOrNull { it.id == itemId } ?: return
        timelineTrackItemDao.updateItem(
            existing.copy(
                scale = scale.coerceIn(0.5f, 2.5f),
                rotationDegrees = rotationDegrees.coerceIn(-180f, 180f),
                posX = posX.coerceIn(0.1f, 0.9f),
                posY = posY.coerceIn(0.1f, 0.9f),
                animationType = animationType,
                textColorArgb = accentArgb,
            )
        )
        syncProjectSummary(projectId)
    }

    suspend fun addSubtitleCues(
        projectId: Long,
        cues: List<com.example.media.captions.TimedCaptionCue>,
        preset: com.example.data.model.SubtitleStylePreset,
    ) {
        if (cues.isEmpty()) return
        val now = System.currentTimeMillis()
        val entities = cues.mapIndexed { idx, cue ->
            val clean = cue.text.trim()
            TimelineTrackItemEntity(
                projectId = projectId,
                trackType = TrackType.TEXT.id,
                label = clean.take(28).ifBlank { "Caption ${idx + 1}" },
                content = clean,
                startMs = cue.startMs.coerceAtLeast(0L),
                durationMs = cue.durationMs.coerceAtLeast(400L),
                posX = 0.5f,
                posY = preset.posY,
                fontId = preset.fontId,
                fontSizeSp = preset.fontSizeSp,
                textColorArgb = preset.textColorArgb,
                strokeColorArgb = preset.strokeColorArgb,
                strokeWidth = preset.strokeWidth,
                shadowEnabled = preset.shadowEnabled,
                bgColorArgb = preset.bgColorArgb,
                bgAlpha = preset.bgAlpha,
                animationType = preset.animationType,
                isSubtitle = true,
                createdAtMs = now + idx,
            )
        }
        timelineTrackItemDao.insertItems(entities)
        syncProjectSummary(projectId)
    }

    suspend fun replaceAllSubtitleCues(
        projectId: Long,
        cues: List<com.example.media.captions.TimedCaptionCue>,
        preset: com.example.data.model.SubtitleStylePreset,
    ) {
        val existingSubs = timelineTrackItemDao.getTrackItems(projectId)
            .filter { it.trackType == TrackType.TEXT.id && it.isSubtitle }
        existingSubs.forEach { timelineTrackItemDao.deleteItemById(it.id) }
        addSubtitleCues(projectId, cues, preset)
    }

    suspend fun applySubtitlePresetToAll(
        projectId: Long,
        preset: com.example.data.model.SubtitleStylePreset,
    ): Int {
        val subs = timelineTrackItemDao.getTrackItems(projectId)
            .filter { it.trackType == TrackType.TEXT.id && it.isSubtitle }
        if (subs.isEmpty()) return 0
        subs.forEach { item ->
            timelineTrackItemDao.updateItem(
                item.copy(
                    posY = preset.posY,
                    fontId = preset.fontId,
                    fontSizeSp = preset.fontSizeSp,
                    textColorArgb = preset.textColorArgb,
                    strokeColorArgb = preset.strokeColorArgb,
                    strokeWidth = preset.strokeWidth,
                    shadowEnabled = preset.shadowEnabled,
                    bgColorArgb = preset.bgColorArgb,
                    bgAlpha = preset.bgAlpha,
                    animationType = preset.animationType,
                )
            )
        }
        syncProjectSummary(projectId)
        return subs.size
    }

    suspend fun updateTrackItemTiming(
        projectId: Long,
        itemId: Long,
        startMs: Long,
        durationMs: Long,
    ) {
        val existing = timelineTrackItemDao.getTrackItems(projectId).firstOrNull { it.id == itemId } ?: return
        timelineTrackItemDao.updateItem(
            existing.copy(
                startMs = startMs.coerceAtLeast(0L),
                durationMs = durationMs.coerceAtLeast(400L),
            )
        )
        syncProjectSummary(projectId)
    }

    suspend fun splitTrackItemAt(projectId: Long, itemId: Long, playheadMs: Long): Boolean {
        val existing = timelineTrackItemDao.getTrackItems(projectId).firstOrNull { it.id == itemId } ?: return false
        val offset = playheadMs - existing.startMs
        if (offset < 300L || (existing.durationMs - offset) < 300L) return false
        val left = existing.copy(durationMs = offset)
        val right = existing.copy(
            id = 0L,
            label = "${existing.label} (B)",
            startMs = playheadMs,
            durationMs = existing.durationMs - offset,
            createdAtMs = System.currentTimeMillis(),
        )
        timelineTrackItemDao.updateItem(left)
        timelineTrackItemDao.insertItem(right)
        syncProjectSummary(projectId)
        return true
    }

    suspend fun duplicateTrackItem(projectId: Long, itemId: Long): Long? {
        val existing = timelineTrackItemDao.getTrackItems(projectId).firstOrNull { it.id == itemId } ?: return null
        val copy = existing.copy(
            id = 0L,
            label = "${existing.label} (Copy)",
            startMs = existing.endMs + 100L,
            createdAtMs = System.currentTimeMillis(),
        )
        val id = timelineTrackItemDao.insertItem(copy)
        syncProjectSummary(projectId)
        return id
    }

    suspend fun removeTrackItem(projectId: Long, itemId: Long) {
        timelineTrackItemDao.deleteItemById(itemId)
        syncProjectSummary(projectId)
    }

    // --- Cartoon Video Maker Persistence (V1 Scene Background + OVL/STK/TXT Cartoon Layers) ---

    suspend fun saveCartoonSceneToTimeline(
        projectId: Long,
        backgroundAsset: ImportedMediaAsset?,
        replaceFirstClipWithBackground: Boolean,
        cartoonLayers: List<com.example.cartoon.CartoonLayerSpec>,
    ): List<Long> {
        if (backgroundAsset != null) {
            val existingClips = mediaClipDao.getClipsForProject(projectId)
            if (existingClips.isEmpty()) {
                addImportedClips(projectId, listOf(backgroundAsset))
            } else if (replaceFirstClipWithBackground) {
                val first = existingClips.first()
                mediaClipDao.updateClip(
                    first.copy(
                        uri = backgroundAsset.uri,
                        displayName = backgroundAsset.displayName,
                        mediaType = backgroundAsset.mediaType.id,
                        durationMs = backgroundAsset.durationMs,
                        sourceDurationMs = backgroundAsset.durationMs,
                        trimStartMs = 0L,
                        trimEndMs = backgroundAsset.durationMs,
                        width = backgroundAsset.width,
                        height = backgroundAsset.height,
                        fileSizeBytes = backgroundAsset.fileSizeBytes,
                        hasAudio = backgroundAsset.hasAudio,
                    )
                )
            }
        }

        // Remove previous cartoon layers so z-order, edits, and deletions stay cleanly synced
        // while preserving all non-cartoon OVL/TXT/STK/AUD tracks (Reel Cutouts, captions, voiceovers, music).
        val existingItems = timelineTrackItemDao.getTrackItems(projectId)
        existingItems.filter { it.isCartoonLayer }.forEach { old ->
            timelineTrackItemDao.deleteItemById(old.id)
        }

        val now = System.currentTimeMillis()
        val insertedIds = mutableListOf<Long>()
        cartoonLayers.sortedBy { it.zOrder }.forEachIndexed { idx, layer ->
            val normalized = layer.copy(zOrder = idx)
            val contentSummary = when (normalized.layerType) {
                com.example.cartoon.CartoonLayerType.BACKGROUND -> normalized.backgroundStyle.label
                com.example.cartoon.CartoonLayerType.SPEECH_BUBBLE -> normalized.bubbleText
                com.example.cartoon.CartoonLayerType.TEXT -> normalized.bubbleText
                com.example.cartoon.CartoonLayerType.PROP -> normalized.propType.label
                com.example.cartoon.CartoonLayerType.CHARACTER -> normalized.characterStyle.label
                com.example.cartoon.CartoonLayerType.AUDIO -> normalized.mediaUri.ifBlank { normalized.label }
                com.example.cartoon.CartoonLayerType.VIDEO -> normalized.mediaUri.ifBlank { normalized.label }
            }
            val entity = TimelineTrackItemEntity(
                projectId = projectId,
                trackType = normalized.layerType.trackTypeId,
                label = normalized.label.ifBlank { contentSummary },
                content = contentSummary,
                startMs = normalized.startMs.coerceAtLeast(0L),
                durationMs = normalized.durationMs.coerceAtLeast(300L),
                posX = normalized.posX.coerceIn(0.05f, 0.95f),
                posY = normalized.posY.coerceIn(0.05f, 0.95f),
                scale = normalized.scale.coerceIn(0.35f, 2.5f),
                rotationDegrees = normalized.rotationDeg.coerceIn(-180f, 180f),
                volume = normalized.audioVolume.coerceIn(0f, 2f),
                cartoonPayload = normalized.toJsonString(),
                zOrder = idx,
                flipHorizontal = normalized.flipHorizontal,
                isLocked = normalized.isLocked,
                createdAtMs = now + idx,
            )
            insertedIds.add(timelineTrackItemDao.insertItem(entity))
        }

        syncProjectSummary(projectId)
        return insertedIds
    }

    // --- 3D Animation System Scene Persistence ---

    suspend fun saveThreeDSceneToTimeline(
        projectId: Long,
        backgroundAsset: ImportedMediaAsset?,
        replaceFirstClipWithBackground: Boolean,
        threeDLayers: List<com.example.threed.ThreeDLayerSpec>,
    ): List<Long> {
        val now = System.currentTimeMillis()
        if (backgroundAsset != null) {
            val existingClips = mediaClipDao.getClipsForProject(projectId)
            if (existingClips.isEmpty()) {
                addImportedClips(projectId, listOf(backgroundAsset))
            } else if (replaceFirstClipWithBackground) {
                val first = existingClips.first()
                mediaClipDao.updateClip(
                    first.copy(
                        uri = backgroundAsset.uri,
                        displayName = backgroundAsset.displayName,
                        mediaType = backgroundAsset.mediaType.id,
                        durationMs = backgroundAsset.durationMs,
                        sourceDurationMs = backgroundAsset.durationMs,
                        trimStartMs = 0L,
                        trimEndMs = backgroundAsset.durationMs,
                        width = backgroundAsset.width,
                        height = backgroundAsset.height,
                        fileSizeBytes = backgroundAsset.fileSizeBytes,
                    )
                )
            }
        }

        val existingItems = timelineTrackItemDao.getTrackItems(projectId)
        existingItems.filter { it.isThreeDLayer }.forEach { old ->
            timelineTrackItemDao.deleteItemById(old.id)
        }

        val insertedIds = mutableListOf<Long>()
        threeDLayers.sortedBy { it.zOrder }.forEachIndexed { idx, spec ->
            val normalized = spec.copy(zOrder = idx)
            val contentSummary = "3D · ${normalized.modelPreset.label} (${normalized.action.label})"
            val entity = TimelineTrackItemEntity(
                projectId = projectId,
                trackType = TrackType.OVERLAY.id,
                label = normalized.label.ifBlank { contentSummary },
                content = contentSummary,
                startMs = normalized.startMs.coerceAtLeast(0L),
                durationMs = normalized.durationMs.coerceAtLeast(300L),
                posX = 0.5f,
                posY = 0.5f,
                scale = normalized.baseTransform.scaleX.coerceIn(0.25f, 2.5f),
                rotationDegrees = normalized.baseTransform.rotY.coerceIn(-180f, 180f),
                zOrder = idx,
                threeDPayload = normalized.toJsonString(),
                createdAtMs = now + idx,
            )
            insertedIds.add(timelineTrackItemDao.insertItem(entity))
        }

        syncProjectSummary(projectId)
        return insertedIds
    }

    // --- Project Management ---

    suspend fun renameProject(projectId: Long, newTitle: String) {
        val trimmed = newTitle.trim()
        if (trimmed.isNotEmpty()) {
            projectDao.renameProject(projectId, trimmed, System.currentTimeMillis())
        }
    }

    suspend fun duplicateProject(projectId: Long): Long? {
        val source = projectDao.getProjectById(projectId) ?: return null
        val now = System.currentTimeMillis()
        val copy = source.copy(
            id = 0L,
            title = "${source.title} (Copy)",
            createdAtMs = now,
            updatedAtMs = now,
        )
        val newProjectId = projectDao.insertProject(copy)
        val sourceClips = mediaClipDao.getClipsForProject(projectId)
        if (sourceClips.isNotEmpty()) {
            mediaClipDao.insertClips(
                sourceClips.map { clip -> clip.copy(id = 0L, projectId = newProjectId, addedAtMs = now) }
            )
        }
        val sourceTracks = timelineTrackItemDao.getTrackItems(projectId)
        if (sourceTracks.isNotEmpty()) {
            timelineTrackItemDao.insertItems(
                sourceTracks.map { item -> item.copy(id = 0L, projectId = newProjectId, createdAtMs = now) }
            )
        }
        return newProjectId
    }

    suspend fun setDraftStatus(projectId: Long, isDraft: Boolean) {
        projectDao.updateDraftStatus(projectId, isDraft, System.currentTimeMillis())
    }

    suspend fun updateProjectSpecs(
        projectId: Long,
        aspectRatio: AspectRatioPreset,
        targetFps: Int,
        targetResolution: String,
    ) {
        val existing = projectDao.getProjectById(projectId) ?: return
        projectDao.updateProject(
            existing.copy(
                aspectRatio = aspectRatio.id,
                targetFps = targetFps,
                targetResolution = targetResolution,
                updatedAtMs = System.currentTimeMillis(),
            )
        )
    }

    suspend fun updateProjectThumbnail(
        projectId: Long,
        thumbnailUri: String?,
    ) {
        val existing = projectDao.getProjectById(projectId) ?: return
        projectDao.updateProject(
            existing.copy(
                thumbnailUri = thumbnailUri,
                updatedAtMs = System.currentTimeMillis(),
            )
        )
    }

    suspend fun deleteProject(projectId: Long) {
        projectDao.deleteProjectById(projectId)
    }

    suspend fun getProjectSnapshot(projectId: Long): ProjectEntity? =
        projectDao.getProjectById(projectId)

    suspend fun insertExportRecord(record: ExportRecordEntity): Long =
        exportRecordDao.insertExport(record)

    suspend fun updateExportGalleryUri(exportId: Long, galleryUri: String) {
        exportRecordDao.updateGalleryUri(exportId, galleryUri)
    }

    suspend fun getExportRecordById(exportId: Long): ExportRecordEntity? =
        exportRecordDao.getExportById(exportId)

    suspend fun deleteExportRecord(exportId: Long) {
        exportRecordDao.deleteExportById(exportId)
    }

    private suspend fun reindexClips(projectId: Long) {
        val remaining = mediaClipDao.getClipsForProject(projectId)
        if (remaining.isNotEmpty()) {
            val reindexed = remaining.mapIndexed { idx, clip -> clip.copy(orderIndex = idx) }
            mediaClipDao.updateClips(reindexed)
        }
    }

    private suspend fun syncProjectSummary(projectId: Long) {
        val project = projectDao.getProjectById(projectId) ?: return
        val clips = mediaClipDao.getClipsForProject(projectId)
        val trackItems = timelineTrackItemDao.getTrackItems(projectId)
        val mainDuration = clips.sumOf { it.durationMs }
        val secondaryMaxEnd = trackItems.maxOfOrNull { it.endMs } ?: 0L
        val totalDuration = maxOf(mainDuration, secondaryMaxEnd)
        val firstThumbUri = clips.firstOrNull()?.uri
        projectDao.updateProject(
            project.copy(
                clipCount = clips.size,
                durationMs = totalDuration,
                thumbnailUri = firstThumbUri,
                updatedAtMs = System.currentTimeMillis(),
            )
        )
    }
}
