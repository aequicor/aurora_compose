package ru.aequicor.uikit.tokens

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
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
    val chatOutgoing: Color = primaryContainer,
    val chatInk: Color = textPrimary,
    val chatMetadata: Color = textTertiary,
    val chatBadge: Color = primaryContainer,
    val chatStep: Color = success,
    val chatTool: Color = textSecondary,
    val chatTimeline: Color = border,
    val chatWorkSurface: Color = surfaceInset,
    val chatComposer: Color = surface,
    val chatSend: Color = primary,
    val chatAttach: Color = primaryContainer,
    val chatAttachInk: Color = onPrimaryContainer,
    val brandGreen: Color = success,
    val brandLapis: Color = info,
    val brandViolet: Color = primary,
    val chatDivider: Color = border,
    val chatToolMarker: Color = success,
    val diffAdded: Color = success,
    val diffRemoved: Color = danger,
    val diffAddedSurface: Color = surfaceInset,
    val diffRemovedSurface: Color = surfaceInset,
    val chatWorkHover: Color = border,
    val chatActionTint: Color = chatToolMarker,
    val chatLink: Color = brandViolet,
    val chatQuoteUser: Color = navigationSelected,
    val chatQuoteUserHover: Color = navigationSelectedHover,
    val chatQuoteReply: Color = surfaceInset,
    val chatQuoteReplyHover: Color = border,
    val chatQuoteUserAccent: Color = primary,
    val chatQuoteReplyAccent: Color = brandViolet,
    val chatQuoteUserFocus: Color = primaryContainer,
    val chatQuoteReplyFocus: Color = borderStrong,
    val chatFileHover: Color = surfaceInset,
    val chatPickerCurrent: Color = navigationSelected,
    val chatPickerHover: Color = navigationHover,
    val chatPickerLine: Color = border,
    val chatPickerTrack: Color = borderStrong,
    val chatHeaderShadow: Color = chatInk.copy(alpha = .08f),
    val chatHeaderContact: Color = chatHeaderShadow.copy(alpha = .04f),
    val chatReplyAccent: Color = info,
    val chatReplyText: Color = textPrimary,
    val chatSourceHighlight: Color = chatQuoteReplyFocus,
) {
    val isDark: Boolean get() = background.luminance() < 0.5f

    /** Stronger than the row tint, including in the monochrome palette. */
    val diffAddedHighlight: Color get() = if (isDark) Color(0xFF215334) else Color(0xFFACEEBB)
    val diffRemovedHighlight: Color get() = if (isDark) Color(0xFF722D2C) else Color(0xFFFFCECB)
}

/** Keep the palette's error ink wherever it is readable. Tinted menu surfaces
 * can require a darker red in light mode or a lighter one in dark mode. */
@AuroraInternalApi
fun AuroraColors.dangerOn(surface: Color): Color {
    val backdrop = surface.compositeOver(background).luminance() + .05f
    fun contrast(color: Color): Float {
        val ink = color.luminance() + .05f
        return maxOf(ink, backdrop) / minOf(ink, backdrop)
    }
    if (contrast(danger) >= 4.5f) return danger
    val target = if (contrast(Color.White) > contrast(Color.Black)) Color.White else Color.Black
    // Skia can round the translucent hover fill one channel step differently
    // from compositeOver. Allow for that rounding only when correcting the ink.
    var low = 0
    var high = 255
    fun blend(amount: Int) = target.copy(alpha = amount / 255f).compositeOver(danger)
    while (low + 1 < high) {
        val mid = (low + high) / 2
        if (contrast(blend(mid)) >= 4.6f) high = mid else low = mid
    }
    return blend(high)
}


/** The gallery and the theme exporter enumerate the same public color roles. */
@AuroraInternalApi
fun AuroraColors.roles() = linkedMapOf(
    "brandGreen" to brandGreen,
    "brandLapis" to brandLapis,
    "brandViolet" to brandViolet,
    "background" to background,
    "surface" to surface,
    "surfaceContainer" to surfaceContainer,
    "surfaceInset" to surfaceInset,
    "border" to border,
    "borderStrong" to borderStrong,
    "textPrimary" to textPrimary,
    "textSecondary" to textSecondary,
    "textTertiary" to textTertiary,
    "primary" to primary,
    "onPrimary" to onPrimary,
    "primaryContainer" to primaryContainer,
    "onPrimaryContainer" to onPrimaryContainer,
    "success" to success,
    "warning" to warning,
    "danger" to danger,
    "info" to info,
    "onSuccess" to onSuccess,
    "navigationSelected" to navigationSelected,
    "navigationHover" to navigationHover,
    "navigationSelectedHover" to navigationSelectedHover,
    "chatBackdrop" to chatBackdrop,
    "menuSurface" to menuSurface,
    "fieldText" to fieldText,
    "fieldLabel" to fieldLabel,
    "fieldHint" to fieldHint,
    "fieldFill" to fieldFill,
    "fieldBorder" to fieldBorder,
    "fieldDivider" to fieldDivider,
    "fieldAccent" to fieldAccent,
    "fieldChip" to fieldChip,
    "chatOutgoing" to chatOutgoing,
    "chatInk" to chatInk,
    "chatMetadata" to chatMetadata,
    "chatBadge" to chatBadge,
    "chatStep" to chatStep,
    "chatTool" to chatTool,
    "chatTimeline" to chatTimeline,
    "chatWorkSurface" to chatWorkSurface,
    "chatComposer" to chatComposer,
    "chatSend" to chatSend,
    "chatAttach" to chatAttach,
    "chatAttachInk" to chatAttachInk,
    "chatDivider" to chatDivider,
    "chatToolMarker" to chatToolMarker,
    "diffAdded" to diffAdded,
    "diffRemoved" to diffRemoved,
    "diffAddedSurface" to diffAddedSurface,
    "diffRemovedSurface" to diffRemovedSurface,
    "chatWorkHover" to chatWorkHover,
    "chatActionTint" to chatActionTint,
    "chatLink" to chatLink,
    "chatQuoteUser" to chatQuoteUser,
    "chatQuoteUserHover" to chatQuoteUserHover,
    "chatQuoteReply" to chatQuoteReply,
    "chatQuoteReplyHover" to chatQuoteReplyHover,
    "chatQuoteUserAccent" to chatQuoteUserAccent,
    "chatQuoteReplyAccent" to chatQuoteReplyAccent,
    "chatQuoteUserFocus" to chatQuoteUserFocus,
    "chatQuoteReplyFocus" to chatQuoteReplyFocus,
    "chatFileHover" to chatFileHover,
    "chatPickerCurrent" to chatPickerCurrent,
    "chatPickerHover" to chatPickerHover,
    "chatPickerLine" to chatPickerLine,
    "chatPickerTrack" to chatPickerTrack,
    "chatHeaderShadow" to chatHeaderShadow,
    "chatHeaderContact" to chatHeaderContact,
    "chatReplyAccent" to chatReplyAccent,
    "chatReplyText" to chatReplyText,
    "chatSourceHighlight" to chatSourceHighlight,
)
