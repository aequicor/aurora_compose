package ru.aequicor.uikit.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.effects.hoverEffect
import ru.aequicor.uikit.i18n.controls.AuroraStrings
import ru.aequicor.uikit.motion.ControlMotion
import ru.aequicor.uikit.motion.Press
import ru.aequicor.uikit.motion.smoothContentSize
import ru.aequicor.uikit.primitives.auroraClickable
import ru.aequicor.uikit.primitives.keyboardFocusRing
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraDepth

/**
 * Explicit enabled state selects the adaptive action. The original fixed button
 * keeps its public signature and geometry. Long localized actions can wrap here.
 */
@Composable
fun AuroraButton(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    style: AuroraButtonStyle = AuroraButtonStyle.Primary,
    busy: Boolean = false,
    busyLabel: String? = null,
    destructive: Boolean = false,
    minHeight: Dp = 36.dp,
    shape: Shape = Aurora.shapes.pill,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    val colors = Aurora.colors
    val interactive = enabled && !busy
    val solid = destructive || style == AuroraButtonStyle.Primary
    val background = when {
        !enabled && style != AuroraButtonStyle.Ghost -> colors.surfaceInset
        destructive -> colors.danger
        solid -> colors.primary
        style == AuroraButtonStyle.Secondary -> colors.surfaceContainer
        else -> Color.Transparent
    }
    val ink = when {
        !enabled -> colors.textTertiary
        destructive -> if (colors.danger.luminance() > .179f) Color.Black else Color.White
        solid -> colors.onPrimary
        else -> colors.textPrimary
    }
    val over = when {
        !interactive -> background
        solid -> ink.copy(alpha = .08f).compositeOver(background)
        else -> colors.navigationHover
    }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale = Press.Standard.scale(interactive && pressed)
    val showProgress = ControlMotion.busyVisible(busy)
    val announcement = busyLabel ?: AuroraStrings.ButtonBusy.text
    val edge = if (!destructive && style == AuroraButtonStyle.Secondary)
        Modifier.border(AuroraDepth.hairline, colors.border, shape) else Modifier

    Box(
        modifier.graphicsLayer { scaleX = scale; scaleY = scale }
            .keyboardFocusRing(shape)
            .hoverEffect(shape, interactionSource, background, over)
            .then(edge)
            .auroraClickable(shape, interactionSource, interactive, Role.Button, onPrimary = solid, onClick = onClick)
            .semantics { if (busy) stateDescription = announcement }
            .heightIn(min = minHeight)
            .smoothContentSize(),
        contentAlignment = Alignment.Center,
    ) {
        // Both states measure exactly the same label. No sibling moves when work starts.
        AuroraText(
            text, Modifier.padding(horizontal = Aurora.spacing.extraLarge, vertical = Aurora.spacing.extraSmall),
            style = Aurora.typography.buttonLabel, color = { ink },
        )
        if (showProgress) {
            val angle = ControlMotion.rotation()
            Canvas(Modifier.align(Alignment.CenterStart).padding(start = Aurora.spacing.small).size(12.dp)) {
                drawArc(ink, angle.value, 270f, false, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
            }
        }
    }
}
