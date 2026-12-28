package ru.aequicor.uikit.tokens

import androidx.compose.ui.graphics.Color

/** Heartbeat-v2 Desktop chat (HbAuroraColors and design/design-system.md). */
fun auroraLightColors(): AuroraColors = AuroraColors(
    background = Color.White,
    surface = Color(0xFFFEFDFC),
    surfaceContainer = Color.White,
    surfaceInset = Color(0xFFF4F3F2),
    border = Color(0xFFDFE2D8),
    borderStrong = Color(0xFFCDD7CC),
    textPrimary = Color(0xFF20232A),
    textSecondary = Color(0xFF555D68),
    textTertiary = Color(0xFF656D78),
    primary = Color(0xFF3F1D62),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE5D9F5),
    onPrimaryContainer = Color(0xFF3F1D62),
    success = Color(0xFF285F3D),
    warning = Color(0xFF805500),
    danger = Color(0xFFB42318),
    info = Color(0xFF245EA4),
    navigationSelected = Color(0xFFF2EFF5),
    navigationHover = Color(0xFFF7F6F9),
    navigationSelectedHover = Color(0xFFE9E4EF),
    chatBackdrop = Color(0xFFEDF1EB),
    menuSurface = Color(0xFFFEFDFC),
)

/** Dark adaptation using Heartbeat-v2 HbColorPalettes.Dark and HbReferenceColors. */
fun auroraDarkColors(): AuroraColors = AuroraColors(
    background = Color(0xFF202022),
    surface = Color(0xFF242426),
    surfaceContainer = Color(0xFF303034),
    surfaceInset = Color(0xFF28282B),
    border = Color(0xFF424246),
    borderStrong = Color(0xFF87818F),
    textPrimary = Color(0xFFEEEEF0),
    textSecondary = Color(0xFFB8B4C0),
    textTertiary = Color(0xFFB8B4C0),
    primary = Color(0xFFDCD4E8),
    onPrimary = Color(0xFF29252F),
    primaryContainer = Color(0xFF3B3547),
    onPrimaryContainer = Color(0xFFC5B8DC),
    success = Color(0xFF9AD9B1),
    onSuccess = Color(0xFF223B2C),
    warning = Color(0xFFF5D18A),
    danger = Color(0xFFFFB4AB),
    info = Color(0xFFB0CFFF),
    navigationSelected = Color(0xFF3B3547),
    navigationHover = Color(0xFF28282B),
    navigationSelectedHover = Color(0xFF45404B),
    chatBackdrop = Color(0xFF223B2C),
    menuSurface = Color(0xFF303034),
)
