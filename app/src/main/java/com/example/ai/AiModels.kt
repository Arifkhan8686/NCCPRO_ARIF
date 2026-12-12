package com.example.ai

import android.graphics.Bitmap
import com.example.data.model.TransitionType
import com.example.data.model.VideoAdjustments
import com.example.media.captions.TimedCaptionCue

enum class AiToolId(
    val id: String,
    val title: String,
    val shortTitle: String,
    val subtitle: String,
    val badge: String,
    val category: AiToolCategory,
) {
    BACKGROUND_REMOVER(
        id = "ai_bg_remover",
        title = "AI Background Remover",
        shortTitle = "BG Remover",
        subtitle = "Isolate subjects and swap backdrops with Gemini image editing",
        badge = "VISION",
        category = AiToolCategory.IMAGE_VIDEO,
    ),
    VIDEO_ENHANCER(
        id = "ai_video_enhancer",
        title = "AI Video Enhancer",
        shortTitle = "Video Enhance",
        subtitle = "Analyze video keyframes to auto-calibrate pro color & HDR clarity",
        badge = "GRADE",
        category = AiToolCategory.IMAGE_VIDEO,
    ),
    IMAGE_ENHANCER(
        id = "ai_image_enhancer",
        title = "AI Image Enhancer",
        shortTitle = "Image Enhance",
        subtitle = "Remaster lighting, sharpness, and studio texture in one tap",
        badge = "REMASTER",
        category = AiToolCategory.IMAGE_VIDEO,
    ),
    AUTO_CAPTIONS(
        id = "ai_auto_captions",
        title = "AI Auto Captions",
        shortTitle = "Auto Captions",
        subtitle = "Transcribe speech from clip or audio tracks into timed subtitles",
        badge = "AUDIO AI",
        category = AiToolCategory.AUDIO_CAPTIONS,
    ),
    TEXT_TO_VIDEO(
        id = "ai_text_to_video",
        title = "AI Text to Video",
        shortTitle = "Text to Video",
        subtitle = "Generate a multi-scene storyboard sequence with motion & transitions",
        badge = "GEN VIDEO",
        category = AiToolCategory.GENERATIVE,
    ),
    IMAGE_GENERATION(
        id = "ai_image_gen",
        title = "AI Image Generation",
        shortTitle = "Image Gen",
        subtitle = "Create custom B-roll, thumbnails, and backdrops from text prompts",
        badge = "NANO BANANA",
        category = AiToolCategory.GENERATIVE,
    ),
    OBJECT_REMOVAL(
        id = "ai_object_removal",
        title = "AI Object Removal",
        shortTitle = "Object Remove",
        subtitle = "Erase unwanted people, cables, or clutter seamlessly from frames",
        badge = "INPAINT",
        category = AiToolCategory.IMAGE_VIDEO,
    ),
    VOICE_ENHANCEMENT(
        id = "ai_voice_enhance",
        title = "AI Voice Enhancement",
        shortTitle = "Voice Enhance",
        subtitle = "Gemini acoustic audit + studio DSP noise reduction & clarity master",
        badge = "STUDIO DSP",
        category = AiToolCategory.AUDIO_CAPTIONS,
    ),
    SUBTITLE_TRANSLATION(
        id = "ai_subtitle_translate",
        title = "AI Subtitle Translation",
        shortTitle = "Translate Subs",
        subtitle = "Translate project subtitles across 14 languages keeping exact timing",
        badge = "14 LANGS",
        category = AiToolCategory.AUDIO_CAPTIONS,
    ),
    ;

    companion object {
        fun fromId(id: String?): AiToolId = entries.firstOrNull { it.id == id } ?: IMAGE_GENERATION
    }
}

enum class AiToolCategory(val label: String) {
    ALL("All 9 Tools"),
    GENERATIVE("Generative"),
    IMAGE_VIDEO("Video & Photo"),
    AUDIO_CAPTIONS("Audio & Subs"),
}

data class AiBackdropPreset(
    val id: String,
    val label: String,
    val instruction: String,
    val swatchArgb: Long,
)

data class AiImageStylePreset(
    val id: String,
    val label: String,
    val promptSuffix: String,
)

data class AiTranslationLanguage(
    val code: String,
    val name: String,
    val nativeLabel: String,
)

data class AiColorEnhancementPlan(
    val diagnosis: String,
    val summary: String,
    val adjustments: VideoAdjustments,
    val recommendedFilterId: String,
    val recommendedFilterIntensity: Float,
)

data class AiStoryboardScene(
    val index: Int,
    val sceneTitle: String,
    val imagePrompt: String,
    val captionText: String,
    val durationMs: Long,
    val transitionType: TransitionType,
)

data class AiGeneratedVideoScene(
    val scene: AiStoryboardScene,
    val bitmap: Bitmap,
)

data class AiVoiceEnhancementPlan(
    val diagnosis: String,
    val summary: String,
    val noiseReductionStrength: Float,
    val targetVolume: Float,
    val fadeInMs: Long,
    val fadeOutMs: Long,
    val presenceBoost: Float,
)

data class AiTranslatedCaptionResult(
    val language: AiTranslationLanguage,
    val cues: List<TimedCaptionCue>,
)

sealed interface AiOperationState<out T> {
    data object Idle : AiOperationState<Nothing>
    data class Loading(val statusMessage: String) : AiOperationState<Nothing>
    data class Success<T>(val data: T) : AiOperationState<T>
    data class Error(val message: String) : AiOperationState<Nothing>
}

object AiStudioCatalog {
    val backdropPresets: List<AiBackdropPreset> = listOf(
        AiBackdropPreset(
            id = "chroma_green",
            label = "Chroma Green",
            instruction = "Replace the entire background behind the main subject with a perfectly flat, even, studio chroma-key green screen (#00B140) with zero shadows or gradient on the background while keeping the main subject sharp, natural, and unaltered.",
            swatchArgb = 0xFF00B140L,
        ),
        AiBackdropPreset(
            id = "studio_navy",
            label = "Dark Navy Studio",
            instruction = "Remove the original background and place the main subject cleanly onto a sleek, dark midnight navy studio backdrop (#081124) with subtle electric-blue rim lighting around the subject's edges.",
            swatchArgb = 0xFF0E1D3AL,
        ),
        AiBackdropPreset(
            id = "pure_white",
            label = "Clean White",
            instruction = "Remove the original background completely and isolate the main subject on a crisp, seamless pure white commercial photography studio background with soft natural grounding.",
            swatchArgb = 0xFFF4F7FCL,
        ),
        AiBackdropPreset(
            id = "bokeh_city",
            label = "Neon Bokeh City",
            instruction = "Remove the original background and composite the main subject naturally in front of an out-of-focus cinematic night city skyline with warm gold and electric blue bokeh lights.",
            swatchArgb = 0xFF1D4ED8L,
        ),
        AiBackdropPreset(
            id = "golden_studio",
            label = "Golden Hour",
            instruction = "Remove the original background and replace it with a warm, softly blurred golden hour architectural studio backdrop with cinematic sun-kissed ambient light matching the subject.",
            swatchArgb = 0xFFD97706L,
        ),
        AiBackdropPreset(
            id = "minimal_gradient",
            label = "Midnight Gold",
            instruction = "Remove the original background and replace it with a premium dark obsidian-to-amber luxury editorial backdrop suitable for pro video thumbnails.",
            swatchArgb = 0xFF292524L,
        ),
    )

    val imageStyles: List<AiImageStylePreset> = listOf(
        AiImageStylePreset("cinematic", "Cinematic", "shot on 35mm anamorphic lens, dramatic cinematic lighting, rich filmic contrast, ultra detailed"),
        AiImageStylePreset("photo_8k", "Photorealistic", "hyper-realistic commercial photography, natural depth of field, crisp studio optics, balanced exposure"),
        AiImageStylePreset("cyberpunk", "Neon Cyber", "electric blue and gold neon reflections, dark atmospheric rain-slicked surfaces, futuristic cinema aesthetic"),
        AiImageStylePreset("product", "Studio Product", "minimalist dark luxury pedestal, crisp rim lighting, commercial hero advertising shot"),
        AiImageStylePreset("anime", "Anime Film", "high-budget theatrical anime background art, expressive lighting, vivid skies, clean linework"),
        AiImageStylePreset("editorial", "Editorial", "magazine cover aesthetic, refined color grading, sculptural shadows, high fashion framing"),
    )

    val translationLanguages: List<AiTranslationLanguage> = listOf(
        AiTranslationLanguage("es", "Spanish", "Español"),
        AiTranslationLanguage("hi", "Hindi", "हिन्दी"),
        AiTranslationLanguage("ur", "Urdu", "اردو"),
        AiTranslationLanguage("ar", "Arabic", "العربية"),
        AiTranslationLanguage("fr", "French", "Français"),
        AiTranslationLanguage("de", "German", "Deutsch"),
        AiTranslationLanguage("pt", "Portuguese", "Português"),
        AiTranslationLanguage("ja", "Japanese", "日本語"),
        AiTranslationLanguage("ko", "Korean", "한국어"),
        AiTranslationLanguage("zh", "Chinese", "中文"),
        AiTranslationLanguage("tr", "Turkish", "Türkçe"),
        AiTranslationLanguage("it", "Italian", "Italiano"),
        AiTranslationLanguage("ru", "Russian", "Русский"),
        AiTranslationLanguage("id", "Indonesian", "Bahasa Indonesia"),
    )
}
