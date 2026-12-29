package ru.aequicor.uikit.tokens

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontSynthesis
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp

@Immutable
data class AuroraTypography(
    val display: TextStyle,
    val titleLarge: TextStyle,
    val titleMedium: TextStyle,
    val titleSmall: TextStyle,
    val bodyLarge: TextStyle,
    val body: TextStyle,
    val bodySmall: TextStyle,
    val label: TextStyle,
    val caption: TextStyle,
    val code: TextStyle,
    val detail: TextStyle = body,
    val fieldText: TextStyle = body,
    val fieldLabel: TextStyle = label,
    val fieldHeading: TextStyle = titleMedium,
    val fieldNumber: TextStyle = code,
    val shortcutSymbols: FontFamily? = null,
) {
    companion object {
        /** Use the larger reading scale without changing menu and shortcut metrics. */
        internal fun browser(golos: FontFamily, mono: FontFamily, symbols: FontFamily): AuroraTypography {
            val base = heartbeat(golos, touch = false)
            val reading = base.body.copy(fontSize = 16.sp, lineHeight = 24.sp)
            return base.copy(
                body = reading,
                bodyLarge = reading,
                detail = reading,
                bodySmall = base.label,
                titleMedium = base.titleMedium.copy(fontSize = 16.sp, lineHeight = 22.sp),
                // Skia's generic monospace family may resolve to a proportional font on the web.
                code = base.code.copy(fontFamily = mono, fontSize = 14.sp, lineHeight = 22.sp),
                // Golos lacks ⇧ and ⌘. Avoid selecting their fallback by font download order.
                shortcutSymbols = symbols,
            )
        }

        /** Heartbeat HbTypeScales and HbTypography, independent of window width. */
        fun heartbeat(golos: FontFamily, touch: Boolean): AuroraTypography {
            fun style(size: Int, line: Int, family: FontFamily = golos) = TextStyle(
                fontFamily = family,
                fontWeight = FontWeight.Normal,
                fontSynthesis = FontSynthesis.None,
                fontSize = size.sp,
                lineHeight = line.sp,
                letterSpacing = 0.sp,
                lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
                shadow = Shadow.None,
            )

            val readingBody = if (touch) style(16, 24) else style(15, 22)
            val uiLabel = style(14, 20)
            val metadata = if (touch) style(13, 18) else style(12, 16)
            return AuroraTypography(
                display = style(22, 28),
                titleLarge = style(18, 24),
                titleMedium = style(15, if (touch) 22 else 20),
                titleSmall = uiLabel,
                bodyLarge = readingBody,
                body = readingBody,
                detail = if (touch) readingBody else uiLabel,
                bodySmall = if (touch) uiLabel else style(13, 18),
                label = uiLabel,
                caption = metadata.copy(fontFeatureSettings = "tnum"),
                code = style(13, 20, FontFamily.Monospace),
            )
        }
    }
}
