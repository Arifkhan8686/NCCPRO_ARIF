package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color

/**
 * User-selectable studio appearance theme modes persisted in DataStore.
 */
enum class AppThemeMode(
    val id: String,
    val label: String,
    val subtitle: String,
    val previewBgArgb: Long,
    val previewCardArgb: Long,
) {
    DARK_NAVY(
        id = "dark_navy",
        label = "Dark Navy",
        subtitle = "Signature dark navy & gold",
        previewBgArgb = 0xFF070C18L,
        previewCardArgb = 0xFF15223DL,
    ),
    MIDNIGHT_BLACK(
        id = "midnight_black",
        label = "Midnight Black",
        subtitle = "Pure OLED deep black",
        previewBgArgb = 0xFF000000L,
        previewCardArgb = 0xFF12131AL,
    ),
    LIGHT(
        id = "light",
        label = "Light Mode",
        subtitle = "Clean daylight studio",
        previewBgArgb = 0xFFF4F7FCL,
        previewCardArgb = 0xFFFFFFFFL,
    ),
    SYSTEM(
        id = "system",
        label = "System Default",
        subtitle = "Follows Android mode",
        previewBgArgb = 0xFF0F192EL,
        previewCardArgb = 0xFFEBF0F9L,
    );

    companion object {
        fun fromId(id: String?): AppThemeMode =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: DARK_NAVY
    }
}

/**
 * User-selectable studio accent colors updating active borders, buttons, and highlights app-wide.
 */
enum class AppAccentColor(
    val id: String,
    val label: String,
    val swatchHex: Long,
) {
    GOLD(
        id = "gold",
        label = "Gold",
        swatchHex = 0xFFF5C542L,
    ),
    ELECTRIC_BLUE(
        id = "electric_blue",
        label = "Electric Blue",
        swatchHex = 0xFF2979FFL,
    ),
    EMERALD(
        id = "emerald",
        label = "Emerald",
        swatchHex = 0xFF10B981L,
    ),
    PURPLE(
        id = "purple",
        label = "Purple",
        swatchHex = 0xFF8B5CF6L,
    );

    companion object {
        fun fromId(id: String?): AppAccentColor =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: GOLD
    }
}

/**
 * Complete semantic color palette for NCC Pro supporting Dark Navy, Midnight Black,
 * Light Mode, System Default, and dynamic Accent Color harmonies.
 */
@Immutable
data class NccProPalette(
    val isLight: Boolean,
    val themeMode: AppThemeMode,
    val accentColor: AppAccentColor,
    val navyVoid: Color,
    val navyDeep: Color,
    val navySurface: Color,
    val navyCard: Color,
    val navyCardElevated: Color,
    val navyBorder: Color,
    val navyBorderSubtle: Color,
    val electricBlue: Color,
    val electricBlueBright: Color,
    val electricBlueDeep: Color,
    val electricCyan: Color,
    val electricBlueContainer: Color,
    val proGold: Color,
    val proGoldLight: Color,
    val proGoldDark: Color,
    val proGoldContainer: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val statusEmerald: Color,
    val statusEmeraldContainer: Color,
    val statusCrimson: Color,
    val statusCrimsonContainer: Color,
    val statusViolet: Color,
    val statusTeal: Color,
)

private data class AccentBundle(
    val primary: Color,
    val primaryBright: Color,
    val primaryDeep: Color,
    val cyan: Color,
    val primaryContainer: Color,
    val highlight: Color,
    val highlightLight: Color,
    val highlightDark: Color,
    val highlightContainer: Color,
)

private fun resolveAccentBundle(
    accent: AppAccentColor,
    isLight: Boolean,
    isOledBlack: Boolean,
): AccentBundle = when (accent) {
    AppAccentColor.GOLD -> if (isLight) {
        AccentBundle(
            primary = Color(0xFF1D63E6),
            primaryBright = Color(0xFF1551C2),
            primaryDeep = Color(0xFF0E3D99),
            cyan = Color(0xFF0284C7),
            primaryContainer = Color(0xFFDBEAFE),
            highlight = Color(0xFFB47800),
            highlightLight = Color(0xFFD99A16),
            highlightDark = Color(0xFF8C5B00),
            highlightContainer = Color(0xFFFEF3C7),
        )
    } else {
        AccentBundle(
            primary = Color(0xFF2979FF),
            primaryBright = Color(0xFF4D94FF),
            primaryDeep = Color(0xFF1251C9),
            cyan = Color(0xFF00C2FF),
            primaryContainer = if (isOledBlack) Color(0xFF0D2044) else Color(0xFF122854),
            highlight = Color(0xFFF5C542),
            highlightLight = Color(0xFFFFDF7E),
            highlightDark = Color(0xFFC9971C),
            highlightContainer = if (isOledBlack) Color(0xFF29210C) else Color(0xFF332A12),
        )
    }

    AppAccentColor.ELECTRIC_BLUE -> if (isLight) {
        AccentBundle(
            primary = Color(0xFF1D63E6),
            primaryBright = Color(0xFF1551C2),
            primaryDeep = Color(0xFF0E3D99),
            cyan = Color(0xFF0284C7),
            primaryContainer = Color(0xFFDBEAFE),
            highlight = Color(0xFF1D63E6),
            highlightLight = Color(0xFF3B82F6),
            highlightDark = Color(0xFF1246B0),
            highlightContainer = Color(0xFFE0ECFF),
        )
    } else {
        AccentBundle(
            primary = Color(0xFF2979FF),
            primaryBright = Color(0xFF5CA0FF),
            primaryDeep = Color(0xFF1251C9),
            cyan = Color(0xFF00C2FF),
            primaryContainer = if (isOledBlack) Color(0xFF0B1E42) else Color(0xFF122854),
            highlight = Color(0xFF5CA0FF),
            highlightLight = Color(0xFF93C5FD),
            highlightDark = Color(0xFF2563EB),
            highlightContainer = if (isOledBlack) Color(0xFF0B1F42) else Color(0xFF122C5C),
        )
    }

    AppAccentColor.EMERALD -> if (isLight) {
        AccentBundle(
            primary = Color(0xFF059669),
            primaryBright = Color(0xFF047857),
            primaryDeep = Color(0xFF065F46),
            cyan = Color(0xFF0D9488),
            primaryContainer = Color(0xFFD1FAE5),
            highlight = Color(0xFF047857),
            highlightLight = Color(0xFF10B981),
            highlightDark = Color(0xFF065F46),
            highlightContainer = Color(0xFFD1FAE5),
        )
    } else {
        AccentBundle(
            primary = Color(0xFF10B981),
            primaryBright = Color(0xFF34D399),
            primaryDeep = Color(0xFF059669),
            cyan = Color(0xFF2DD4BF),
            primaryContainer = if (isOledBlack) Color(0xFF08261B) else Color(0xFF0C3325),
            highlight = Color(0xFF34D399),
            highlightLight = Color(0xFF6EE7B7),
            highlightDark = Color(0xFF059669),
            highlightContainer = if (isOledBlack) Color(0xFF08261B) else Color(0xFF0D3326),
        )
    }

    AppAccentColor.PURPLE -> if (isLight) {
        AccentBundle(
            primary = Color(0xFF7C3AED),
            primaryBright = Color(0xFF6D28D9),
            primaryDeep = Color(0xFF5B21B6),
            cyan = Color(0xFF9333EA),
            primaryContainer = Color(0xFFEDE9FE),
            highlight = Color(0xFF6D28D9),
            highlightLight = Color(0xFF8B5CF6),
            highlightDark = Color(0xFF5B21B6),
            highlightContainer = Color(0xFFEDE9FE),
        )
    } else {
        AccentBundle(
            primary = Color(0xFF8B5CF6),
            primaryBright = Color(0xFFA78BFA),
            primaryDeep = Color(0xFF6D28D9),
            cyan = Color(0xFFC084FC),
            primaryContainer = if (isOledBlack) Color(0xFF1F123A) else Color(0xFF27184A),
            highlight = Color(0xFFB794F6),
            highlightLight = Color(0xFFD6BCFA),
            highlightDark = Color(0xFF7C3AED),
            highlightContainer = if (isOledBlack) Color(0xFF22133F) else Color(0xFF2A194F),
        )
    }
}

fun resolveNccProPalette(
    themeMode: AppThemeMode,
    accentColor: AppAccentColor,
    isSystemInDarkTheme: Boolean,
): NccProPalette {
    val effectiveMode = when (themeMode) {
        AppThemeMode.SYSTEM -> if (isSystemInDarkTheme) AppThemeMode.DARK_NAVY else AppThemeMode.LIGHT
        else -> themeMode
    }
    val isLight = effectiveMode == AppThemeMode.LIGHT
    val isOled = effectiveMode == AppThemeMode.MIDNIGHT_BLACK
    val accent = resolveAccentBundle(accentColor, isLight = isLight, isOledBlack = isOled)

    return when (effectiveMode) {
        AppThemeMode.LIGHT -> NccProPalette(
            isLight = true,
            themeMode = themeMode,
            accentColor = accentColor,
            navyVoid = Color(0xFFF4F7FC),
            navyDeep = Color(0xFFFFFFFF),
            navySurface = Color(0xFFEBF0F9),
            navyCard = Color(0xFFFFFFFF),
            navyCardElevated = Color(0xFFE2E9F5),
            navyBorder = Color(0xFFC2CFE3),
            navyBorderSubtle = Color(0xFFDCE4F2),
            electricBlue = accent.primary,
            electricBlueBright = accent.primaryBright,
            electricBlueDeep = accent.primaryDeep,
            electricCyan = accent.cyan,
            electricBlueContainer = accent.primaryContainer,
            proGold = accent.highlight,
            proGoldLight = accent.highlightLight,
            proGoldDark = accent.highlightDark,
            proGoldContainer = accent.highlightContainer,
            textPrimary = Color(0xFF0D1526),
            textSecondary = Color(0xFF3E4E6C),
            textMuted = Color(0xFF5E7090),
            statusEmerald = Color(0xFF059669),
            statusEmeraldContainer = Color(0xFFDCFCE7),
            statusCrimson = Color(0xFFDC2626),
            statusCrimsonContainer = Color(0xFFFEE2E2),
            statusViolet = Color(0xFF7C3AED),
            statusTeal = Color(0xFF0D9488),
        )

        AppThemeMode.MIDNIGHT_BLACK -> NccProPalette(
            isLight = false,
            themeMode = themeMode,
            accentColor = accentColor,
            navyVoid = Color(0xFF000000),
            navyDeep = Color(0xFF050608),
            navySurface = Color(0xFF0D0E13),
            navyCard = Color(0xFF13151C),
            navyCardElevated = Color(0xFF1C1F2A),
            navyBorder = Color(0xFF2B2F40),
            navyBorderSubtle = Color(0xFF1C1F2B),
            electricBlue = accent.primary,
            electricBlueBright = accent.primaryBright,
            electricBlueDeep = accent.primaryDeep,
            electricCyan = accent.cyan,
            electricBlueContainer = accent.primaryContainer,
            proGold = accent.highlight,
            proGoldLight = accent.highlightLight,
            proGoldDark = accent.highlightDark,
            proGoldContainer = accent.highlightContainer,
            textPrimary = Color(0xFFFFFFFF),
            textSecondary = Color(0xFFA8B0C2),
            textMuted = Color(0xFF727B90),
            statusEmerald = Color(0xFF22C55E),
            statusEmeraldContainer = Color(0xFF0B2416),
            statusCrimson = Color(0xFFFF4D67),
            statusCrimsonContainer = Color(0xFF301018),
            statusViolet = Color(0xFF8B5CF6),
            statusTeal = Color(0xFF14B8A6),
        )

        else -> NccProPalette(
            isLight = false,
            themeMode = themeMode,
            accentColor = accentColor,
            navyVoid = Color(0xFF070C18),
            navyDeep = Color(0xFF0B1222),
            navySurface = Color(0xFF0F192E),
            navyCard = Color(0xFF15223D),
            navyCardElevated = Color(0xFF1C2D50),
            navyBorder = Color(0xFF263A63),
            navyBorderSubtle = Color(0xFF1B2B4B),
            electricBlue = accent.primary,
            electricBlueBright = accent.primaryBright,
            electricBlueDeep = accent.primaryDeep,
            electricCyan = accent.cyan,
            electricBlueContainer = accent.primaryContainer,
            proGold = accent.highlight,
            proGoldLight = accent.highlightLight,
            proGoldDark = accent.highlightDark,
            proGoldContainer = accent.highlightContainer,
            textPrimary = Color(0xFFF5F8FF),
            textSecondary = Color(0xFFA0B0CE),
            textMuted = Color(0xFF6A7B9E),
            statusEmerald = Color(0xFF22C55E),
            statusEmeraldContainer = Color(0xFF0F2E1E),
            statusCrimson = Color(0xFFFF4D67),
            statusCrimsonContainer = Color(0xFF3A141D),
            statusViolet = Color(0xFF8B5CF6),
            statusTeal = Color(0xFF14B8A6),
        )
    }
}

/**
 * Snapshot-backed active studio palette updated by [NccProTheme].
 * Reading any top-level color token below inside a Composable automatically subscribes
 * that scope to live Theme Mode and Accent Color updates across every screen.
 */
internal val ActiveNccProPaletteState = mutableStateOf(
    resolveNccProPalette(
        themeMode = AppThemeMode.DARK_NAVY,
        accentColor = AppAccentColor.GOLD,
        isSystemInDarkTheme = true,
    )
)

// Reactive Core Surfaces
val NavyVoid: Color get() = ActiveNccProPaletteState.value.navyVoid
val NavyDeep: Color get() = ActiveNccProPaletteState.value.navyDeep
val NavySurface: Color get() = ActiveNccProPaletteState.value.navySurface
val NavyCard: Color get() = ActiveNccProPaletteState.value.navyCard
val NavyCardElevated: Color get() = ActiveNccProPaletteState.value.navyCardElevated
val NavyBorder: Color get() = ActiveNccProPaletteState.value.navyBorder
val NavyBorderSubtle: Color get() = ActiveNccProPaletteState.value.navyBorderSubtle

// Reactive Interactive Primary & Accent Energy
val ElectricBlue: Color get() = ActiveNccProPaletteState.value.electricBlue
val ElectricBlueBright: Color get() = ActiveNccProPaletteState.value.electricBlueBright
val ElectricBlueDeep: Color get() = ActiveNccProPaletteState.value.electricBlueDeep
val ElectricCyan: Color get() = ActiveNccProPaletteState.value.electricCyan
val ElectricBlueContainer: Color get() = ActiveNccProPaletteState.value.electricBlueContainer

// Reactive Brand Highlight & Accent
val ProGold: Color get() = ActiveNccProPaletteState.value.proGold
val ProGoldLight: Color get() = ActiveNccProPaletteState.value.proGoldLight
val ProGoldDark: Color get() = ActiveNccProPaletteState.value.proGoldDark
val ProGoldContainer: Color get() = ActiveNccProPaletteState.value.proGoldContainer

// Reactive Text & Iconography
val TextPrimary: Color get() = ActiveNccProPaletteState.value.textPrimary
val TextSecondary: Color get() = ActiveNccProPaletteState.value.textSecondary
val TextMuted: Color get() = ActiveNccProPaletteState.value.textMuted

// Reactive Semantic Status
val StatusEmerald: Color get() = ActiveNccProPaletteState.value.statusEmerald
val StatusEmeraldContainer: Color get() = ActiveNccProPaletteState.value.statusEmeraldContainer
val StatusCrimson: Color get() = ActiveNccProPaletteState.value.statusCrimson
val StatusCrimsonContainer: Color get() = ActiveNccProPaletteState.value.statusCrimsonContainer
val StatusViolet: Color get() = ActiveNccProPaletteState.value.statusViolet
val StatusTeal: Color get() = ActiveNccProPaletteState.value.statusTeal
