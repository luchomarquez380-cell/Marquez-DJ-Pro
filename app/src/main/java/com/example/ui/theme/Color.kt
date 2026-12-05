package com.example.ui.theme

import androidx.compose.ui.graphics.Color

data class VdjPalette(
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val deckA: Color,
    val deckADim: Color,
    val deckB: Color,
    val deckBDim: Color,
    val cueRed: Color,
    val playGreen: Color,
    val fxPurple: Color,
    val warningAmber: Color,
    val isHighContrast: Boolean
)

val ClubDarkPalette = VdjPalette(
    background = Color(0xFF0A0D12),
    surface = Color(0xFF121721),
    surfaceElevated = Color(0xFF1A2130),
    border = Color(0xFF283246),
    textPrimary = Color(0xFFF3F6FA),
    textSecondary = Color(0xFF94A3B8),
    deckA = Color(0xFF00E5FF),
    deckADim = Color(0xFF083542),
    deckB = Color(0xFFFF9F1C),
    deckBDim = Color(0xFF3E2707),
    cueRed = Color(0xFFFF3B5C),
    playGreen = Color(0xFF00E676),
    fxPurple = Color(0xFFA855F7),
    warningAmber = Color(0xFFFBBF24),
    isHighContrast = false
)

val NightClubPalette = VdjPalette(
    background = Color(0xFF040507),
    surface = Color(0xFF0A0C10),
    surfaceElevated = Color(0xFF12141A),
    border = Color(0xFF2A181B),
    textPrimary = Color(0xFFE6C8C8),
    textSecondary = Color(0xFF9B7474),
    deckA = Color(0xFF38BDF8),
    deckADim = Color(0xFF082230),
    deckB = Color(0xFFEA580C),
    deckBDim = Color(0xFF2D1405),
    cueRed = Color(0xFFEF4444),
    playGreen = Color(0xFF22C55E),
    fxPurple = Color(0xFFC084FC),
    warningAmber = Color(0xFFF59E0B),
    isHighContrast = false
)

val HighContrastPalette = VdjPalette(
    background = Color(0xFF000000),
    surface = Color(0xFF0B0B0B),
    surfaceElevated = Color(0xFF161616),
    border = Color(0xFFFFFFFF),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFFE5E7EB),
    deckA = Color(0xFF33F3FF),
    deckADim = Color(0xFF003B42),
    deckB = Color(0xFFFFD600),
    deckBDim = Color(0xFF423600),
    cueRed = Color(0xFFFF2E55),
    playGreen = Color(0xFF00FF66),
    fxPurple = Color(0xFFE879F9),
    warningAmber = Color(0xFFFFEA00),
    isHighContrast = true
)
