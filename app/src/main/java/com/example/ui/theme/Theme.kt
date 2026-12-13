package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val LocalNccProPalette = staticCompositionLocalOf {
    resolveNccProPalette(
        themeMode = AppThemeMode.DARK_NAVY,
        accentColor = AppAccentColor.GOLD,
        isSystemInDarkTheme = true,
    )
}

private fun NccProPalette.toMaterialColorScheme(): ColorScheme {
    return if (isLight) {
        lightColorScheme(
            primary = electricBlue,
            onPrimary = Color.White,
            primaryContainer = electricBlueContainer,
            onPrimaryContainer = electricBlueDeep,
            secondary = proGold,
            onSecondary = Color.White,
            secondaryContainer = proGoldContainer,
            onSecondaryContainer = proGoldDark,
            tertiary = electricCyan,
            onTertiary = Color.White,
            background = navyVoid,
            onBackground = textPrimary,
            surface = navyCard,
            onSurface = textPrimary,
            surfaceVariant = navySurface,
            onSurfaceVariant = textSecondary,
            surfaceContainerLowest = navyCard,
            surfaceContainerLow = navyVoid,
            surfaceContainer = navySurface,
            surfaceContainerHigh = navyCardElevated,
            surfaceContainerHighest = navyBorderSubtle,
            outline = navyBorder,
            outlineVariant = navyBorderSubtle,
            error = statusCrimson,
            onError = Color.White,
            errorContainer = statusCrimsonContainer,
            onErrorContainer = statusCrimson,
        )
    } else {
        darkColorScheme(
            primary = electricBlue,
            onPrimary = Color.White,
            primaryContainer = electricBlueContainer,
            onPrimaryContainer = electricBlueBright,
            secondary = proGold,
            onSecondary = navyVoid,
            secondaryContainer = proGoldContainer,
            onSecondaryContainer = proGoldLight,
            tertiary = electricCyan,
            onTertiary = navyVoid,
            background = navyVoid,
            onBackground = textPrimary,
            surface = navySurface,
            onSurface = textPrimary,
            surfaceVariant = navyCard,
            onSurfaceVariant = textSecondary,
            surfaceContainerLowest = navyVoid,
            surfaceContainerLow = navyDeep,
            surfaceContainer = navySurface,
            surfaceContainerHigh = navyCard,
            surfaceContainerHighest = navyCardElevated,
            outline = navyBorder,
            outlineVariant = navyBorderSubtle,
            error = statusCrimson,
            onError = Color.White,
            errorContainer = statusCrimsonContainer,
            onErrorContainer = statusCrimson,
        )
    }
}

@Composable
fun NccProTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK_NAVY,
    accentColor: AppAccentColor = AppAccentColor.GOLD,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val palette = remember(themeMode, accentColor, systemDark) {
        resolveNccProPalette(
            themeMode = themeMode,
            accentColor = accentColor,
            isSystemInDarkTheme = systemDark,
        )
    }
    if (ActiveNccProPaletteState.value != palette) {
        ActiveNccProPaletteState.value = palette
    }

    val colorScheme = remember(palette) { palette.toMaterialColorScheme() }

    CompositionLocalProvider(LocalNccProPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = NccProTypography,
            shapes = NccProShapes,
            content = content,
        )
    }
}
