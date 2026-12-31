package ru.aequicor.uikit.components.selection

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.triStateToggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ru.aequicor.getPlatform
import ru.aequicor.uikit.components.AuroraText
import ru.aequicor.uikit.motion.ControlMotion
import ru.aequicor.uikit.motion.Press
import ru.aequicor.uikit.motion.smoothContentSize
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.theme.LocalAuroraPreferences
import ru.aequicor.uikit.tokens.AuroraDepth

private val BoxSize = 18.dp
private val MarkSize = 12.dp

/**
 * A controlled checkbox. The entire row is a single toggle target named by [label].
 * [indeterminate] takes priority over [checked]. Activating a mixed group requests true.
 * The owner updates its selection and derives both flags again.
 */
@Composable
fun AuroraCheckbox(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    indeterminate: Boolean = false,
    enabled: Boolean = true,
    targetSize: Dp = if (LocalAuroraPreferences.current.touchLayout ?: getPlatform().usesTouchLayout) 48.dp else 32.dp,
) {
    val colors = Aurora.colors
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val hovered by interactions.collectIsHoveredAsState()
    val state = when {
        indeterminate -> ToggleableState.Indeterminate
        checked -> ToggleableState.On
        else -> ToggleableState.Off
    }
    val animate = !LocalAuroraPreferences.current.reduceMotion
    val scale = if (animate) Press.Compact.scale(enabled && pressed) else 1f
    Row(
        modifier = modifier
            .then(if (animate) Modifier.smoothContentSize() else Modifier)
            .clip(Aurora.shapes.small)
            .heightIn(min = targetSize)
            .triStateToggleable(
                state = state,
                enabled = enabled,
                role = Role.Checkbox,
                interactionSource = interactions,
                indication = LocalIndication.current,
                onClick = { if (enabled) onCheckedChange(state != ToggleableState.On) },
            )
            .padding(vertical = Aurora.spacing.extraSmall),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Aurora.spacing.small),
    ) {
        CheckboxMark(state, enabled, hovered, pressed, Modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        })
        AuroraText(
            text = label,
            style = Aurora.typography.label,
            color = { if (enabled) colors.textPrimary else colors.textPrimary.copy(alpha = .38f) },
        )
    }
}

@Composable
private fun CheckboxMark(
    state: ToggleableState,
    enabled: Boolean,
    hovered: Boolean,
    pressed: Boolean,
    modifier: Modifier,
) {
    val colors = Aurora.colors
    val shape = Aurora.shapes.small
    val marked = state != ToggleableState.Off
    val fill = when {
        !enabled -> colors.textTertiary.copy(alpha = .64f)
        marked -> colors.primary
        else -> colors.fieldFill
    }
    val ink = if (enabled) colors.onPrimary else colors.fieldFill
    // Change only the interior. Keep the border and selection sign at full contrast.
    val emphasis = when {
        !enabled -> 0f
        pressed -> .16f
        hovered -> .08f
        else -> 0f
    }
    val foreground = if (marked) colors.onPrimary else colors.textPrimary
    val tint by ControlMotion.tint(foreground.copy(alpha = emphasis))
    Box(
        modifier.size(BoxSize).testTag("aurora-checkbox-mark").clip(shape).background(fill)
            .drawBehind { drawRect(tint) }
            .then(if (marked) Modifier else Modifier.border(AuroraDepth.hairline, colors.borderStrong, shape)),
        contentAlignment = Alignment.Center,
    ) {
        if (marked) Canvas(Modifier.size(MarkSize)) {
            // Draw both signs on the same 24-unit grid, with round stroke ends.
            val unit = size.minDimension / 24f
            fun point(x: Int, y: Int) = Offset(x * unit, y * unit)
            val start = point(5, 12)
            if (state == ToggleableState.Indeterminate) {
                drawLine(ink, start, point(19, 12), 2 * unit, StrokeCap.Round)
            } else {
                val corner = point(10, 17)
                drawLine(ink, start, corner, 2 * unit, StrokeCap.Round)
                drawLine(ink, corner, point(20, 7), 2 * unit, StrokeCap.Round)
            }
        }
    }
}
