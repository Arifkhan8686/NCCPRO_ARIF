package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val NccProDarkColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = TextPrimary,
    primaryContainer = ElectricBlueContainer,
    onPrimaryContainer = ElectricBlueBright,
    secondary = ProGold,
    onSecondary = NavyVoid,
    secondaryContainer = ProGoldContainer,
    onSecondaryContainer = ProGoldLight,
    tertiary = ElectricCyan,
    onTertiary = NavyVoid,
    background = NavyVoid,
    onBackground = TextPrimary,
    surface = NavySurface,
    onSurface = TextPrimary,
    surfaceVariant = NavyCard,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = NavyVoid,
    surfaceContainerLow = NavyDeep,
    surfaceContainer = NavySurface,
    surfaceContainerHigh = NavyCard,
    surfaceContainerHighest = NavyCardElevated,
    outline = NavyBorder,
    outlineVariant = NavyBorderSubtle,
    error = StatusCrimson,
    onError = TextPrimary,
    errorContainer = StatusCrimsonContainer,
    onErrorContainer = StatusCrimson,
)

@Composable
fun NccProTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = NccProDarkColorScheme,
        typography = NccProTypography,
        shapes = NccProShapes,
        content = content,
    )
}
