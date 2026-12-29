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
) {
    companion object {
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
