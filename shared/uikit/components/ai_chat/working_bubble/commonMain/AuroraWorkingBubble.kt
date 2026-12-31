package ru.aequicor.uikit.components.ai_chat

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.*
import ru.aequicor.getPlatform
import ru.aequicor.uikit.motion.workingBubbleMotion
import ru.aequicor.uikit.primitives.auroraClickable
import ru.aequicor.uikit.primitives.rememberFocusVisibility
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.i18n.ai_chat.AuroraStrings as S

internal val workingBubbleWidth get() = if (getPlatform().usesTouchLayout) 48.dp else 40.dp
internal val workingBubbleHeight get() = if (getPlatform().usesTouchLayout) 48.dp else 32.dp

/** A fixed hit target keeps the pointer inside as the pill contracts into a circle. */
@Composable
fun AuroraWorkingBubble(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String = S.ChatToTail.text,
    showArrow: Boolean = false,
    enabled: Boolean = true,
) {
    val interactions = remember { MutableInteractionSource() }
    val hovered by interactions.collectIsHoveredAsState()
    val focus = rememberFocusVisibility()
    val motion = workingBubbleMotion(showArrow, hovered || focus.visible)
    val shape = Aurora.shapes.pill
    val colors = Aurora.colors
    val face = colors.surfaceContainer
    val ink = lerp(colors.textPrimary, colors.textSecondary, .5f)
    val shadow = Shadow(
        radius = 4.dp, color = Color.Black.copy(alpha = if (colors.isDark) .25f else .08f),
        offset = DpOffset(0.dp, 1.dp),
    )
    Box(
        modifier.size(workingBubbleWidth, workingBubbleHeight)
            .semantics { contentDescription = label }
            .pointerHoverIcon(if (enabled) PointerIcon.Hand else PointerIcon.Default)
            .then(focus.observer)
            .auroraClickable(shape, interactions, enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            Modifier.layout { measurable, constraints ->
                val width = constraints.constrainWidth((40.dp - 8.dp * motion.arrow).roundToPx())
                val height = constraints.constrainHeight(32.dp.roundToPx())
                val body = measurable.measure(Constraints.fixed(width, height))
                layout(width, height) { body.place(0, 0) }
            }.dropShadow(shape, shadow).background(face, shape)
                .border(1.dp, ink.copy(alpha = .15f), shape),
        ) {
            val arrow = motion.arrow
            val opacity = if (enabled) 1f else .45f
            if (arrow < 1f) repeat(3) { i ->
                val x = (i - 1) * 8.dp.toPx() * (1f - arrow)
                val y = -2.dp.toPx() * motion.lift(i)
                drawCircle(ink, 2.dp.toPx(), center + Offset(x, y), alpha = .7f * (1f - arrow) * opacity)
            }
            if (arrow > 0f) {
                val length = 6.dp.toPx()
                val tip = center + Offset(0f, length)
                val stroke = 1.5.dp.toPx()
                val color = ink.copy(alpha = arrow * opacity)
                drawLine(color, center - Offset(0f, length), tip, stroke, StrokeCap.Round)
                drawLine(color, center - Offset(length, 0f), tip, stroke, StrokeCap.Round)
                drawLine(color, center + Offset(length, 0f), tip, stroke, StrokeCap.Round)
            }
        }
    }
}
