package com.example.data.model

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.example.R
import com.example.data.local.TimelineTrackItemEntity

/**
 * 7 locally bundled studio Google Fonts for video titles, captions, and subtitles.
 */
enum class StudioFont(
    val id: String,
    val displayName: String,
    val styleTag: String,
    val fontRes: Int,
) {
    SPACE_GROTESK("space_grotesk", "Space Grotesk", "Modern", R.font.space_grotesk),
    BEBAS_NEUE("bebas_neue", "Bebas Neue", "Cinema", R.font.bebas_neue),
    OSWALD("oswald", "Oswald", "Impact", R.font.oswald),
    PLAYFAIR("playfair", "Playfair", "Editorial", R.font.playfair_display),
    PACIFICO("pacifico", "Pacifico", "Script", R.font.pacifico),
    PLUS_JAKARTA("plus_jakarta", "Plus Jakarta", "Clean", R.font.plus_jakarta_sans),
    JETBRAINS_MONO("jetbrains_mono", "JetBrains", "Tech", R.font.jetbrains_mono);

    fun toFontFamily(): FontFamily = FontFamily(Font(fontRes, FontWeight.Normal))

    companion object {
        fun fromId(id: String): StudioFont = entries.firstOrNull { it.id == id } ?: SPACE_GROTESK
    }
}

/**
 * Real-time timeline-synchronized animations for Text, Captions, and Stickers.
 */
enum class TextAnimationType(val id: String, val label: String) {
    NONE("none", "Static"),
    FADE_IN("fade_in", "Fade"),
    POP_BOUNCE("pop_bounce", "Pop Bounce"),
    SLIDE_UP("slide_up", "Slide Up"),
    SLIDE_LEFT("slide_left", "Slide Left"),
    TYPEWRITER("typewriter", "Typewriter"),
    ZOOM_IN("zoom_in", "Zoom In"),
    GLOW_PULSE("glow_pulse", "Pulse");

    companion object {
        fun fromId(id: String): TextAnimationType = entries.firstOrNull { it.id == id } ?: FADE_IN
    }
}

data class TextStyleConfig(
    val text: String = "",
    val fontId: String = StudioFont.SPACE_GROTESK.id,
    val fontSizeSp: Float = 20f,
    val textColorArgb: Long = 0xFFFFFFFFL,
    val strokeColorArgb: Long = 0xFF000000L,
    val strokeWidth: Float = 0f,
    val shadowEnabled: Boolean = true,
    val bgColorArgb: Long = 0xFF070C18L,
    val bgAlpha: Float = 0.72f,
    val animationType: String = TextAnimationType.FADE_IN.id,
    val posX: Float = 0.5f,
    val posY: Float = 0.82f,
    val rotationDegrees: Float = 0f,
    val isSubtitle: Boolean = false,
) {
    companion object {
        fun fromTrackItem(item: TimelineTrackItemEntity): TextStyleConfig = TextStyleConfig(
            text = item.content,
            fontId = item.fontId,
            fontSizeSp = item.fontSizeSp,
            textColorArgb = item.textColorArgb,
            strokeColorArgb = item.strokeColorArgb,
            strokeWidth = item.strokeWidth,
            shadowEnabled = item.shadowEnabled,
            bgColorArgb = item.bgColorArgb,
            bgAlpha = item.bgAlpha,
            animationType = item.animationType,
            posX = item.posX,
            posY = item.posY,
            rotationDegrees = item.rotationDegrees,
            isSubtitle = item.isSubtitle,
        )
    }
}

data class SubtitleStylePreset(
    val id: String,
    val name: String,
    val fontId: String,
    val fontSizeSp: Float,
    val textColorArgb: Long,
    val strokeColorArgb: Long,
    val strokeWidth: Float,
    val shadowEnabled: Boolean,
    val bgColorArgb: Long,
    val bgAlpha: Float,
    val animationType: String,
    val posY: Float,
)

object StudioTextPresets {

    val colorSwatches: List<Pair<String, Long>> = listOf(
        "White" to 0xFFFFFFFFL,
        "Gold" to 0xFFF5C542L,
        "Electric" to 0xFF2979FFL,
        "Cyan" to 0xFF00E5FFL,
        "Crimson" to 0xFFFF4D6DL,
        "Emerald" to 0xFF2EE59DL,
        "Sunset" to 0xFFFF8A3DL,
        "Violet" to 0xFFB388FFL,
        "Cream" to 0xFFFFF4D6L,
        "Obsidian" to 0xFF070C18L,
    )

    val subtitlePresets: List<SubtitleStylePreset> = listOf(
        SubtitleStylePreset(
            id = "cinema_classic",
            name = "Cinema Classic",
            fontId = StudioFont.PLUS_JAKARTA.id,
            fontSizeSp = 16f,
            textColorArgb = 0xFFFFFFFFL,
            strokeColorArgb = 0xFF000000L,
            strokeWidth = 2f,
            shadowEnabled = true,
            bgColorArgb = 0xFF070C18L,
            bgAlpha = 0.72f,
            animationType = TextAnimationType.FADE_IN.id,
            posY = 0.86f,
        ),
        SubtitleStylePreset(
            id = "creator_gold",
            name = "Creator Bold Gold",
            fontId = StudioFont.BEBAS_NEUE.id,
            fontSizeSp = 24f,
            textColorArgb = 0xFFF5C542L,
            strokeColorArgb = 0xFF000000L,
            strokeWidth = 6f,
            shadowEnabled = true,
            bgColorArgb = 0xFF070C18L,
            bgAlpha = 0f,
            animationType = TextAnimationType.POP_BOUNCE.id,
            posY = 0.78f,
        ),
        SubtitleStylePreset(
            id = "viral_impact",
            name = "Viral Impact",
            fontId = StudioFont.OSWALD.id,
            fontSizeSp = 21f,
            textColorArgb = 0xFFFFFFFFL,
            strokeColorArgb = 0xFF000000L,
            strokeWidth = 5f,
            shadowEnabled = true,
            bgColorArgb = 0xFF2979FFL,
            bgAlpha = 0.90f,
            animationType = TextAnimationType.SLIDE_UP.id,
            posY = 0.82f,
        ),
        SubtitleStylePreset(
            id = "editorial_serif",
            name = "Editorial Serif",
            fontId = StudioFont.PLAYFAIR.id,
            fontSizeSp = 18f,
            textColorArgb = 0xFFFFF4D6L,
            strokeColorArgb = 0xFF000000L,
            strokeWidth = 1.5f,
            shadowEnabled = true,
            bgColorArgb = 0xFF070C18L,
            bgAlpha = 0.55f,
            animationType = TextAnimationType.TYPEWRITER.id,
            posY = 0.84f,
        ),
    )

    fun argbToColor(argb: Long): Color = Color(argb.toInt())
}

enum class StickerCategory(val label: String) {
    ALL("All"),
    STUDIO("Studio"),
    CREATOR("Creator"),
    CINEMA("Cinema"),
    FX("FX & Mood"),
}

data class StudioStickerItem(
    val id: String,
    val label: String,
    val glyph: String,
    val category: StickerCategory,
    val accentArgb: Long,
)

object StudioStickerCatalog {
    val items: List<StudioStickerItem> = listOf(
        StudioStickerItem("rec_badge", "REC Badge", "● REC", StickerCategory.STUDIO, 0xFFFF4D6DL),
        StudioStickerItem("pro_tag", "Pro Tag", "★ PRO", StickerCategory.STUDIO, 0xFFF5C542L),
        StudioStickerItem("hdr_4k", "4K HDR", "4K HDR", StickerCategory.STUDIO, 0xFF00E5FFL),
        StudioStickerItem("raw_log", "RAW Log", "RAW LOG", StickerCategory.STUDIO, 0xFFE2E8F0L),
        StudioStickerItem("subscribe", "Subscribe", "▶ SUBSCRIBE", StickerCategory.CREATOR, 0xFFFF4D6DL),
        StudioStickerItem("follow", "Follow", "+ FOLLOW", StickerCategory.CREATOR, 0xFF2979FFL),
        StudioStickerItem("link_bio", "Link Bio", "↗ LINK", StickerCategory.CREATOR, 0xFF2EE59DL),
        StudioStickerItem("hot_trend", "Trending", "🔥 HOT", StickerCategory.CREATOR, 0xFFFF8A3DL),
        StudioStickerItem("live_now", "Live Pulse", "⚡ LIVE", StickerCategory.CREATOR, 0xFFF5C542L),
        StudioStickerItem("cinema_cut", "Cinema Cut", "🎬 CUT", StickerCategory.CINEMA, 0xFFF5C542L),
        StudioStickerItem("take_one", "Take 01", "TAKE 01", StickerCategory.CINEMA, 0xFFFFFFFFL),
        StudioStickerItem("play_mark", "Play Mark", "▶ PLAY", StickerCategory.CINEMA, 0xFF2EE59DL),
        StudioStickerItem("pause_mark", "Pause", "❚❚ PAUSE", StickerCategory.CINEMA, 0xFF00E5FFL),
        StudioStickerItem("fx_spark", "FX Spark", "✨ FX", StickerCategory.FX, 0xFFB388FFL),
        StudioStickerItem("boom_hit", "Boom!", "💥 BOOM", StickerCategory.FX, 0xFFFF8A3DL),
        StudioStickerItem("crown_vip", "VIP Crown", "👑 VIP", StickerCategory.FX, 0xFFF5C542L),
        StudioStickerItem("verified", "Verified", "✓ VERIFIED", StickerCategory.FX, 0xFF2979FFL),
        StudioStickerItem("sound_on", "Sound On", "🔊 SOUND ON", StickerCategory.FX, 0xFF00E5FFL),
    )
}
