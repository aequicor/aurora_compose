package ru.aequicor.uikit.tokens

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

@Immutable
data class AuroraColors(
    val background: Color,
    val surface: Color,
    val surfaceContainer: Color,
    val surfaceInset: Color,
    val border: Color,
    val borderStrong: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    val info: Color,
    val onSuccess: Color = Color.White,
    val navigationSelected: Color = surfaceContainer,
    val navigationHover: Color = Color.Transparent,
    val navigationSelectedHover: Color = navigationSelected,
    val chatBackdrop: Color = background,
    val menuSurface: Color = background,
    val fieldText: Color = textPrimary,
    val fieldLabel: Color = textSecondary,
    val fieldHint: Color = textSecondary,
    val fieldFill: Color = surfaceInset,
    val fieldBorder: Color = borderStrong,
    val fieldDivider: Color = border,
    val fieldAccent: Color = primary,
    val fieldChip: Color = primaryContainer,
) {
    val isDark: Boolean get() = background.luminance() < 0.5f
}
