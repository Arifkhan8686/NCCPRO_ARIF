package com.example.media

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.model.MediaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class ImportedMediaAsset(
    val uri: String,
    val displayName: String,
    val mediaType: MediaType,
    val durationMs: Long,
    val width: Int,
    val height: Int,
    val rotationDegrees: Int,
    val fileSizeBytes: Long,
    val hasAudio: Boolean,
)

data class ImportedAudioAsset(
    val uri: String,
    val displayName: String,
    val durationMs: Long,
    val waveformPeaks: List<Float>,
)

class MediaImportManager(private val appContext: Context) {

    companion object {
        const val DEFAULT_PHOTO_DURATION_MS = 3_000L
        private const val FALLBACK_VIDEO_DURATION_MS = 5_000L
    }

    suspend fun importAudioUri(
        projectId: Long,
        sourceUri: Uri,
    ): ImportedAudioAsset? = withContext(Dispatchers.IO) {
        runCatching {
            val (rawName, _) = queryDisplayNameAndSize(sourceUri)
            val audioDir = File(appContext.filesDir, "projects/project_$projectId/audio").apply {
                if (!exists()) mkdirs()
            }
            val safeName = rawName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val ext = safeName.substringAfterLast('.', missingDelimiterValue = "").ifBlank { "m4a" }
            val baseName = safeName.substringBeforeLast('.').take(36).ifBlank { "music" }
            val targetFile = File(audioDir, "music_${System.currentTimeMillis()}_${baseName}.$ext")

            val durableUri = runCatching {
                appContext.contentResolver.openInputStream(sourceUri)?.use { input ->
                    FileOutputStream(targetFile).use { output ->
                        input.copyTo(output, bufferSize = 64 * 1024)
                    }
                } ?: return@runCatching sourceUri
                Uri.fromFile(targetFile)
            }.getOrElse { sourceUri }

            val retriever = MediaMetadataRetriever()
            var durationMs = 6_000L
            try {
                if (durableUri.scheme == "file" && durableUri.path != null) {
                    retriever.setDataSource(durableUri.path)
                } else {
                    retriever.setDataSource(appContext, durableUri)
                }
                durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull()
                    ?.coerceAtLeast(500L)
                    ?: 6_000L
            } catch (_: Exception) {
                // Retain fallback duration
            } finally {
                runCatching { retriever.release() }
            }

            val peaks = com.example.media.audio.AudioWaveformExtractor.extractPeaks(
                context = appContext,
                uriString = durableUri.toString(),
            )

            ImportedAudioAsset(
                uri = durableUri.toString(),
                displayName = rawName.substringBeforeLast('.').ifBlank { "Music Track" },
                durationMs = durationMs,
                waveformPeaks = peaks,
            )
        }.getOrNull()
    }

    suspend fun synthesizeSoundEffect(
        projectId: Long,
        sfx: com.example.media.audio.StudioSoundEffect,
    ): ImportedAudioAsset {
        val (uri, peaks) = com.example.media.audio.SoundEffectSynthesizer.renderToProjectAudio(
            context = appContext,
            projectId = projectId,
            sfx = sfx,
        )
        return ImportedAudioAsset(
            uri = uri.toString(),
            displayName = sfx.name,
            durationMs = sfx.durationMs,
            waveformPeaks = peaks,
        )
    }

    suspend fun extractAudioFromVideoClip(
        projectId: Long,
        videoUriString: String,
        baseDisplayName: String,
        trimStartMs: Long,
        trimEndMs: Long,
    ): com.example.media.audio.ExtractedAudioResult? =
        com.example.media.audio.AudioExtractor.extractAudioFromVideo(
            context = appContext,
            projectId = projectId,
            videoUriString = videoUriString,
            baseDisplayName = baseDisplayName,
            trimStartMs = trimStartMs,
            trimEndMs = trimEndMs,
        )

    suspend fun applyNoiseReductionToAudio(
        projectId: Long,
        sourceUriString: String,
        strength: Float,
    ): com.example.media.audio.NoiseReductionResult? =
        com.example.media.audio.AudioNoiseReducer.applyNoiseReduction(
            context = appContext,
            projectId = projectId,
            sourceUriString = sourceUriString,
            strength = strength,
        )

    suspend fun extractWaveformPeaks(uriString: String): List<Float> =
        com.example.media.audio.AudioWaveformExtractor.extractPeaks(appContext, uriString)

    suspend fun importSubtitleFile(uri: Uri): List<com.example.media.captions.TimedCaptionCue> =
        com.example.media.captions.SubtitleParser.parseFromUri(appContext, uri)

    suspend fun exportSubtitleFile(
        projectId: Long,
        projectTitle: String,
        cues: List<com.example.media.captions.TimedCaptionCue>,
    ): java.io.File? =
        com.example.media.captions.SubtitleParser.writeSrtFile(
            context = appContext,
            projectId = projectId,
            projectTitle = projectTitle,
            cues = cues,
        )

    suspend fun importUris(
        projectId: Long,
        uris: List<Uri>,
        defaultPhotoDurationMs: Long = DEFAULT_PHOTO_DURATION_MS,
    ): List<ImportedMediaAsset> = withContext(Dispatchers.IO) {
        uris.mapNotNull { uri ->
            runCatching {
                importSingleUri(
                    projectId = projectId,
                    sourceUri = uri,
                    defaultPhotoDurationMs = defaultPhotoDurationMs,
                )
            }.getOrNull()
        }
    }

    suspend fun extractFreezeFrame(
        projectId: Long,
        sourceUriString: String,
        sourceTimeMs: Long,
        baseDisplayName: String,
        freezeDurationMs: Long = DEFAULT_PHOTO_DURATION_MS,
    ): ImportedMediaAsset? = withContext(Dispatchers.IO) {
        val uri = Uri.parse(sourceUriString)
        val retriever = MediaMetadataRetriever()
        try {
            if (uri.scheme == "file" && uri.path != null) {
                retriever.setDataSource(uri.path)
            } else {
                retriever.setDataSource(appContext, uri)
            }
            val timeUs = (sourceTimeMs.coerceAtLeast(0L)) * 1_000L
            val bitmap = retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST)
                ?: retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: return@withContext null

            val mediaDir = File(appContext.filesDir, "projects/project_$projectId/media").apply {
                if (!exists()) mkdirs()
            }
            val cleanBase = baseDisplayName.substringBeforeLast('.')
                .replace(Regex("[^a-zA-Z0-9._-]"), "_")
                .take(28)
                .ifBlank { "frame" }
            val outFile = File(mediaDir, "freeze_${System.currentTimeMillis()}_${cleanBase}.jpg")
            FileOutputStream(outFile).use { fos ->
                bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 92, fos)
            }
            val width = bitmap.width
            val height = bitmap.height
            bitmap.recycle()

            ImportedMediaAsset(
                uri = Uri.fromFile(outFile).toString(),
                displayName = "Freeze · $cleanBase",
                mediaType = MediaType.PHOTO,
                durationMs = freezeDurationMs,
                width = width,
                height = height,
                rotationDegrees = 0,
                fileSizeBytes = outFile.length(),
                hasAudio = false,
            )
        } catch (_: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun importSingleUri(
        projectId: Long,
        sourceUri: Uri,
        defaultPhotoDurationMs: Long,
    ): ImportedMediaAsset {
        val resolver = appContext.contentResolver
        val mimeType = resolver.getType(sourceUri).orEmpty().lowercase()
        val (rawName, rawSize) = queryDisplayNameAndSize(sourceUri)
        val isVideo = mimeType.startsWith("video/") ||
            (!mimeType.startsWith("image/") && hasVideoExtension(rawName))
        val mediaType = if (isVideo) MediaType.VIDEO else MediaType.PHOTO

        val durableUri = ensureDurableUri(
            projectId = projectId,
            sourceUri = sourceUri,
            displayName = rawName,
            mediaType = mediaType,
        )

        return if (mediaType == MediaType.VIDEO) {
            extractVideoMetadata(
                uri = durableUri,
                displayName = rawName,
                fallbackSize = rawSize,
            )
        } else {
            extractPhotoMetadata(
                uri = durableUri,
                displayName = rawName,
                fallbackSize = rawSize,
                durationMs = defaultPhotoDurationMs,
            )
        }
    }

    private fun ensureDurableUri(
        projectId: Long,
        sourceUri: Uri,
        displayName: String,
        mediaType: MediaType,
    ): Uri {
        val persistableGranted = runCatching {
            appContext.contentResolver.takePersistableUriPermission(
                sourceUri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
            true
        }.getOrDefault(false)

        if (persistableGranted && mediaType == MediaType.VIDEO) {
            return sourceUri
        }

        // Copy media into app-private project storage so Photo Picker URIs stay valid after restart.
        val mediaDir = File(appContext.filesDir, "projects/project_$projectId/media").apply {
            if (!exists()) mkdirs()
        }
        val safeName = displayName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val ext = safeName.substringAfterLast('.', missingDelimiterValue = "")
            .ifBlank { if (mediaType == MediaType.VIDEO) "mp4" else "jpg" }
        val baseName = safeName.substringBeforeLast('.').take(36).ifBlank { "clip" }
        val targetFile = File(mediaDir, "${System.currentTimeMillis()}_${baseName}.$ext")

        return runCatching {
            appContext.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(targetFile).use { output ->
                    input.copyTo(output, bufferSize = 64 * 1024)
                }
            } ?: return sourceUri
            Uri.fromFile(targetFile)
        }.getOrElse {
            sourceUri
        }
    }

    private fun extractVideoMetadata(
        uri: Uri,
        displayName: String,
        fallbackSize: Long,
    ): ImportedMediaAsset {
        var durationMs = FALLBACK_VIDEO_DURATION_MS
        var width = 0
        var height = 0
        var rotation = 0
        var hasAudio = false

        val retriever = MediaMetadataRetriever()
        try {
            if (uri.scheme == "file" && uri.path != null) {
                retriever.setDataSource(uri.path)
            } else {
                retriever.setDataSource(appContext, uri)
            }
            durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()
                ?.coerceAtLeast(250L)
                ?: FALLBACK_VIDEO_DURATION_MS
            width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                ?.toIntOrNull() ?: 0
            height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                ?.toIntOrNull() ?: 0
            rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)
                ?.toIntOrNull() ?: 0
            hasAudio = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO) != null
        } catch (_: Exception) {
            // Retain fallback metadata if codec header cannot be parsed on this device
        } finally {
            runCatching { retriever.release() }
        }

        val resolvedWidth = if (rotation == 90 || rotation == 270) height else width
        val resolvedHeight = if (rotation == 90 || rotation == 270) width else height
        val fileSize = resolveFileSize(uri, fallbackSize)

        return ImportedMediaAsset(
            uri = uri.toString(),
            displayName = displayName,
            mediaType = MediaType.VIDEO,
            durationMs = durationMs,
            width = resolvedWidth,
            height = resolvedHeight,
            rotationDegrees = rotation,
            fileSizeBytes = fileSize,
            hasAudio = hasAudio,
        )
    }

    private fun extractPhotoMetadata(
        uri: Uri,
        displayName: String,
        fallbackSize: Long,
        durationMs: Long,
    ): ImportedMediaAsset {
        var width = 0
        var height = 0

        runCatching {
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            if (uri.scheme == "file" && uri.path != null) {
                BitmapFactory.decodeFile(uri.path, options)
            } else {
                appContext.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, options)
                }
            }
            width = options.outWidth.coerceAtLeast(0)
            height = options.outHeight.coerceAtLeast(0)
        }

        return ImportedMediaAsset(
            uri = uri.toString(),
            displayName = displayName,
            mediaType = MediaType.PHOTO,
            durationMs = durationMs,
            width = width,
            height = height,
            rotationDegrees = 0,
            fileSizeBytes = resolveFileSize(uri, fallbackSize),
            hasAudio = false,
        )
    }

    private fun queryDisplayNameAndSize(uri: Uri): Pair<String, Long> {
        var name = uri.lastPathSegment?.substringAfterLast('/') ?: "Media Clip"
        var size = 0L
        runCatching {
            appContext.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) {
                        cursor.getString(nameIdx)?.takeIf { it.isNotBlank() }?.let { name = it }
                    }
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                        size = cursor.getLong(sizeIdx)
                    }
                }
            }
        }
        return name to size
    }

    private fun resolveFileSize(uri: Uri, fallback: Long): Long {
        if (uri.scheme == "file" && uri.path != null) {
            val length = File(uri.path!!).length()
            if (length > 0L) return length
        }
        return fallback
    }

    private fun hasVideoExtension(fileName: String): Boolean {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        return ext in setOf("mp4", "mov", "mkv", "webm", "3gp", "m4v", "avi")
    }
}
