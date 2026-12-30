package ru.aequicor.uikit.tokens

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.PlatformTextStyle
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
    val buttonLabel: TextStyle = label,
) {
    companion object {
        internal fun browser(
            inter: FontFamily,
            mono: FontFamily,
            platformStyle: PlatformTextStyle? = null,
        ): AuroraTypography {
            val base = heartbeat(inter, touch = false, platformStyle = platformStyle).body
            fun style(size: Int, line: Int, weight: FontWeight = FontWeight.Normal) =
                base.copy(fontSize = size.sp, lineHeight = line.sp, fontWeight = weight)

            val uiBody = style(16, 24)
            val label = style(14, 20, FontWeight.Medium)
            // With these font metrics, centering all extra leading puts headings
            // and code 1–2 device pixels below the browser baseline.
            val raisedBaseline = LineHeightStyle(LineHeightStyle.Alignment(.25f), LineHeightStyle.Trim.None)
            return AuroraTypography(
                display = style(24, 32, FontWeight.SemiBold),
                titleLarge = style(22, 28, FontWeight.SemiBold).copy(lineHeightStyle = raisedBaseline),
                titleMedium = style(18, 24, FontWeight.SemiBold),
                titleSmall = style(15, 20, FontWeight.Medium).copy(lineHeightStyle = raisedBaseline),
                bodyLarge = style(19, 30),
                body = uiBody,
                detail = uiBody,
                bodySmall = style(14, 20),
                label = label,
                caption = style(13, 18).copy(fontFeatureSettings = "tnum"),
                code = style(16, 24, FontWeight.Medium).copy(fontFamily = mono, lineHeightStyle = raisedBaseline),
                shortcutSymbols = inter,
                buttonLabel = style(16, 22, FontWeight.Medium),
            )
        }

        /** Heartbeat HbTypeScales and HbTypography, independent of window width. */
        fun heartbeat(golos: FontFamily, touch: Boolean): AuroraTypography = heartbeat(golos, touch, null)

        internal fun heartbeat(
            golos: FontFamily,
            touch: Boolean,
            platformStyle: PlatformTextStyle?,
        ): AuroraTypography {
            fun style(size: Int, line: Int, family: FontFamily = golos) = TextStyle(
                fontFamily = family,
                fontWeight = FontWeight.Normal,
                fontSynthesis = FontSynthesis.None,
                fontSize = size.sp,
                lineHeight = line.sp,
                letterSpacing = 0.sp,
                lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
                shadow = Shadow.None,
                platformStyle = platformStyle,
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
