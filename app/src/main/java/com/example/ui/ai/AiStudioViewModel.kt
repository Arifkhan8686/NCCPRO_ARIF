package com.example.ui.ai

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ai.AiBackdropPreset
import com.example.ai.AiColorEnhancementPlan
import com.example.ai.AiGeneratedVideoScene
import com.example.ai.AiImageStylePreset
import com.example.ai.AiMediaBridge
import com.example.ai.AiOperationState
import com.example.ai.AiStudioCatalog
import com.example.ai.AiToolId
import com.example.ai.AiTranslatedCaptionResult
import com.example.ai.AiTranslationLanguage
import com.example.ai.AiVoiceEnhancementPlan
import com.example.ai.GeminiStudioService
import com.example.data.local.MediaClipEntity
import com.example.data.local.TimelineTrackItemEntity
import com.example.data.model.AspectRatioPreset
import com.example.data.model.MediaType
import com.example.data.model.ProjectType
import com.example.data.model.StudioTextPresets
import com.example.data.model.SubtitleStylePreset
import com.example.data.model.TrackType
import com.example.data.repository.ProjectRepository
import com.example.media.ImportedMediaAsset
import com.example.media.MediaImportManager
import com.example.media.audio.AudioWaveformExtractor
import com.example.media.audio.NoiseReductionResult
import com.example.media.captions.TimedCaptionCue
import com.google.firebase.ai.type.QuotaExceededException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "AiStudioViewModel"

data class AiVoiceMasterOutput(
    val plan: AiVoiceEnhancementPlan,
    val dspResult: NoiseReductionResult,
    val originalAudioUri: String,
    val sourceTrackItemId: Long?,
    val sourceLabel: String,
    val durationMs: Long,
    val sourceVideoUri: Uri? = null,
)

data class AiCaptionsOutput(
    val detectedLanguage: String,
    val cues: List<TimedCaptionCue>,
    val sourceLabel: String,
    val sourceVideoUri: Uri? = null,
)

data class AiStoryboardOutput(
    val title: String,
    val scenes: List<AiGeneratedVideoScene>,
)

data class AiStudioUiState(
    val activeTool: AiToolId? = null,
    // Shared source preview for photo/frame tools (BG Remover, Object Removal, Image Enhancer)
    val sourceBitmap: Bitmap? = null,
    val sourceLabel: String = "",
    val sourceClipId: Long? = null,
    // Standalone media URIs for creating complete pre-applied projects from Home AI Studio
    val videoEnhanceSourceUri: Uri? = null,
    val videoEnhanceSourceLabel: String = "",
    val importedTranslationCues: List<TimedCaptionCue> = emptyList(),
    // Tool-specific operation states
    val imageGenState: AiOperationState<Bitmap> = AiOperationState.Idle,
    val bgRemoveState: AiOperationState<Bitmap> = AiOperationState.Idle,
    val objectRemoveState: AiOperationState<Bitmap> = AiOperationState.Idle,
    val imageEnhanceBitmapState: AiOperationState<Bitmap> = AiOperationState.Idle,
    val videoEnhancePlanState: AiOperationState<AiColorEnhancementPlan> = AiOperationState.Idle,
    val autoCaptionsState: AiOperationState<AiCaptionsOutput> = AiOperationState.Idle,
    val textToVideoState: AiOperationState<AiStoryboardOutput> = AiOperationState.Idle,
    val voiceEnhanceState: AiOperationState<AiVoiceMasterOutput> = AiOperationState.Idle,
    val subtitleTranslateState: AiOperationState<AiTranslatedCaptionResult> = AiOperationState.Idle,
    // Action feedback
    val isSavingToProject: Boolean = false,
    val feedbackMessage: String? = null,
)

class AiStudioViewModel(
    private val appContext: Context,
    private val geminiService: GeminiStudioService,
    private val projectRepository: ProjectRepository,
    private val mediaImportManager: MediaImportManager,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AiStudioUiState())
    val uiState: StateFlow<AiStudioUiState> = _uiState.asStateFlow()

    fun selectTool(tool: AiToolId?) {
        _uiState.update { it.copy(activeTool = tool) }
    }

    fun consumeFeedback() {
        _uiState.update { it.copy(feedbackMessage = null) }
    }

    fun clearToolResult(tool: AiToolId) {
        _uiState.update {
            when (tool) {
                AiToolId.IMAGE_GENERATION -> it.copy(imageGenState = AiOperationState.Idle)
                AiToolId.BACKGROUND_REMOVER -> it.copy(bgRemoveState = AiOperationState.Idle)
                AiToolId.OBJECT_REMOVAL -> it.copy(objectRemoveState = AiOperationState.Idle)
                AiToolId.IMAGE_ENHANCER -> it.copy(imageEnhanceBitmapState = AiOperationState.Idle)
                AiToolId.VIDEO_ENHANCER -> it.copy(videoEnhancePlanState = AiOperationState.Idle)
                AiToolId.AUTO_CAPTIONS -> it.copy(autoCaptionsState = AiOperationState.Idle)
                AiToolId.TEXT_TO_VIDEO -> it.copy(textToVideoState = AiOperationState.Idle)
                AiToolId.VOICE_ENHANCEMENT -> it.copy(voiceEnhanceState = AiOperationState.Idle)
                AiToolId.SUBTITLE_TRANSLATION -> it.copy(subtitleTranslateState = AiOperationState.Idle)
            }
        }
    }

    // --- Source Loading (Photo Picker or Active Timeline Clip Frame) ---

    fun loadSourceFromClip(clip: MediaClipEntity, frameTimeMs: Long = 0L) {
        viewModelScope.launch {
            val mediaType = MediaType.fromId(clip.mediaType)
            val bitmap = AiMediaBridge.loadScaledBitmap(
                context = appContext,
                uriString = clip.uri,
                mediaType = mediaType,
                frameTimeMs = frameTimeMs.coerceIn(clip.trimStartMs, clip.effectiveTrimEndMs),
            )
            if (bitmap != null) {
                _uiState.update {
                    it.copy(
                        sourceBitmap = bitmap,
                        sourceLabel = clip.displayName,
                        sourceClipId = clip.id,
                    )
                }
            } else {
                _uiState.update { it.copy(feedbackMessage = "Could not load frame from ${clip.displayName}") }
            }
        }
    }

    fun loadSourceFromUri(uri: Uri) {
        viewModelScope.launch {
            val mime = runCatching { appContext.contentResolver.getType(uri).orEmpty() }.getOrDefault("")
            val isVideo = mime.startsWith("video/")
            val bitmap = if (isVideo) {
                AiMediaBridge.extractVideoFrame(appContext, uri.toString(), 500L)
            } else {
                AiMediaBridge.decodeImageUri(appContext, uri)
            }
            if (bitmap != null) {
                _uiState.update {
                    it.copy(
                        sourceBitmap = bitmap,
                        sourceLabel = uri.lastPathSegment?.substringAfterLast('/') ?: "Selected Media",
                        sourceClipId = null,
                    )
                }
            } else {
                _uiState.update { it.copy(feedbackMessage = "Could not decode selected media") }
            }
        }
    }

    // --- 1. AI Image Generation ---

    fun runImageGeneration(
        prompt: String,
        style: AiImageStylePreset?,
        aspectRatio: AspectRatioPreset,
        useProModel: Boolean,
    ) {
        val clean = prompt.trim()
        if (clean.isEmpty()) {
            _uiState.update { it.copy(imageGenState = AiOperationState.Error("Enter a visual prompt to generate an image.")) }
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    imageGenState = AiOperationState.Loading(
                        if (useProModel) "Generating studio image with Gemini Pro Image (30–60s)…"
                        else "Generating image with Nano Banana 2.1 (20–50s)…",
                    ),
                )
            }
            try {
                val bitmap = geminiService.generateImage(clean, style, aspectRatio, useProModel)
                _uiState.update { it.copy(imageGenState = AiOperationState.Success(bitmap)) }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Image generation timed out", e)
                _uiState.update {
                    it.copy(imageGenState = AiOperationState.Error("Image generation timed out after 60 seconds. Please retry."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Image generation failed", e)
                _uiState.update { it.copy(imageGenState = AiOperationState.Error(formatAiError(e))) }
            }
        }
    }

    // --- 2. AI Background Remover ---

    fun runBackgroundRemover(
        backdropPreset: AiBackdropPreset?,
        customBackdrop: String,
    ) {
        val source = _uiState.value.sourceBitmap
        if (source == null) {
            _uiState.update { it.copy(bgRemoveState = AiOperationState.Error("Pick a photo or select an active clip frame first.")) }
            return
        }
        val instruction = if (customBackdrop.isNotBlank()) {
            "Remove the original background completely and place the main subject cleanly in front of: ${customBackdrop.trim()}"
        } else {
            backdropPreset?.instruction ?: AiStudioCatalog.backdropPresets.first().instruction
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(bgRemoveState = AiOperationState.Loading("Segmenting subject & replacing backdrop (25–60s)…"))
            }
            try {
                val edited = geminiService.removeAndReplaceBackground(source, instruction)
                _uiState.update { it.copy(bgRemoveState = AiOperationState.Success(edited)) }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Background removal timed out", e)
                _uiState.update { it.copy(bgRemoveState = AiOperationState.Error("Background removal timed out after 60s. Please retry.")) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Background removal failed", e)
                _uiState.update { it.copy(bgRemoveState = AiOperationState.Error(formatAiError(e))) }
            }
        }
    }

    // --- 3. AI Object Removal ---

    fun runObjectRemoval(
        objectDescription: String,
        targetPoint: Pair<Float, Float>? = null,
    ) {
        val source = _uiState.value.sourceBitmap
        if (source == null) {
            _uiState.update { it.copy(objectRemoveState = AiOperationState.Error("Pick a photo or select a clip frame first.")) }
            return
        }
        if (objectDescription.isBlank()) {
            _uiState.update { it.copy(objectRemoveState = AiOperationState.Error("Describe what object you want removed.")) }
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(objectRemoveState = AiOperationState.Loading("Erasing '${objectDescription.trim()}' & inpainting frame (25–60s)…"))
            }
            try {
                val cleaned = geminiService.removeObjectFromImage(source, objectDescription, targetPoint)
                _uiState.update { it.copy(objectRemoveState = AiOperationState.Success(cleaned)) }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Object removal timed out", e)
                _uiState.update { it.copy(objectRemoveState = AiOperationState.Error("Object removal timed out after 60s. Please retry.")) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Object removal failed", e)
                _uiState.update { it.copy(objectRemoveState = AiOperationState.Error(formatAiError(e))) }
            }
        }
    }

    // --- 4. AI Image Enhancer (Studio Remaster) ---

    fun runImageRemaster(goal: String) {
        val source = _uiState.value.sourceBitmap
        if (source == null) {
            _uiState.update { it.copy(imageEnhanceBitmapState = AiOperationState.Error("Pick a photo or select a clip frame first.")) }
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(imageEnhanceBitmapState = AiOperationState.Loading("Remastering clarity, lighting & texture (25–60s)…"))
            }
            try {
                val remastered = geminiService.remasterImage(source, goal)
                _uiState.update { it.copy(imageEnhanceBitmapState = AiOperationState.Success(remastered)) }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Image remaster timed out", e)
                _uiState.update { it.copy(imageEnhanceBitmapState = AiOperationState.Error("Image enhancement timed out after 60s. Please retry.")) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Image remaster failed", e)
                _uiState.update { it.copy(imageEnhanceBitmapState = AiOperationState.Error(formatAiError(e))) }
            }
        }
    }

    // --- 5. AI Video Enhancer (Keyframe Multimodal Color & HDR Calibration) ---

    fun runVideoEnhancerOnClip(clip: MediaClipEntity, goalHint: String) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(videoEnhancePlanState = AiOperationState.Loading("Extracting keyframes & analyzing dynamic range…"))
            }
            try {
                val frames = if (clip.mediaType == MediaType.VIDEO.id) {
                    AiMediaBridge.extractSampleVideoFrames(
                        context = appContext,
                        uriString = clip.uri,
                        trimStartMs = clip.trimStartMs,
                        trimEndMs = clip.effectiveTrimEndMs,
                        count = 3,
                    )
                } else {
                    listOfNotNull(
                        AiMediaBridge.decodeImageUri(appContext, Uri.parse(clip.uri), maxDimension = 768),
                    )
                }
                if (frames.isEmpty()) {
                    _uiState.update {
                        it.copy(videoEnhancePlanState = AiOperationState.Error("Could not extract frames from '${clip.displayName}'."))
                    }
                    return@launch
                }
                val baseAdj = com.example.data.model.VideoAdjustments.fromClip(clip)
                val plan = geminiService.analyzeAndPlanColorEnhancement(frames, baseAdj, goalHint)
                _uiState.update { it.copy(videoEnhancePlanState = AiOperationState.Success(plan)) }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Video enhancer timed out", e)
                _uiState.update { it.copy(videoEnhancePlanState = AiOperationState.Error("Video analysis timed out. Please retry.")) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Video enhancer failed", e)
                _uiState.update { it.copy(videoEnhancePlanState = AiOperationState.Error(formatAiError(e))) }
            }
        }
    }

    fun runVideoEnhancerOnUri(uri: Uri, goalHint: String) {
        viewModelScope.launch {
            val label = uri.lastPathSegment?.substringAfterLast('/') ?: "Selected Video"
            _uiState.update {
                it.copy(
                    videoEnhanceSourceUri = uri,
                    videoEnhanceSourceLabel = label,
                    videoEnhancePlanState = AiOperationState.Loading("Inspecting media frames with Gemini Vision…"),
                )
            }
            try {
                val mime = runCatching { appContext.contentResolver.getType(uri).orEmpty() }.getOrDefault("")
                val frames = if (mime.startsWith("video/")) {
                    AiMediaBridge.extractSampleVideoFrames(appContext, uri.toString(), 0L, 6_000L, count = 3)
                } else {
                    listOfNotNull(AiMediaBridge.decodeImageUri(appContext, uri, 768))
                }
                if (frames.isEmpty()) {
                    _uiState.update { it.copy(videoEnhancePlanState = AiOperationState.Error("Unable to read frames from selected media.")) }
                    return@launch
                }
                val plan = geminiService.analyzeAndPlanColorEnhancement(
                    frames = frames,
                    baseAdjustments = com.example.data.model.VideoAdjustments(),
                    goalHint = goalHint,
                )
                _uiState.update { it.copy(videoEnhancePlanState = AiOperationState.Success(plan)) }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Video enhancer URI timed out", e)
                _uiState.update { it.copy(videoEnhancePlanState = AiOperationState.Error("Enhancement analysis timed out. Please retry.")) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Video enhancer URI failed", e)
                _uiState.update { it.copy(videoEnhancePlanState = AiOperationState.Error(formatAiError(e))) }
            }
        }
    }

    // --- 6. AI Auto Captions (Audio -> Timed Subtitles) ---

    fun runAutoCaptionsFromAudioUri(
        audioUriString: String,
        sourceLabel: String,
        languageHint: String,
    ) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(autoCaptionsState = AiOperationState.Loading("Reading audio & transcribing speech with Gemini…"))
            }
            try {
                val payload = AiMediaBridge.readAudioBytesForGemini(appContext, audioUriString).getOrThrow()
                val (detectedLang, cues) = geminiService.generateAutoCaptionsFromAudio(payload, languageHint)
                if (cues.isEmpty()) {
                    _uiState.update {
                        it.copy(autoCaptionsState = AiOperationState.Error("No clear speech detected in '$sourceLabel'."))
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            autoCaptionsState = AiOperationState.Success(
                                AiCaptionsOutput(
                                    detectedLanguage = detectedLang,
                                    cues = cues,
                                    sourceLabel = sourceLabel,
                                ),
                            ),
                        )
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Auto captions timed out", e)
                _uiState.update { it.copy(autoCaptionsState = AiOperationState.Error("Transcription timed out. Try a shorter clip.")) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Auto captions failed", e)
                _uiState.update { it.copy(autoCaptionsState = AiOperationState.Error(formatAiError(e))) }
            }
        }
    }

    fun runAutoCaptionsFromVideoClip(
        projectId: Long,
        clip: MediaClipEntity,
        languageHint: String,
    ) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(autoCaptionsState = AiOperationState.Loading("Extracting audio from '${clip.displayName}'…"))
            }
            try {
                val extracted = mediaImportManager.extractAudioFromVideoClip(
                    projectId = projectId,
                    videoUriString = clip.uri,
                    baseDisplayName = clip.displayName,
                    trimStartMs = clip.trimStartMs,
                    trimEndMs = clip.effectiveTrimEndMs,
                )
                if (extracted == null) {
                    _uiState.update {
                        it.copy(autoCaptionsState = AiOperationState.Error("Selected video clip has no audio track to transcribe."))
                    }
                    return@launch
                }
                _uiState.update {
                    it.copy(autoCaptionsState = AiOperationState.Loading("Transcribing speech into timed captions…"))
                }
                val payload = AiMediaBridge.readAudioBytesForGemini(appContext, extracted.uri).getOrThrow()
                val (detectedLang, cues) = geminiService.generateAutoCaptionsFromAudio(payload, languageHint)
                if (cues.isEmpty()) {
                    _uiState.update {
                        it.copy(autoCaptionsState = AiOperationState.Error("No spoken dialogue detected in '${clip.displayName}'."))
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            autoCaptionsState = AiOperationState.Success(
                                AiCaptionsOutput(
                                    detectedLanguage = detectedLang,
                                    cues = cues,
                                    sourceLabel = clip.displayName,
                                ),
                            ),
                        )
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Video auto captions timed out", e)
                _uiState.update { it.copy(autoCaptionsState = AiOperationState.Error("Auto captions timed out. Try a shorter clip.")) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Video auto captions failed", e)
                _uiState.update { it.copy(autoCaptionsState = AiOperationState.Error(formatAiError(e))) }
            }
        }
    }

    fun runAutoCaptionsFromPickedVideo(
        videoUri: Uri,
        languageHint: String,
    ) {
        viewModelScope.launch {
            val label = videoUri.lastPathSegment?.substringAfterLast('/') ?: "Video Clip"
            _uiState.update {
                it.copy(autoCaptionsState = AiOperationState.Loading("Extracting audio track from '$label'…"))
            }
            try {
                val extracted = mediaImportManager.extractAudioFromVideoClip(
                    projectId = 0L,
                    videoUriString = videoUri.toString(),
                    baseDisplayName = label,
                    trimStartMs = 0L,
                    trimEndMs = 0L,
                )
                if (extracted == null) {
                    _uiState.update {
                        it.copy(autoCaptionsState = AiOperationState.Error("Selected video has no audio track to transcribe."))
                    }
                    return@launch
                }
                _uiState.update {
                    it.copy(autoCaptionsState = AiOperationState.Loading("Transcribing speech into timed captions…"))
                }
                val payload = AiMediaBridge.readAudioBytesForGemini(appContext, extracted.uri).getOrThrow()
                val (detectedLang, cues) = geminiService.generateAutoCaptionsFromAudio(payload, languageHint)
                if (cues.isEmpty()) {
                    _uiState.update {
                        it.copy(autoCaptionsState = AiOperationState.Error("No spoken dialogue detected in '$label'."))
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            autoCaptionsState = AiOperationState.Success(
                                AiCaptionsOutput(
                                    detectedLanguage = detectedLang,
                                    cues = cues,
                                    sourceLabel = label,
                                    sourceVideoUri = videoUri,
                                ),
                            ),
                        )
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Picked video auto captions timed out", e)
                _uiState.update { it.copy(autoCaptionsState = AiOperationState.Error("Auto captions timed out. Try a shorter video.")) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Picked video auto captions failed", e)
                _uiState.update { it.copy(autoCaptionsState = AiOperationState.Error(formatAiError(e))) }
            }
        }
    }

    // --- 7. AI Text to Video (Storyboard + 3–4 Generated Cinematic Scenes) ---

    fun runTextToVideo(
        conceptPrompt: String,
        stylePreset: AiImageStylePreset,
        aspectRatio: AspectRatioPreset,
        sceneCount: Int = 3,
    ) {
        val clean = conceptPrompt.trim()
        if (clean.isEmpty()) {
            _uiState.update { it.copy(textToVideoState = AiOperationState.Error("Describe the video story or scene you want to create.")) }
            return
        }
        val clampedCount = sceneCount.coerceIn(3, 4)
        viewModelScope.launch {
            _uiState.update {
                it.copy(textToVideoState = AiOperationState.Loading("Planning $clampedCount-scene storyboard & transitions…"))
            }
            try {
                val (title, scenes) = geminiService.planTextToVideoStoryboard(clean, stylePreset, aspectRatio, clampedCount)
                val generated = mutableListOf<AiGeneratedVideoScene>()
                for ((idx, scene) in scenes.withIndex()) {
                    _uiState.update {
                        it.copy(
                            textToVideoState = AiOperationState.Loading(
                                "Rendering Scene ${idx + 1} of ${scenes.size}: ${scene.sceneTitle}…",
                            ),
                        )
                    }
                    val bmp = geminiService.generateImage(
                        prompt = scene.imagePrompt,
                        stylePreset = stylePreset,
                        aspectRatio = aspectRatio,
                        useProModel = false,
                    )
                    generated.add(AiGeneratedVideoScene(scene = scene, bitmap = bmp))
                }
                _uiState.update {
                    it.copy(
                        textToVideoState = AiOperationState.Success(
                            AiStoryboardOutput(title = title, scenes = generated),
                        ),
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Text to Video timed out", e)
                _uiState.update { it.copy(textToVideoState = AiOperationState.Error("Scene rendering timed out. Please retry.")) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Text to Video failed", e)
                _uiState.update { it.copy(textToVideoState = AiOperationState.Error(formatAiError(e))) }
            }
        }
    }

    // --- 8. AI Voice Enhancement (Gemini Acoustic Audit + Studio PCM DSP Master) ---

    fun runVoiceEnhancement(
        projectId: Long,
        audioUriString: String,
        sourceTrackItemId: Long?,
        sourceLabel: String,
        goal: String,
        sourceVideoUri: Uri? = null,
    ) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(voiceEnhanceState = AiOperationState.Loading("Auditing voice acoustics with Gemini…"))
            }
            try {
                val payload = AiMediaBridge.readAudioBytesForGemini(appContext, audioUriString).getOrThrow()
                val plan = geminiService.analyzeVoiceAndPlanEnhancement(payload, goal)
                _uiState.update {
                    it.copy(voiceEnhanceState = AiOperationState.Loading("Applying studio noise gate, presence clarity & loudness master…"))
                }
                val dsp = AiMediaBridge.applyAiVoiceMasterDsp(
                    context = appContext,
                    projectId = projectId,
                    sourceUriString = audioUriString,
                    plan = plan,
                ) ?: error("Unable to process PCM audio for '$sourceLabel'.")

                _uiState.update {
                    it.copy(
                        voiceEnhanceState = AiOperationState.Success(
                            AiVoiceMasterOutput(
                                plan = plan,
                                dspResult = dsp,
                                originalAudioUri = audioUriString,
                                sourceTrackItemId = sourceTrackItemId,
                                sourceLabel = sourceLabel,
                                durationMs = payload.durationMs,
                                sourceVideoUri = sourceVideoUri,
                            ),
                        ),
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Voice enhancement timed out", e)
                _uiState.update { it.copy(voiceEnhanceState = AiOperationState.Error("Voice analysis timed out. Please retry.")) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Voice enhancement failed", e)
                _uiState.update { it.copy(voiceEnhanceState = AiOperationState.Error(formatAiError(e))) }
            }
        }
    }

    fun runVoiceEnhancementFromPickedVideo(
        videoUri: Uri,
        goal: String,
    ) {
        viewModelScope.launch {
            val label = videoUri.lastPathSegment?.substringAfterLast('/') ?: "Video Voice"
            _uiState.update {
                it.copy(voiceEnhanceState = AiOperationState.Loading("Extracting audio from '$label'…"))
            }
            val extracted = mediaImportManager.extractAudioFromVideoClip(
                projectId = 0L,
                videoUriString = videoUri.toString(),
                baseDisplayName = label,
                trimStartMs = 0L,
                trimEndMs = 0L,
            )
            if (extracted == null) {
                _uiState.update {
                    it.copy(voiceEnhanceState = AiOperationState.Error("Selected video has no audio track to enhance."))
                }
                return@launch
            }
            runVoiceEnhancement(
                projectId = 0L,
                audioUriString = extracted.uri,
                sourceTrackItemId = null,
                sourceLabel = label,
                goal = goal,
                sourceVideoUri = videoUri,
            )
        }
    }

    fun importSrtForTranslation(uri: Uri) {
        viewModelScope.launch {
            val cues = mediaImportManager.importSubtitleFile(uri)
            if (cues.isNotEmpty()) {
                _uiState.update {
                    it.copy(
                        importedTranslationCues = cues,
                        feedbackMessage = "Loaded ${cues.size} cues from subtitle file",
                    )
                }
            } else {
                _uiState.update { it.copy(feedbackMessage = "No valid SRT/VTT cues found in file") }
            }
        }
    }

    fun exportTranslatedSrt(result: AiTranslatedCaptionResult) {
        viewModelScope.launch {
            val file = mediaImportManager.exportSubtitleFile(
                projectId = 0L,
                projectTitle = "NCC_PRO_${result.language.code.uppercase()}",
                cues = result.cues,
            )
            _uiState.update {
                it.copy(
                    feedbackMessage = if (file != null) "Exported ${file.name} (${result.cues.size} cues)"
                    else "Could not export SRT file",
                )
            }
        }
    }

    fun runVoiceEnhancementFromVideoClip(
        projectId: Long,
        clip: MediaClipEntity,
        goal: String,
    ) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(voiceEnhanceState = AiOperationState.Loading("Extracting voice audio from '${clip.displayName}'…"))
            }
            val extracted = mediaImportManager.extractAudioFromVideoClip(
                projectId = projectId,
                videoUriString = clip.uri,
                baseDisplayName = clip.displayName,
                trimStartMs = clip.trimStartMs,
                trimEndMs = clip.effectiveTrimEndMs,
            )
            if (extracted == null) {
                _uiState.update {
                    it.copy(voiceEnhanceState = AiOperationState.Error("Selected video clip has no audio track to enhance."))
                }
                return@launch
            }
            runVoiceEnhancement(
                projectId = projectId,
                audioUriString = extracted.uri,
                sourceTrackItemId = null,
                sourceLabel = "${clip.displayName} (Voice)",
                goal = goal,
            )
        }
    }

    // --- 9. AI Subtitle Translation ---

    fun runSubtitleTranslation(
        sourceCues: List<TimedCaptionCue>,
        targetLanguage: AiTranslationLanguage,
    ) {
        if (sourceCues.isEmpty()) {
            _uiState.update {
                it.copy(subtitleTranslateState = AiOperationState.Error("Add subtitles or enter text lines to translate."))
            }
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(subtitleTranslateState = AiOperationState.Loading("Translating ${sourceCues.size} cues into ${targetLanguage.name}…"))
            }
            try {
                val result = geminiService.translateSubtitles(sourceCues, targetLanguage)
                _uiState.update { it.copy(subtitleTranslateState = AiOperationState.Success(result)) }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Subtitle translation timed out", e)
                _uiState.update { it.copy(subtitleTranslateState = AiOperationState.Error("Translation timed out. Please retry.")) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Subtitle translation failed", e)
                _uiState.update { it.copy(subtitleTranslateState = AiOperationState.Error(formatAiError(e))) }
            }
        }
    }

    // --- Standalone Home-Studio Project Creation Helpers ---

    fun createProjectWithBitmap(
        bitmap: Bitmap,
        projectTitle: String,
        assetLabel: String,
        workflowPreset: String,
        aspectRatio: AspectRatioPreset,
        onProjectReady: (Long) -> Unit,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingToProject = true) }
            try {
                val projectId = projectRepository.createProject(
                    title = projectTitle,
                    projectType = ProjectType.PHOTO,
                    aspectRatio = aspectRatio,
                    targetFps = 30,
                    targetResolution = "1080p",
                    workflowPreset = workflowPreset,
                )
                val asset = AiMediaBridge.saveBitmapToProjectMedia(
                    context = appContext,
                    projectId = projectId,
                    bitmap = bitmap,
                    prefix = "ai_gen",
                    displayLabel = assetLabel,
                )
                projectRepository.addImportedClips(projectId, listOf(asset))
                _uiState.update { it.copy(isSavingToProject = false) }
                onProjectReady(projectId)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to create project with bitmap", e)
                _uiState.update {
                    it.copy(isSavingToProject = false, feedbackMessage = "Could not save project: ${e.localizedMessage}")
                }
            }
        }
    }

    fun createProjectWithStoryboard(
        output: AiStoryboardOutput,
        aspectRatio: AspectRatioPreset,
        includeCaptions: Boolean,
        onProjectReady: (Long) -> Unit,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingToProject = true) }
            try {
                val projectId = projectRepository.createProject(
                    title = output.title,
                    projectType = ProjectType.VIDEO,
                    aspectRatio = aspectRatio,
                    targetFps = 30,
                    targetResolution = "1080p",
                    workflowPreset = "AI Text to Video",
                )
                val pairs = output.scenes.map { item ->
                    val asset = AiMediaBridge.saveBitmapToProjectMedia(
                        context = appContext,
                        projectId = projectId,
                        bitmap = item.bitmap,
                        prefix = "scene_${item.scene.index + 1}",
                        displayLabel = item.scene.sceneTitle,
                        durationMs = item.scene.durationMs,
                    )
                    asset to item.scene.transitionType
                }
                projectRepository.addStoryboardClips(projectId, pairs)

                if (includeCaptions) {
                    var cursorMs = 0L
                    val cues = output.scenes.mapNotNull { item ->
                        val start = cursorMs
                        cursorMs += item.scene.durationMs
                        val txt = item.scene.captionText.trim()
                        if (txt.isBlank()) null else TimedCaptionCue(txt, start + 200L, (item.scene.durationMs - 400L).coerceAtLeast(1_000L))
                    }
                    if (cues.isNotEmpty()) {
                        projectRepository.addSubtitleCues(projectId, cues, StudioTextPresets.subtitlePresets.first())
                    }
                }
                _uiState.update { it.copy(isSavingToProject = false) }
                onProjectReady(projectId)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to save AI storyboard project", e)
                _uiState.update {
                    it.copy(isSavingToProject = false, feedbackMessage = "Could not save storyboard: ${e.localizedMessage}")
                }
            }
        }
    }

    fun createProjectWithEnhancedMedia(
        plan: AiColorEnhancementPlan,
        onProjectReady: (Long) -> Unit,
    ) {
        val sourceUri = _uiState.value.videoEnhanceSourceUri ?: return
        val label = _uiState.value.videoEnhanceSourceLabel.ifBlank { "AI Enhanced Edit" }
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingToProject = true) }
            try {
                val projectId = projectRepository.createProject(
                    title = "AI Enhanced · ${label.substringBeforeLast('.').take(20)}",
                    projectType = ProjectType.VIDEO,
                    aspectRatio = AspectRatioPreset.RATIO_16_9,
                    targetFps = 30,
                    targetResolution = "1080p",
                    workflowPreset = "AI Video Enhancer",
                )
                val imported = mediaImportManager.importUris(projectId, listOf(sourceUri))
                if (imported.isNotEmpty()) {
                    projectRepository.addImportedClips(projectId, imported)
                    val clips = projectRepository.getClipsSnapshot(projectId)
                    clips.firstOrNull()?.let { clip ->
                        projectRepository.updateClipAdjustments(projectId, clip.id, plan.adjustments)
                        if (plan.recommendedFilterId != "none") {
                            projectRepository.updateClipFilter(
                                projectId,
                                clip.id,
                                plan.recommendedFilterId,
                                plan.recommendedFilterIntensity,
                            )
                        }
                    }
                }
                _uiState.update { it.copy(isSavingToProject = false) }
                onProjectReady(projectId)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to create AI enhanced project", e)
                _uiState.update {
                    it.copy(isSavingToProject = false, feedbackMessage = "Could not create project: ${e.localizedMessage}")
                }
            }
        }
    }

    fun createProjectWithVoiceAndCaptions(
        title: String,
        cues: List<TimedCaptionCue>,
        preset: SubtitleStylePreset,
        audioOutput: AiVoiceMasterOutput? = null,
        sourceVideoUri: Uri? = null,
        onProjectReady: (Long) -> Unit,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingToProject = true) }
            try {
                val projectId = projectRepository.createProject(
                    title = title,
                    projectType = ProjectType.VIDEO,
                    aspectRatio = AspectRatioPreset.RATIO_9_16,
                    targetFps = 30,
                    targetResolution = "1080p",
                    workflowPreset = "AI Studio",
                )
                val resolvedVideoUri = sourceVideoUri ?: audioOutput?.sourceVideoUri
                if (resolvedVideoUri != null) {
                    val imported = mediaImportManager.importUris(projectId, listOf(resolvedVideoUri))
                    if (imported.isNotEmpty()) {
                        projectRepository.addImportedClips(projectId, imported)
                        // If replacing voice with AI mastered voice, mute the raw noisy clip audio
                        if (audioOutput != null) {
                            projectRepository.getClipsSnapshot(projectId).firstOrNull()?.let { clip ->
                                projectRepository.updateVideoClipAudioSettings(
                                    projectId = projectId,
                                    clipId = clip.id,
                                    volume = clip.volume,
                                    isMuted = true,
                                    fadeInMs = 0L,
                                    fadeOutMs = 0L,
                                )
                            }
                        }
                    }
                }
                if (cues.isNotEmpty()) {
                    projectRepository.addSubtitleCues(projectId, cues, preset)
                }
                if (audioOutput != null) {
                    val itemId = projectRepository.addAudioTrackItem(
                        projectId = projectId,
                        label = "${audioOutput.sourceLabel} (AI Master)",
                        uri = audioOutput.dspResult.processedUri,
                        startMs = 0L,
                        durationMs = audioOutput.durationMs,
                        waveformPeaks = AudioWaveformExtractor.serializePeaks(audioOutput.dspResult.waveformPeaks),
                        audioCategory = "voice",
                    )
                    projectRepository.updateAudioTrackSettings(
                        projectId = projectId,
                        itemId = itemId,
                        volume = audioOutput.plan.targetVolume,
                        isMuted = false,
                        fadeInMs = audioOutput.plan.fadeInMs,
                        fadeOutMs = audioOutput.plan.fadeOutMs,
                        noiseReductionLevel = audioOutput.plan.noiseReductionStrength,
                    )
                }
                _uiState.update { it.copy(isSavingToProject = false) }
                onProjectReady(projectId)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to create AI audio/caption project", e)
                _uiState.update {
                    it.copy(isSavingToProject = false, feedbackMessage = "Could not create project: ${e.localizedMessage}")
                }
            }
        }
    }

    private fun formatAiError(e: Exception): String {
        if (e is QuotaExceededException) {
            return "Gemini AI rate limit or quota reached. Please wait a moment and try again."
        }
        val msg = e.localizedMessage?.trim().orEmpty()
        return when {
            msg.contains("403", ignoreCase = true) || msg.contains("app check", ignoreCase = true) ->
                "Firebase App Check verification failed (HTTP 403). Ensure Firebase AI Logic is provisioned for this app build."
            msg.isNotBlank() -> msg
            else -> "AI request failed. Check your internet connection and try again."
        }
    }

    class Factory(
        private val appContext: Context,
        private val geminiService: GeminiStudioService,
        private val projectRepository: ProjectRepository,
        private val mediaImportManager: MediaImportManager,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AiStudioViewModel(
                appContext = appContext,
                geminiService = geminiService,
                projectRepository = projectRepository,
                mediaImportManager = mediaImportManager,
            ) as T
        }
    }
}
