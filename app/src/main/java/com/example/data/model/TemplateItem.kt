package com.example.data.model

import androidx.annotation.DrawableRes

data class TemplateItem(
    val id: String,
    val title: String,
    val category: String,
    val durationMs: Long,
    val clipSlots: Int,
    val aspectRatio: AspectRatioPreset,
    val targetFps: Int,
    val badge: String?,
    val description: String,
    @DrawableRes val previewRes: Int,
)
