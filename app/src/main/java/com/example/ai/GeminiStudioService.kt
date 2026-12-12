package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.AspectRatioPreset
import com.example.data.model.StudioEffectsCatalog
import com.example.data.model.TransitionType
import com.example.data.model.VideoAdjustments
import com.example.media.captions.TimedCaptionCue
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "GeminiStudioService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val IMAGE_MODEL_DEFAULT = "gemini-nano-banana-2.1"
private const val IMAGE_MODEL_PRO = "gemini-3-pro-image"

private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_GEN_TIMEOUT_MS = 60_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class GeminiStudioService {

    // --- Structured Schemas (Schema.obj) ---

    private val colorPlanSchema = Schema.obj(
        properties = mapOf(
            "diagnosis" to Schema.string("Short diagnosis of exposure, contrast, white balance, and clarity."),
            "summary" to Schema.string("Concise 1-sentence summary of the enhancement applied."),
            "brightness" to Schema.double("Brightness delta from -0.35 to 0.35"),
            "contrast" to Schema.double("Contrast multiplier from 0.75 to 1.45"),
            "saturation" to Schema.double("Saturation multiplier from 0.75 to 1.45"),
            "exposure" to Schema.double("Exposure stops delta from -0.45 to 0.45"),
            "temperature" to Schema.double("Color temperature shift from -0.35 to 0.35"),
            "tint" to Schema.double("Green-magenta tint shift from -0.25 to 0.25"),
            "sharpness" to Schema.double("Sharpness boost from 0.0 to 0.85"),
            "highlights" to Schema.double("Highlights adjustment from -0.4 to 0.4"),
            "shadows" to Schema.double("Shadows lift from -0.4 to 0.45"),
            "recommendedFilterId" to Schema.enumeration(
                values = StudioEffectsCatalog.filters.map { it.id },
                description = "Best matching NCC PRO filter preset ID",
            ),
            "recommendedFilterIntensity" to Schema.double("Filter blend intensity from 0.0 to 0.75"),
        ),
    )

    private val captionsSchema = Schema.obj(
        properties = mapOf(
            "detectedLanguage" to Schema.string("Detected primary spoken language name"),
            "cues" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "text" to Schema.string("Short readable subtitle phrase (3-10 words)"),
                        "startMs" to Schema.integer("Cue start timestamp in milliseconds"),
                        "durationMs" to Schema.integer("Cue display duration in milliseconds (800-5000)"),
                    ),
                ),
                description = "Chronological timed subtitle cues transcribed from the audio",
            ),
        ),
    )

    private val storyboardSchema = Schema.obj(
        properties = mapOf(
            "sequenceTitle" to Schema.string("Short cinematic title for the video sequence"),
            "scenes" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "sceneTitle" to Schema.string("Short scene label"),
                        "imagePrompt" to Schema.string("Detailed visual description for generating this keyframe image"),
                        "captionText" to Schema.string("Short punchy on-screen subtitle or title for this scene"),
                        "durationMs" to Schema.integer("Scene duration in milliseconds between 2500 and 5000"),
                        "transitionId" to Schema.enumeration(
                            values = listOf("cross_dissolve", "zoom_in", "slide_left", "fade_black", "flash_white"),
                            description = "Transition entering this scene",
                        ),
                    ),
                ),
                description = "Exactly 3 cohesive visual scenes forming a short video sequence",
            ),
        ),
    )

    private val voicePlanSchema = Schema.obj(
        properties = mapOf(
            "diagnosis" to Schema.string("Brief acoustic diagnosis (background noise, rumble, loudness, clarity)."),
            "summary" to Schema.string("1-sentence summary of studio vocal mastering applied."),
            "noiseReductionStrength" to Schema.double("Noise reduction strength from 0.25 to 0.92"),
            "targetVolume" to Schema.double("Recommended playback volume multiplier from 0.85 to 1.65"),
            "presenceBoost" to Schema.double("Vocal presence shelf emphasis from 0.05 to 0.38"),
            "fadeInMs" to Schema.integer("Clean fade-in in ms (0 to 300)"),
            "fadeOutMs" to Schema.integer("Clean fade-out in ms (0 to 400)"),
        ),
    )

    private val translationSchema = Schema.obj(
        properties = mapOf(
            "translatedLines" to Schema.array(
                items = Schema.string("Translated subtitle cue matching the exact input index"),
                description = "Translated subtitle strings in the exact same order and count as input cues",
            ),
        ),
    )

    // --- Lazy Primary & Fallback Model Pairs ---

    private fun buildJsonModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema,
        maxTokens: Int = 4096,
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            maxOutputTokens = maxTokens
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
    )

    private val primaryColorModel by lazy {
        buildJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, colorPlanSchema, 4096)
    }
    private val fallbackColorModel by lazy {
        buildJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, colorPlanSchema, 4096)
    }

    private val primaryCaptionModel by lazy {
        buildJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, captionsSchema, 8192)
    }
    private val fallbackCaptionModel by lazy {
        buildJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, captionsSchema, 8192)
    }

    private val primaryStoryboardModel by lazy {
        buildJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, storyboardSchema, 4096)
    }
    private val fallbackStoryboardModel by lazy {
        buildJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, storyboardSchema, 4096)
    }

    private val primaryVoiceModel by lazy {
        buildJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, voicePlanSchema, 4096)
    }
    private val fallbackVoiceModel by lazy {
        buildJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, voicePlanSchema, 4096)
    }

    private val primaryTranslationModel by lazy {
        buildJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, translationSchema, 8192)
    }
    private val fallbackTranslationModel by lazy {
        buildJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, translationSchema, 8192)
    }

    private val defaultImageModel by lazy {
        Firebase.ai.generativeModel(
            modelName = IMAGE_MODEL_DEFAULT,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            },
        )
    }

    private val proImageModel by lazy {
        Firebase.ai.generativeModel(
            modelName = IMAGE_MODEL_PRO,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            },
        )
    }

    // --- Failover & Streaming Execution Helpers ---

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun streamJsonWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        promptContent: Content,
    ): String {
        suspend fun collectStream(model: GenerativeModel): String {
            val buffer = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            return buffer.toString()
        }

        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { collectStream(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { collectStream(fallback) }
    }

    // --- 1. AI Image Generation ---

    suspend fun generateImage(
        prompt: String,
        stylePreset: AiImageStylePreset?,
        aspectRatio: AspectRatioPreset,
        useProModel: Boolean = false,
    ): Bitmap {
        val ratioHint = when (aspectRatio) {
            AspectRatioPreset.RATIO_9_16 -> "vertical 9:16 portrait framing"
            AspectRatioPreset.RATIO_16_9 -> "widescreen 16:9 cinematic landscape framing"
            AspectRatioPreset.RATIO_1_1 -> "balanced 1:1 square composition"
            AspectRatioPreset.RATIO_4_5 -> "vertical 4:5 social portrait framing"
            AspectRatioPreset.RATIO_3_4 -> "classic 3:4 portrait framing"
            AspectRatioPreset.CUSTOM -> "clean cinematic framing"
        }
        val composedPrompt = buildString {
            append(prompt.trim())
            if (stylePreset != null) {
                append(", ")
                append(stylePreset.promptSuffix)
            }
            append(", ")
            append(ratioHint)
            append(", high production value, no text watermarks.")
        }

        val model = if (useProModel) proImageModel else defaultImageModel
        return withTimeout(IMAGE_GEN_TIMEOUT_MS) {
            val response = model.generateContent(composedPrompt)
            val imagePart = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()
            imagePart?.image ?: error("Gemini image model did not return an image. Try rephrasing your prompt.")
        }
    }

    // --- 2. AI Background Remover ---

    suspend fun removeAndReplaceBackground(
        sourceBitmap: Bitmap,
        backdropInstruction: String,
    ): Bitmap {
        val editPrompt = content {
            image(sourceBitmap)
            text(
                "Perform precision subject segmentation and background replacement. " +
                    "Preserve the foreground subject's exact face, clothing, hands, hair edges, and proportions without distortion. " +
                    backdropInstruction,
            )
        }
        return withTimeout(IMAGE_GEN_TIMEOUT_MS) {
            val response = defaultImageModel.generateContent(editPrompt)
            val imagePart = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()
            imagePart?.image ?: error("Background remover did not return an edited image.")
        }
    }

    // --- 3. AI Object Removal ---

    suspend fun removeObjectFromImage(
        sourceBitmap: Bitmap,
        objectDescription: String,
        targetPoint: Pair<Float, Float>? = null,
    ): Bitmap {
        val locationHint = targetPoint?.let { (x, y) ->
            val xPct = (x.coerceIn(0f, 1f) * 100f).toInt()
            val yPct = (y.coerceIn(0f, 1f) * 100f).toInt()
            val horiz = when {
                x < 0.33f -> "left"
                x > 0.66f -> "right"
                else -> "center"
            }
            val vert = when {
                y < 0.33f -> "upper"
                y > 0.66f -> "lower"
                else -> "middle"
            }
            " Focus specifically on the $vert-$horiz region around ${xPct}% from the left edge and ${yPct}% from the top edge."
        }.orEmpty()

        val editPrompt = content {
            image(sourceBitmap)
            text(
                "Remove the following object(s) cleanly from this image: ${objectDescription.trim()}.$locationHint " +
                    "Inpaint the removed region naturally with matching surrounding background texture, lighting, shadows, and perspective. " +
                    "Keep every other part of the image completely untouched and identical.",
            )
        }
        return withTimeout(IMAGE_GEN_TIMEOUT_MS) {
            val response = defaultImageModel.generateContent(editPrompt)
            val imagePart = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()
            imagePart?.image ?: error("Object removal model did not return an edited image.")
        }
    }

    // --- 4. AI Image Enhancer (Studio Remaster via Image Edit) ---

    suspend fun remasterImage(
        sourceBitmap: Bitmap,
        enhancementGoal: String,
    ): Bitmap {
        val editPrompt = content {
            image(sourceBitmap)
            text(
                "Professionally enhance and remaster this photograph while preserving the exact subject, framing, and identity: " +
                    "${enhancementGoal.trim()}. Improve dynamic range, remove compression noise and grain, recover natural detail and sharpness, " +
                    "and balance studio color tone without altering faces or adding new objects.",
            )
        }
        return withTimeout(IMAGE_GEN_TIMEOUT_MS) {
            val response = defaultImageModel.generateContent(editPrompt)
            val imagePart = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()
            imagePart?.image ?: error("Image enhancer did not return a remastered image.")
        }
    }

    // --- 5. AI Video / Photo Smart Color Enhancer (Structured Vision JSON) ---

    suspend fun analyzeAndPlanColorEnhancement(
        frames: List<Bitmap>,
        baseAdjustments: VideoAdjustments,
        goalHint: String,
    ): AiColorEnhancementPlan {
        require(frames.isNotEmpty()) { "At least one image or video frame is required for AI enhancement." }
        val prompt = content {
            frames.forEach { image(it) }
            text(
                "You are a senior colorist inside NCC PRO video editor. Inspect these frame(s) and return calibrated " +
                    "non-destructive color grading parameters for goal: '$goalHint'. Keep adjustments realistic and cinematic " +
                    "(avoid clipping highlights or crushing shadows). Pick the single best matching filter preset ID from the allowed list " +
                    "(or 'none' if clean neutral grade is best).",
            )
        }

        val jsonText = streamJsonWithFallback(primaryColorModel, fallbackColorModel, prompt)
        if (jsonText.isBlank()) error("AI Video Enhancer returned an empty response.")
        val obj = JSONObject(jsonText)

        val calibrated = baseAdjustments.copy(
            brightness = obj.optDouble("brightness", 0.0).toFloat().coerceIn(-0.4f, 0.4f),
            contrast = obj.optDouble("contrast", 1.12).toFloat().coerceIn(0.7f, 1.55f),
            saturation = obj.optDouble("saturation", 1.1).toFloat().coerceIn(0.7f, 1.55f),
            exposure = obj.optDouble("exposure", 0.05).toFloat().coerceIn(-0.5f, 0.5f),
            temperature = obj.optDouble("temperature", 0.0).toFloat().coerceIn(-0.4f, 0.4f),
            tint = obj.optDouble("tint", 0.0).toFloat().coerceIn(-0.3f, 0.3f),
            sharpness = obj.optDouble("sharpness", 0.25).toFloat().coerceIn(0f, 0.9f),
            highlights = obj.optDouble("highlights", 0.0).toFloat().coerceIn(-0.45f, 0.45f),
            shadows = obj.optDouble("shadows", 0.1).toFloat().coerceIn(-0.45f, 0.5f),
        )
        val filterId = obj.optString("recommendedFilterId", "none")
            .takeIf { id -> StudioEffectsCatalog.filters.any { it.id == id } } ?: "none"
        val filterIntensity = obj.optDouble("recommendedFilterIntensity", 0.35).toFloat().coerceIn(0f, 0.85f)

        return AiColorEnhancementPlan(
            diagnosis = obj.optString("diagnosis", "Analyzed exposure and dynamic range."),
            summary = obj.optString("summary", "Calibrated contrast, clarity, and color balance."),
            adjustments = calibrated,
            recommendedFilterId = filterId,
            recommendedFilterIntensity = if (filterId == "none") 0f else filterIntensity,
        )
    }

    // --- 6. AI Auto Captions (Multimodal Audio -> Timed Subtitles JSON) ---

    suspend fun generateAutoCaptionsFromAudio(
        audioPayload: InlineAudioPayload,
        languageHint: String,
    ): Pair<String, List<TimedCaptionCue>> {
        val prompt = content {
            inlineData(audioPayload.bytes, audioPayload.mimeType)
            text(
                "Transcribe all spoken dialogue in this audio (total duration ~${audioPayload.durationMs} ms) " +
                    "into crisp, natural subtitle cues timed in milliseconds. Language hint: $languageHint. " +
                    "Keep each cue 3 to 9 words, non-overlapping, starting at or after 0 ms and ending within ${audioPayload.durationMs + 500L} ms. " +
                    "If no speech is audible, return an empty cues array.",
            )
        }

        val jsonText = streamJsonWithFallback(primaryCaptionModel, fallbackCaptionModel, prompt)
        if (jsonText.isBlank()) error("AI Auto Captions returned an empty response.")
        val obj = JSONObject(jsonText)
        val language = obj.optString("detectedLanguage", "Auto")
        val arr = obj.optJSONArray("cues")
        val cues = mutableListOf<TimedCaptionCue>()
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                val text = item.optString("text", "").trim()
                if (text.isBlank()) continue
                val start = item.optLong("startMs", i * 2_000L).coerceAtLeast(0L)
                val dur = item.optLong("durationMs", 2_000L).coerceIn(700L, 6_000L)
                cues.add(TimedCaptionCue(text = text, startMs = start, durationMs = dur))
            }
        }
        return language to cues.sortedBy { it.startMs }
    }

    // --- 7. AI Text to Video (Storyboard Plan + Multi-Scene Frame Generation) ---

    suspend fun planTextToVideoStoryboard(
        conceptPrompt: String,
        stylePreset: AiImageStylePreset,
        aspectRatio: AspectRatioPreset,
        sceneCount: Int = 3,
    ): Pair<String, List<AiStoryboardScene>> {
        val clampedCount = sceneCount.coerceIn(3, 4)
        val prompt = content {
            text(
                "Design a cohesive $clampedCount-scene short video storyboard for NCC PRO based on this concept: '${conceptPrompt.trim()}'. " +
                    "Visual style: ${stylePreset.label} (${stylePreset.promptSuffix}). Aspect ratio: ${aspectRatio.label}. " +
                    "Each scene needs a vivid, consistent imagePrompt that visually continues the same story/world, " +
                    "a short punchy captionText (4-8 words), a durationMs between 2800 and 4500, and a transitionId.",
            )
        }

        val jsonText = streamJsonWithFallback(primaryStoryboardModel, fallbackStoryboardModel, prompt)
        if (jsonText.isBlank()) error("AI Storyboard planner returned an empty response.")
        val obj = JSONObject(jsonText)
        val title = obj.optString("sequenceTitle", "AI Story Sequence").ifBlank { "AI Story Sequence" }
        val arr = obj.optJSONArray("scenes") ?: error("AI Storyboard returned no scenes.")
        val scenes = mutableListOf<AiStoryboardScene>()
        val count = minOf(arr.length(), clampedCount)
        for (i in 0 until count) {
            val s = arr.optJSONObject(i) ?: continue
            val transId = s.optString("transitionId", "cross_dissolve")
            scenes.add(
                AiStoryboardScene(
                    index = i,
                    sceneTitle = s.optString("sceneTitle", "Scene ${i + 1}").ifBlank { "Scene ${i + 1}" },
                    imagePrompt = s.optString("imagePrompt", conceptPrompt).ifBlank { conceptPrompt },
                    captionText = s.optString("captionText", "").trim(),
                    durationMs = s.optLong("durationMs", 3_500L).coerceIn(2_500L, 5_000L),
                    transitionType = TransitionType.fromId(transId),
                ),
            )
        }
        if (scenes.isEmpty()) error("AI Storyboard returned no valid scenes.")
        return title to scenes
    }

    // --- 8. AI Voice Enhancement (Multimodal Acoustic Audit -> Studio DSP Plan) ---

    suspend fun analyzeVoiceAndPlanEnhancement(
        audioPayload: InlineAudioPayload,
        presetGoal: String,
    ): AiVoiceEnhancementPlan {
        val prompt = content {
            inlineData(audioPayload.bytes, audioPayload.mimeType)
            text(
                "Analyze this voice recording's acoustics (background hiss, low-frequency rumble, room echo, loudness level, vocal clarity). " +
                    "Return optimal DSP mastering settings for goal: '$presetGoal' so our PCM denoiser and vocal presence processor " +
                    "produce broadcast-clean voice audio.",
            )
        }

        val jsonText = streamJsonWithFallback(primaryVoiceModel, fallbackVoiceModel, prompt)
        if (jsonText.isBlank()) error("AI Voice Enhancement returned an empty response.")
        val obj = JSONObject(jsonText)
        return AiVoiceEnhancementPlan(
            diagnosis = obj.optString("diagnosis", "Detected ambient floor noise and uneven vocal dynamics."),
            summary = obj.optString("summary", "Applied adaptive noise reduction, presence clarity, and studio normalization."),
            noiseReductionStrength = obj.optDouble("noiseReductionStrength", 0.65).toFloat().coerceIn(0.25f, 0.95f),
            targetVolume = obj.optDouble("targetVolume", 1.15).toFloat().coerceIn(0.8f, 1.75f),
            fadeInMs = obj.optLong("fadeInMs", 120L).coerceIn(0L, 400L),
            fadeOutMs = obj.optLong("fadeOutMs", 180L).coerceIn(0L, 500L),
            presenceBoost = obj.optDouble("presenceBoost", 0.22).toFloat().coerceIn(0.05f, 0.42f),
        )
    }

    // --- 9. AI Subtitle Translation (Timing-Preserving Batch JSON Translation) ---

    suspend fun translateSubtitles(
        sourceCues: List<TimedCaptionCue>,
        targetLanguage: AiTranslationLanguage,
    ): AiTranslatedCaptionResult {
        require(sourceCues.isNotEmpty()) { "No subtitles provided to translate." }
        val numberedLines = sourceCues.mapIndexed { idx, cue ->
            "${idx + 1}. ${cue.text.replace("\n", " ")}"
        }.joinToString("\n")

        val prompt = content {
            text(
                "Translate the following ${sourceCues.size} video subtitle lines naturally and concisely into " +
                    "${targetLanguage.name} (${targetLanguage.nativeLabel}). Preserve tone and punchy subtitle length. " +
                    "Return translatedLines with EXACTLY ${sourceCues.size} entries matching the 1-to-1 order, with no numbering prefixes.\n\n" +
                    numberedLines,
            )
        }

        val jsonText = streamJsonWithFallback(primaryTranslationModel, fallbackTranslationModel, prompt)
        if (jsonText.isBlank()) error("AI Subtitle Translation returned an empty response.")
        val obj = JSONObject(jsonText)
        val arr = obj.optJSONArray("translatedLines") ?: error("Translation response missing translatedLines.")
        val translatedCues = sourceCues.mapIndexed { index, cue ->
            val translated = arr.optString(index, cue.text).trim().ifBlank { cue.text }
            cue.copy(text = translated)
        }
        return AiTranslatedCaptionResult(
            language = targetLanguage,
            cues = translatedCues,
        )
    }
}
