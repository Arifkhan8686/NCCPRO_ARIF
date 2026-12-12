package com.example

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.VideoFrameDecoder
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.data.local.NccProDatabase
import com.example.data.local.UserPreferencesDataStore
import com.example.data.repository.ProjectRepository
import com.example.data.repository.TemplateRepository
import com.example.media.MediaImportManager
import java.io.File

class NccProApplication : Application(), ImageLoaderFactory {

    val database: NccProDatabase by lazy { NccProDatabase.getInstance(this) }

    val mediaImportManager: MediaImportManager by lazy { MediaImportManager(this) }

    val projectRepository: ProjectRepository by lazy {
        ProjectRepository(
            projectDao = database.projectDao(),
            exportRecordDao = database.exportRecordDao(),
            mediaClipDao = database.mediaClipDao(),
            timelineTrackItemDao = database.timelineTrackItemDao(),
        )
    }

    val templateRepository: TemplateRepository by lazy { TemplateRepository() }

    val preferencesDataStore: UserPreferencesDataStore by lazy {
        UserPreferencesDataStore(this)
    }

    val geminiStudioService: com.example.ai.GeminiStudioService by lazy {
        com.example.ai.GeminiStudioService()
    }

    val exportManager: com.example.media.export.ExportManager by lazy {
        com.example.media.export.ExportManager(
            appContext = this,
            projectRepository = projectRepository,
        )
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .components {
                add(VideoFrameDecoder.Factory())
            }
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.20)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(File(cacheDir, "ncc_thumb_cache"))
                    .maxSizeBytes(64L * 1024L * 1024L)
                    .build()
            }
            .respectCacheHeaders(false)
            .crossfade(true)
            .build()
    }
}
