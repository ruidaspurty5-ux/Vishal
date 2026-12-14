package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

val BgPrimary = Color(0xFF08090F)
val BgSecondary = Color(0xFF10121C)
val CardSurface = Color(0xFF141725)
val CardSurfaceElevated = Color(0xFF1B1F33)

val ElectricPurple = Color(0xFF8B5CF6)
val ElectricPurpleLight = Color(0xFFA78BFA)
val ElectricPurpleDark = Color(0xFF6D28D9)
val BrightBlue = Color(0xFF3B82F6)
val BrightBlueLight = Color(0xFF60A5FA)
val CyanAccent = Color(0xFF38BDF8)

val TextWhite = Color(0xFFFFFFFF)
val TextSecondary = Color(0xFFE4E4E7)
val TextMuted = Color(0xFFA1A1AA)
val TextSubtle = Color(0xFF71717A)

val BorderSubtle = Color(0xFF22263C)
val BorderGlass = Color(0x33FFFFFF)
val BorderPurpleGlow = Color(0x668B5CF6)

val SuccessGreen = Color(0xFF10B981)
val WarningAmber = Color(0xFFF59E0B)
val ErrorRose = Color(0xFFF43F5E)

val BrandGradientHorizontal = Brush.horizontalGradient(
    colors = listOf(ElectricPurple, BrightBlue)
)

val BrandGradientDiagonal = Brush.linearGradient(
    colors = listOf(ElectricPurple, BrightBlue)
)

val SoftCardGradient = Brush.verticalGradient(
    colors = listOf(Color(0xFF171B2E), CardSurface)
)
