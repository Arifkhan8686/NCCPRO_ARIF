package com.example.data.model

enum class FilterCategory(val label: String) {
    ALL("All"),
    CINEMATIC("Cinematic"),
    HDR("HDR"),
    COLOR_GRADE("Color Grade"),
}

data class CinematicFilterPreset(
    val id: String,
    val name: String,
    val category: FilterCategory,
    val accentArgb: Long,
    val brightness: Float = 0f,
    val contrast: Float = 0f,
    val saturation: Float = 0f,
    val exposure: Float = 0f,
    val temperature: Float = 0f,
    val tint: Float = 0f,
    val sharpness: Float = 0f,
    val highlights: Float = 0f,
    val shadows: Float = 0f,
    val hueShiftDegrees: Float = 0f,
    val vignetteStrength: Float = 0f,
)

enum class VideoEffectCategory(val label: String) {
    ALL("All"),
    GLITCH("Glitch"),
    VHS("VHS"),
    BLUR("Blur"),
    THREE_D("3D"),
    AI_FX("AI FX"),
}

data class VideoEffectPreset(
    val id: String,
    val name: String,
    val category: VideoEffectCategory,
    val description: String,
    val accentArgb: Long,
    val extraBlurDp: Float = 0f,
)

data class ClipLookOverride(
    val filterId: String = "none",
    val filterIntensity: Float = 1f,
    val effectId: String = "none",
    val effectIntensity: Float = 0.8f,
)

object StudioEffectsCatalog {

    val filters: List<CinematicFilterPreset> = listOf(
        CinematicFilterPreset("none", "Original", FilterCategory.ALL, 0xFF94A3B8L),
        // Cinematic Filters
        CinematicFilterPreset(
            id = "teal_orange",
            name = "Teal & Orange",
            category = FilterCategory.CINEMATIC,
            accentArgb = 0xFFFF8A3DL,
            contrast = 0.28f,
            saturation = 0.24f,
            temperature = 0.26f,
            tint = -0.10f,
            shadows = -0.14f,
            highlights = 0.12f,
            vignetteStrength = 0.35f,
        ),
        CinematicFilterPreset(
            id = "noir_bw",
            name = "Cinema Noir",
            category = FilterCategory.CINEMATIC,
            accentArgb = 0xFFE2E8F0L,
            contrast = 0.45f,
            saturation = -1.0f,
            shadows = -0.18f,
            highlights = 0.16f,
            sharpness = 0.30f,
            vignetteStrength = 0.45f,
        ),
        CinematicFilterPreset(
            id = "golden_hour",
            name = "Golden Hour",
            category = FilterCategory.CINEMATIC,
            accentArgb = 0xFFF5C542L,
            brightness = 0.08f,
            contrast = 0.18f,
            saturation = 0.22f,
            exposure = 0.12f,
            temperature = 0.45f,
            tint = 0.08f,
            vignetteStrength = 0.22f,
        ),
        CinematicFilterPreset(
            id = "cyber_neon",
            name = "Cyber Neon",
            category = FilterCategory.CINEMATIC,
            accentArgb = 0xFF00E5FFL,
            contrast = 0.36f,
            saturation = 0.48f,
            temperature = -0.32f,
            tint = 0.32f,
            hueShiftDegrees = -10f,
            vignetteStrength = 0.38f,
        ),
        CinematicFilterPreset(
            id = "nordic_cool",
            name = "Nordic Frost",
            category = FilterCategory.CINEMATIC,
            accentArgb = 0xFF60A5FAL,
            contrast = 0.16f,
            saturation = -0.18f,
            temperature = -0.40f,
            highlights = 0.15f,
            vignetteStrength = 0.25f,
        ),
        CinematicFilterPreset(
            id = "moody_emerald",
            name = "Moody Emerald",
            category = FilterCategory.CINEMATIC,
            accentArgb = 0xFF2EE59DL,
            brightness = -0.08f,
            contrast = 0.26f,
            saturation = -0.12f,
            temperature = -0.18f,
            tint = -0.28f,
            shadows = -0.16f,
            vignetteStrength = 0.42f,
        ),
        // HDR Effects
        CinematicFilterPreset(
            id = "hdr_vivid",
            name = "HDR Vivid",
            category = FilterCategory.HDR,
            accentArgb = 0xFF2979FFL,
            brightness = 0.05f,
            contrast = 0.42f,
            saturation = 0.44f,
            exposure = 0.10f,
            sharpness = 0.65f,
            highlights = 0.24f,
            shadows = 0.22f,
        ),
        CinematicFilterPreset(
            id = "hdr_cinema",
            name = "HDR Cinema Pro",
            category = FilterCategory.HDR,
            accentArgb = 0xFFF5C542L,
            contrast = 0.52f,
            saturation = 0.28f,
            sharpness = 0.75f,
            highlights = 0.28f,
            shadows = 0.18f,
            vignetteStrength = 0.24f,
        ),
        // Color Grading LUTs
        CinematicFilterPreset(
            id = "lut_kodak_2383",
            name = "Kodak 2383 LUT",
            category = FilterCategory.COLOR_GRADE,
            accentArgb = 0xFFFFB74DL,
            contrast = 0.30f,
            saturation = 0.16f,
            temperature = 0.20f,
            tint = -0.06f,
            shadows = -0.10f,
            highlights = 0.10f,
            vignetteStrength = 0.28f,
        ),
        CinematicFilterPreset(
            id = "lut_arri_logc",
            name = "ARRI Film LUT",
            category = FilterCategory.COLOR_GRADE,
            accentArgb = 0xFF00E5FFL,
            brightness = 0.04f,
            contrast = 0.22f,
            saturation = 0.10f,
            temperature = 0.08f,
            shadows = 0.12f,
            highlights = -0.06f,
        ),
        CinematicFilterPreset(
            id = "lut_bleach_bypass",
            name = "Bleach Bypass",
            category = FilterCategory.COLOR_GRADE,
            accentArgb = 0xFFB388FFL,
            contrast = 0.55f,
            saturation = -0.52f,
            sharpness = 0.45f,
            shadows = -0.22f,
            vignetteStrength = 0.40f,
        ),
    )

    val effects: List<VideoEffectPreset> = listOf(
        VideoEffectPreset("none", "None", VideoEffectCategory.ALL, "Clean original frame", 0xFF94A3B8L),
        // Glitch
        VideoEffectPreset("glitch_rgb", "RGB Chromatic Glitch", VideoEffectCategory.GLITCH, "Animated cyan/crimson split & jitter slices", 0xFFFF4D6DL),
        VideoEffectPreset("glitch_signal", "Signal Tear Glitch", VideoEffectCategory.GLITCH, "Digital tracking interference & scan bursts", 0xFF00E5FFL),
        // VHS
        VideoEffectPreset("vhs_1994", "VHS Retro '94", VideoEffectCategory.VHS, "CRT scanlines, tape drift & camcorder PLAY OSD", 0xFFF5C542L),
        VideoEffectPreset("vhs_camcorder", "MiniDV Camcorder", VideoEffectCategory.VHS, "Vintage interlaced lines, warm grain & REC frame", 0xFFFF8A3DL),
        // Blur Effects
        VideoEffectPreset("blur_dream", "Dreamy Soft Blur", VideoEffectCategory.BLUR, "GPU Gaussian blur with luminous studio mist", 0xFFB388FFL, extraBlurDp = 7f),
        VideoEffectPreset("blur_focus", "Cinema Focus Vignette", VideoEffectCategory.BLUR, "Deep radial lens vignette framing the subject", 0xFF2979FFL),
        // 3D Effects
        VideoEffectPreset("3d_orbit", "3D Camera Tilt", VideoEffectCategory.THREE_D, "Dynamic 3D perspective pitch & yaw motion", 0xFF00E5FFL),
        VideoEffectPreset("3d_cube_swing", "3D Stage Swing", VideoEffectCategory.THREE_D, "Wide 3D depth swing with metallic sheen", 0xFFF5C542L),
        // AI / Smart GPU Effects
        VideoEffectPreset("ai_auto_enhance", "AI Smart Clarity", VideoEffectCategory.AI_FX, "Auto HDR micro-contrast & balanced cinema pop", 0xFF2EE59DL),
        VideoEffectPreset("ai_neon_edge", "AI Neon Aura", VideoEffectCategory.AI_FX, "Pulsing electric blue & gold cyberpunk rim glow", 0xFF2979FFL),
        VideoEffectPreset("ai_portrait_glow", "AI Portrait Glow", VideoEffectCategory.AI_FX, "Warm luminous subject halo & soft skin tone", 0xFFFF8A3DL),
    )

    fun filterById(id: String): CinematicFilterPreset =
        filters.firstOrNull { it.id == id } ?: filters.first()

    fun effectById(id: String): VideoEffectPreset =
        effects.firstOrNull { it.id == id } ?: effects.first()
}
