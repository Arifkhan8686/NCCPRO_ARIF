package com.example.data.repository

import com.example.R
import com.example.data.model.AspectRatioPreset
import com.example.data.model.TemplateItem

class TemplateRepository {

    val categories: List<String> = listOf(
        "All",
        "Cinematic",
        "Reels",
        "Vlog",
        "Motion FX",
        "Commercial",
    )

    fun getTrendingTemplates(): List<TemplateItem> = listOf(
        TemplateItem(
            id = "tpl_neon_noir",
            title = "Neon Skyline Cut",
            category = "Cinematic",
            durationMs = 24_000L,
            clipSlots = 6,
            aspectRatio = AspectRatioPreset.RATIO_16_9,
            targetFps = 60,
            badge = "PRO LUT",
            description = "Anamorphic blue-gold night color grade with beat-synced speed ramps.",
            previewRes = R.drawable.img_template_cinematic_1797096045791,
        ),
        TemplateItem(
            id = "tpl_golden_coast",
            title = "Golden Hour Drift",
            category = "Vlog",
            durationMs = 32_000L,
            clipSlots = 8,
            aspectRatio = AspectRatioPreset.RATIO_9_16,
            targetFps = 30,
            badge = "TRENDING",
            description = "Warm sunset travel film reel with smooth cross-dissolves and minimal titles.",
            previewRes = R.drawable.img_template_vlog_1797096046179,
        ),
        TemplateItem(
            id = "tpl_prism_pulse",
            title = "Prism Glitch Pulse",
            category = "Motion FX",
            durationMs = 15_000L,
            clipSlots = 5,
            aspectRatio = AspectRatioPreset.RATIO_9_16,
            targetFps = 60,
            badge = "60 FPS",
            description = "High-energy chromatic prism transitions tuned for music drops and vertical reels.",
            previewRes = R.drawable.img_template_glitch_1797096045552,
        ),
        TemplateItem(
            id = "tpl_luxury_stage",
            title = "Obsidian Showcase",
            category = "Commercial",
            durationMs = 20_000L,
            clipSlots = 4,
            aspectRatio = AspectRatioPreset.RATIO_4_5,
            targetFps = 30,
            badge = "STUDIO",
            description = "Clean studio product reveal with gold typography titles and rim-light vignette.",
            previewRes = R.drawable.img_template_promo_1797096046395,
        ),
        TemplateItem(
            id = "tpl_vertical_cinema",
            title = "Midnight Reels Intro",
            category = "Reels",
            durationMs = 18_000L,
            clipSlots = 5,
            aspectRatio = AspectRatioPreset.RATIO_9_16,
            targetFps = 60,
            badge = "REELS",
            description = "Fast vertical hook opener with kinetic captions and bass-drop zoom cuts.",
            previewRes = R.drawable.img_template_cinematic_1797096045791,
        ),
        TemplateItem(
            id = "tpl_coastal_story",
            title = "Horizon Film Diary",
            category = "Cinematic",
            durationMs = 45_000L,
            clipSlots = 10,
            aspectRatio = AspectRatioPreset.RATIO_16_9,
            targetFps = 30,
            badge = "4K READY",
            description = "Widescreen documentary pacing with subtle film grain and ambient audio bed.",
            previewRes = R.drawable.img_template_vlog_1797096046179,
        ),
    )
}
