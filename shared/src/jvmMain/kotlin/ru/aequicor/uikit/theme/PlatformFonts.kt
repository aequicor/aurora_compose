package ru.aequicor.uikit.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.FontRasterizationSettings
import androidx.compose.ui.text.FontSmoothing
import androidx.compose.ui.text.PlatformParagraphStyle
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.platform.FileFont
import androidx.compose.ui.unit.em
import java.awt.RenderingHints
import java.awt.Toolkit
import java.io.File

// Use the installed macOS system face without distributing a platform font.
@OptIn(androidx.compose.ui.InternalComposeUiApi::class)
private val systemFieldFont: FontFamily? by lazy {
    val file = File("/System/Library/Fonts/SFNS.ttf")
    if (!file.isFile) null else FontFamily(listOf(400, 500, 550, 600).map {
        FileFont(file, FontWeight(it), variationSettings = FontVariation.Settings(FontVariation.weight(it)))
    })
}

@Composable
internal actual fun platformFonts(dark: Boolean): PlatformFonts {
    val fonts = nativeFonts(systemFieldFont, desktopTextStyle)
    if (System.getProperty("os.name").startsWith("Windows")) {
        return fonts.copy(workRasterization = workTextStyle)
    }
    if (systemFieldFont == null) return fonts
    // SkParagraph doesn't apply SF's size-dependent tracking. Use the normal
    // track at 16 pt and 14 pt, in em so Retina and fractional scales agree.
    return fonts.copy(
        fieldTextSpacing = (-40f / 2048).em,
        fieldLabelSpacing = (-22f / 2048).em,
    )
}

// Keep the platform's own grid fitting (notably CoreText on macOS). Request LCD
// smoothing only when the desktop asks for it. Skia falls back to grayscale on
// surfaces without a known subpixel layout, such as transparent popup layers.
@OptIn(ExperimentalTextApi::class)
private val desktopTextStyle by lazy { desktopRasterization(subpixel = true) }
// Heartbeat snaps glyph origins in its Windows work timeline.
private val workTextStyle by lazy { desktopRasterization(subpixel = false) }

@OptIn(ExperimentalTextApi::class)
private fun desktopRasterization(subpixel: Boolean): PlatformTextStyle {
    val defaults = FontRasterizationSettings.PlatformDefault
    val hints = Toolkit.getDefaultToolkit().getDesktopProperty("awt.font.desktophints") as? Map<*, *>
    val smoothing = when (hints?.get(RenderingHints.KEY_TEXT_ANTIALIASING)) {
        RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HBGR,
        RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_VRGB, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_VBGR ->
            FontSmoothing.SubpixelAntiAlias
        else -> defaults.smoothing
    }
    return PlatformTextStyle(
        spanStyle = null,
        paragraphStyle = PlatformParagraphStyle(
            FontRasterizationSettings(
                smoothing = smoothing,
                hinting = defaults.hinting,
                subpixelPositioning = subpixel,
                autoHintingForced = defaults.autoHintingForced,
            ),
        ),
    )
}
