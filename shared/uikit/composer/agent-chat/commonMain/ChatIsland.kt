package ru.aequicor.uikit.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.theme.AuroraPalette
import ru.aequicor.uikit.tokens.AuroraDepth
import ru.aequicor.uikit.components.ai_chat.promptBackdropBlur

/**
 * Keep the shadows outside the visible face. On a translucent panel differences between
 * Skia's shadow and content layers can show through as bands around the text.
 */
@Composable
internal fun Modifier.chatIsland(
    shape: Shape,
    face: Color = Aurora.colors.chatComposer,
    rim: Color = Color.Unspecified,
    raised: Boolean = false,
    glass: Boolean = false,
): Modifier {
    val translucent = glass && Aurora.palette != AuroraPalette.Monochrome
    val dark = Aurora.colors.isDark
    val ambient = Shadow(
        radius = if (raised) 14.dp else 7.dp,
        spread = if (raised) (-3).dp else (-1).dp,
        color = Color.Black.copy(alpha = if (dark) .32f else .16f),
        offset = DpOffset(0.dp, if (raised) 5.dp else 2.dp),
    )
    val contact = Shadow(
        radius = if (raised) 4.dp else 2.dp,
        color = Color.Black.copy(alpha = if (dark) .22f else .10f),
        offset = DpOffset(0.dp, 1.dp),
    )
    val surface = dropShadow(shape, ambient).dropShadow(shape, contact)
        .clip(shape)
        .then(if (translucent) Modifier.promptBackdropBlur() else Modifier)
        .background(face.copy(alpha = if (translucent) .72f else 1f))
        // Hit-test the full face, including the gutters between buttons. Never activate a
        // partially hidden message underneath a floating control.
        .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent() } }
    return if (rim == Color.Unspecified) surface else surface.border(AuroraDepth.hairline, rim, shape)
}
