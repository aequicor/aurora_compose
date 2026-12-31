package ru.aequicor.uikit.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.isSpecified
import ru.aequicor.uikit.tokens.AuroraColors
import ru.aequicor.uikit.tokens.AuroraMotion
import ru.aequicor.uikit.tokens.AuroraTypography
import kotlin.time.Duration

/** Preferences that apply to each nested theme without multiplying scale on every nesting level. */
@Immutable
data class AuroraPreferences(
    val textScale: Float = 1f,
    val highContrast: Boolean = false,
    val reduceMotion: Boolean = false,
    val touchLayout: Boolean? = null,
    val contentFont: FontFamily? = null,
    val codeFont: FontFamily? = null,
    val platformTextStyle: PlatformTextStyle? = null,
) {
    init { require(textScale.isFinite() && textScale > 0f) }
}

val LocalAuroraPreferences = staticCompositionLocalOf { AuroraPreferences() }

internal fun AuroraPreferences.resolve(motion: AuroraMotion): AuroraMotion {
    if (!reduceMotion) return motion
    return motion.copy(
        fast = Duration.ZERO, normal = Duration.ZERO, slow = Duration.ZERO, emphasized = Duration.ZERO,
    )
}

internal fun AuroraPreferences.resolve(colors: AuroraColors): AuroraColors {
    if (!highContrast) return colors
    val ink = if (colors.isDark) Color.White else Color.Black
    val paper = if (colors.isDark) Color.Black else Color.White
    return colors.copy(
        background = paper, surface = paper, surfaceContainer = paper,
        textPrimary = ink, textSecondary = ink, textTertiary = ink,
        border = ink, borderStrong = ink, fieldBorder = ink, fieldText = ink, fieldLabel = ink,
        fieldHint = ink, chatInk = ink, chatTool = ink, chatMetadata = ink, chatTimeline = ink,
        chatReplyText = ink, chatToolMarker = ink, chatStep = ink, chatComposer = paper,
        menuSurface = paper, onPrimary = paper, primary = ink, chatSend = ink,
    )
}

internal fun AuroraPreferences.resolve(type: AuroraTypography): AuroraTypography {
    if (textScale == 1f && codeFont == null && platformTextStyle == null) return type
    fun TextStyle.adapt(code: Boolean = false) = copy(
        fontSize = if (fontSize.isSpecified) fontSize * textScale else fontSize,
        lineHeight = if (lineHeight.isSpecified) lineHeight * textScale else lineHeight,
        fontFamily = if (code) codeFont ?: fontFamily else fontFamily,
        platformStyle = platformTextStyle ?: platformStyle,
    )
    return type.copy(
        display = type.display.adapt(), titleLarge = type.titleLarge.adapt(), titleMedium = type.titleMedium.adapt(),
        titleSmall = type.titleSmall.adapt(), bodyLarge = type.bodyLarge.adapt(), body = type.body.adapt(),
        bodySmall = type.bodySmall.adapt(), label = type.label.adapt(), caption = type.caption.adapt(),
        code = type.code.adapt(code = true), detail = type.detail.adapt(), fieldText = type.fieldText.adapt(),
        fieldLabel = type.fieldLabel.adapt(), fieldHeading = type.fieldHeading.adapt(),
        fieldNumber = type.fieldNumber.adapt(code = true), buttonLabel = type.buttonLabel.adapt(),
    )
}
