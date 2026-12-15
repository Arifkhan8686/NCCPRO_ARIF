package com.example.data.model

/**
 * Primary horizontal CapCut-style editor tool row for NCC PRO Video Editor:
 * Edit -> Audio -> Text -> Overlay -> Effects -> Filters -> Adjust ->
 * Trim -> Split -> Speed -> Volume -> Fade -> Beauty -> Remove BG -> Keyframe -> Mask -> Sticker -> More
 */
enum class CapCutPrimaryTool(
    val id: String,
    val label: String,
) {
    EDIT("edit", "Edit"),
    AUDIO("audio", "Audio"),
    TEXT("text", "Text"),
    OVERLAY("overlay", "Overlay"),
    EFFECTS("effects", "Effects"),
    FILTERS("filters", "Filters"),
    ADJUST("adjust", "Adjust"),
    TRIM("trim", "Trim"),
    SPLIT("split", "Split"),
    SPEED("speed", "Speed"),
    VOLUME("volume", "Volume"),
    FADE("fade", "Fade"),
    BEAUTY("beauty", "Beauty"),
    REMOVE_BG("remove_bg", "Remove BG"),
    KEYFRAME("keyframe", "Keyframe"),
    MASK("mask", "Mask"),
    STICKER("sticker", "Sticker"),
    MORE("more", "More");
}

/**
 * Bottom navigation / studio mode tabs displayed beneath the primary tool row.
 */
enum class CapCutBottomMode(
    val id: String,
    val label: String,
) {
    EDIT("mode_edit", "Edit"),
    AUDIO("mode_audio", "Audio"),
    LAYERS("mode_layers", "Layers"),
    AI_STUDIO("mode_ai", "AI Studio"),
    STUDIO_3D("mode_3d", "3D / Pro");
}

/**
 * Quick top-bar resolution selector options matching the CapCut header pill.
 */
enum class EditorResolutionOption(
    val id: String,
    val label: String,
    val subtitle: String,
) {
    HD_720("720p", "720P", "HD · Fast Export"),
    FHD_1080("1080p", "1080P", "Full HD · Recommended"),
    QHD_1440("1440p", "1440P", "2K QHD · High Detail"),
    UHD_4K("4k", "4K", "Ultra HD · Cinema Master");

    companion object {
        fun fromStored(value: String?): EditorResolutionOption {
            val norm = value?.trim()?.lowercase().orEmpty()
            return entries.firstOrNull { it.id == norm || it.label.lowercase() == norm } ?: FHD_1080
        }
    }
}

/**
 * Six multi-track timeline lanes displayed in the dark CapCut-style editor:
 * V1, Overlay, Text, Sticker, Audio, Effects.
 */
enum class EditorTrackLane(
    val id: String,
    val shortCode: String,
    val label: String,
) {
    VIDEO("v1", "V1", "Video Track"),
    OVERLAY("overlay", "OVL", "Overlay Track"),
    TEXT("text", "TXT", "Text Track"),
    STICKER("sticker", "STK", "Sticker Track"),
    AUDIO("audio", "AUD", "Audio Track"),
    EFFECTS("effects", "FX", "Effects Track");
}

/**
 * Per-track Lock / Hide / Mute controls for the Multi-Track Timeline.
 */
data class TrackLaneControlState(
    val lane: EditorTrackLane,
    val isLocked: Boolean = false,
    val isHidden: Boolean = false,
    val isMuted: Boolean = false,
    val displayOrder: Int = lane.ordinal,
)

/**
 * Beauty & Portrait Retouching configuration compiled into real VideoAdjustments
 * for live preview and Media3 export.
 */
data class BeautyRetouchConfig(
    val skinSmooth: Float = 0f,         // 0f..1f
    val brighten: Float = 0f,           // 0f..1f
    val warmGlow: Float = 0f,           // 0f..1f
    val faceContrast: Float = 0f,       // 0f..1f
    val eyeClarity: Float = 0f,         // 0f..1f
    val portraitHighlight: Float = 0f,  // 0f..1f
) {
    fun applyTo(base: VideoAdjustments): VideoAdjustments {
        return base.copy(
            brightness = (base.brightness + brighten * 0.24f + warmGlow * 0.06f).coerceIn(-1f, 1f),
            contrast = (base.contrast + faceContrast * 0.22f - skinSmooth * 0.08f).coerceIn(-1f, 1f),
            saturation = (base.saturation + warmGlow * 0.16f).coerceIn(-1f, 1f),
            temperature = (base.temperature + warmGlow * 0.22f).coerceIn(-1f, 1f),
            highlights = (base.highlights + portraitHighlight * 0.30f).coerceIn(-1f, 1f),
            shadows = (base.shadows + brighten * 0.22f).coerceIn(-1f, 1f),
            sharpness = (base.sharpness + eyeClarity * 0.45f - skinSmooth * 0.12f).coerceIn(0f, 1f),
            blurRadius = (base.blurRadius + skinSmooth * 1.8f).coerceIn(0f, 25f),
        )
    }

    companion object {
        val NATURAL_PRESET = BeautyRetouchConfig(
            skinSmooth = 0.35f,
            brighten = 0.22f,
            warmGlow = 0.18f,
            faceContrast = 0.12f,
            eyeClarity = 0.30f,
            portraitHighlight = 0.20f,
        )
        val STUDIO_GLOW_PRESET = BeautyRetouchConfig(
            skinSmooth = 0.55f,
            brighten = 0.38f,
            warmGlow = 0.35f,
            faceContrast = 0.18f,
            eyeClarity = 0.42f,
            portraitHighlight = 0.36f,
        )
        val CRISP_PORTRAIT_PRESET = BeautyRetouchConfig(
            skinSmooth = 0.20f,
            brighten = 0.15f,
            warmGlow = 0.10f,
            faceContrast = 0.28f,
            eyeClarity = 0.65f,
            portraitHighlight = 0.25f,
        )
    }
}

/**
 * Camera & Transform motion presets applied via real Diamond Keyframes + Transform settings.
 */
enum class CameraMotionPreset(
    val id: String,
    val label: String,
    val description: String,
) {
    ZOOM_IN("zoom_in", "Zoom In", "Smooth cinematic push-in (1.0x -> 1.25x)"),
    ZOOM_OUT("zoom_out", "Zoom Out", "Reveal pullback (1.28x -> 1.0x)"),
    PAN_LEFT("pan_left", "Pan Left", "Steady horizontal camera pan left"),
    PAN_RIGHT("pan_right", "Pan Right", "Steady horizontal camera pan right"),
    CAMERA_SHAKE("camera_shake", "Camera Shake", "Dynamic handheld kinetic impact"),
    STABILIZE("stabilize", "Stabilization", "1.08x micro-crop + smooth anchor lock"),
    AUTO_REFRAME("auto_reframe", "Auto Reframe", "Center-weighted subject framing"),
    PERSPECTIVE("perspective", "Perspective", "Subtle dynamic Dutch tilt & zoom");
}

/**
 * Audio Pro enhancement & voice processing presets.
 */
enum class AudioVoiceChangerPreset(
    val id: String,
    val label: String,
) {
    ORIGINAL("original", "Original"),
    DEEP_CINEMA("deep", "Deep Cinema"),
    STUDIO_BROADCAST("broadcast", "Broadcast"),
    BRIGHT_CHIPMUNK("bright", "High Pitch"),
    ROBOT_SYNTH("robot", "Cyber Synth"),
    ECHO_HALL("echo", "Echo Hall");
}

enum class AudioEqPreset(
    val id: String,
    val label: String,
) {
    FLAT("flat", "Balanced"),
    VOCAL_BOOST("vocal", "Vocal Boost"),
    BASS_PUNCH("bass", "Bass Punch"),
    PODCAST_CLEAR("podcast", "Podcast Clarity"),
    CINEMA_WIDE("cinema", "Cinema Wide");
}

/**
 * Categories inside the CapCut "More" Pro Studio Tools Hub.
 */
enum class CapCutMoreCategory(
    val id: String,
    val label: String,
) {
    MEDIA_IMPORT("media", "Media"),
    CLIP_CAMERA("clip", "Clip & Cam"),
    AUDIO_PRO("audio", "Audio"),
    TRANSITIONS("transitions", "Transitions"),
    TIMELINE_RATIO("timeline", "Timeline"),
    AI_PRO("ai_pro", "AI & Pro"),
    PROJECT_EXPORT("project", "Project");
}

/**
 * Exact 30-tool collapsible dark animation video editor bottom toolbar for NCC PRO:
 * Split, Speed, Volume, Animation, Delete, Crop, Transition, Smart Crop, Mirror, Collage,
 * Filter, Adjust, Copy, Rotate, Property, Beauty, Denoise, VoiceShift, Stabilize,
 * Video Effects, Smart Cutout, Beat Sync, Opacity, Freeze, Mask, Chroma, Overlay,
 * Replace, Reverse, Order.
 */
enum class DarkEditorTool(
    val id: String,
    val label: String,
) {
    SPLIT("split", "Split"),
    SPEED("speed", "Speed"),
    VOLUME("volume", "Volume"),
    ANIMATION("animation", "Animation"),
    DELETE("delete", "Delete"),
    CROP("crop", "Crop"),
    TRANSITION("transition", "Transition"),
    SMART_CROP("smart_crop", "Smart Crop"),
    MIRROR("mirror", "Mirror"),
    COLLAGE("collage", "Collage"),
    FILTER("filter", "Filter"),
    ADJUST("adjust", "Adjust"),
    COPY("copy", "Copy"),
    ROTATE("rotate", "Rotate"),
    PROPERTY("property", "Property"),
    BEAUTY("beauty", "Beauty"),
    DENOISE("denoise", "Denoise"),
    VOICE_SHIFT("voice_shift", "VoiceShift"),
    STABILIZE("stabilize", "Stabilize"),
    VIDEO_EFFECTS("video_effects", "Video Effects"),
    SMART_CUTOUT("smart_cutout", "Smart Cutout"),
    BEAT_SYNC("beat_sync", "Beat Sync"),
    OPACITY("opacity", "Opacity"),
    FREEZE("freeze", "Freeze"),
    MASK("mask", "Mask"),
    CHROMA("chroma", "Chroma"),
    OVERLAY("overlay", "Overlay"),
    REPLACE("replace", "Replace"),
    REVERSE("reverse", "Reverse"),
    ORDER("order", "Order");
}

/**
 * Multi-frame Collage / PiP layout presets applied to overlay layers in the dark animation editor.
 */
enum class CollageLayoutPreset(
    val id: String,
    val label: String,
    val description: String,
) {
    SIDE_BY_SIDE("side_by_side", "Side by Side", "Left & right split frame layout"),
    TOP_BOTTOM("top_bottom", "Top & Bottom", "Vertical dual stacked split"),
    PIP_CORNER("pip_corner", "PiP Corner", "Floating picture-in-picture card"),
    GRID_2X2("grid_2x2", "2x2 Grid", "Four-corner animated collage grid");
}

