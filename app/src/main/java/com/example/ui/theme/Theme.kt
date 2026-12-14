package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ClipGeniusDarkColorScheme = darkColorScheme(
    primary = ElectricPurple,
    onPrimary = TextWhite,
    primaryContainer = ElectricPurpleDark,
    onPrimaryContainer = TextWhite,
    secondary = BrightBlue,
    onSecondary = TextWhite,
    secondaryContainer = ColorTokens.BlueContainer,
    onSecondaryContainer = TextWhite,
    tertiary = CyanAccent,
    onTertiary = BgPrimary,
    background = BgPrimary,
    onBackground = TextWhite,
    surface = BgSecondary,
    onSurface = TextWhite,
    surfaceVariant = CardSurface,
    onSurfaceVariant = TextMuted,
    surfaceContainerLowest = BgPrimary,
    surfaceContainerLow = BgSecondary,
    surfaceContainer = CardSurface,
    surfaceContainerHigh = CardSurfaceElevated,
    outline = BorderSubtle,
    outlineVariant = BorderSubtle,
    error = ErrorRose,
    onError = TextWhite
)

private object ColorTokens {
    val BlueContainer = androidx.compose.ui.graphics.Color(0xFF172554)
}

val ClipGeniusShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ClipGeniusTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ClipGeniusDarkColorScheme,
        typography = ClipGeniusTypography,
        shapes = ClipGeniusShapes,
        content = content
    )
}
