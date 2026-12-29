package ru.aequicor.uikit.theme

import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.FontHinting
import androidx.compose.ui.text.FontRasterizationSettings
import androidx.compose.ui.text.FontSmoothing
import androidx.compose.ui.text.PlatformParagraphStyle
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontFamily

internal actual val systemFieldFont: FontFamily? = null

// Preserve fractional advances in Skia. Grid fitting rounds the gaps between
// adjacent glyphs unevenly, especially on displays with one pixel per dp.
@OptIn(ExperimentalTextApi::class)
internal actual val webTextStyle: PlatformTextStyle? = PlatformTextStyle(
    spanStyle = null,
    paragraphStyle = PlatformParagraphStyle(
        FontRasterizationSettings(
            smoothing = FontSmoothing.AntiAlias,
            hinting = FontHinting.None,
            subpixelPositioning = true,
            autoHintingForced = false,
        ),
    ),
)
