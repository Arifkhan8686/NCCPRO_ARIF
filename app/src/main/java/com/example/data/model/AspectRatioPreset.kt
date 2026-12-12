package com.example.data.model

enum class AspectRatioPreset(
    val id: String,
    val label: String,
    val platformHint: String,
    val ratioFloat: Float,
) {
    RATIO_9_16("9:16", "9:16", "Reels / Shorts", 9f / 16f),
    RATIO_16_9("16:9", "16:9", "YouTube / Cinema", 16f / 9f),
    RATIO_1_1("1:1", "1:1", "Square Feed", 1f),
    RATIO_4_5("4:5", "4:5", "Portrait Post", 4f / 5f),
    RATIO_3_4("3:4", "3:4", "Editorial", 3f / 4f),
    CUSTOM("custom", "Custom", "Manual Canvas", 16f / 9f);

    companion object {
        fun fromId(id: String): AspectRatioPreset =
            entries.firstOrNull { it.id == id } ?: RATIO_9_16
    }
}
