package ru.aequicor.uikit.components.ai_chat.items

import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.dp
import ru.aequicor.getPlatform
import ru.aequicor.uikit.effects.hoverEffect
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.motion.promptResize
import ru.aequicor.uikit.motion.surfacePress
import ru.aequicor.uikit.primitives.auroraSelectable
import ru.aequicor.uikit.theme.Aurora

/** The caller owns selection and decides whether to change it on activation. */
@Composable
fun AuroraRequestOption(
    label: String,
    selected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
    multiple: Boolean = false,
    enabled: Boolean = true,
) {
    val colors = Aurora.colors
    val shape = Aurora.shapes.small
    val space = Aurora.spacing
    val source = remember { MutableInteractionSource() }
    val background = if (selected) colors.primaryContainer else colors.surfaceInset
    val hover = if (enabled) colors.primary.copy(alpha = .08f).compositeOver(background) else background
    val ink = when {
        selected -> colors.onPrimaryContainer
        enabled -> colors.textPrimary
        else -> colors.textSecondary
    }
    val press = if (enabled && Aurora.motion.fast.inWholeMilliseconds > 0) Modifier.surfacePress(source) else Modifier
    val lineHeight = Aurora.typography.label.lineHeight
    val markHeight = with(LocalDensity.current) { if (lineHeight.type == TextUnitType.Sp) lineHeight.toDp() else 16.dp }
    Box(
        modifier.promptResize().then(press)
            .hoverEffect(shape, source, background, hover)
            .semantics { if (multiple) toggleableState = ToggleableState(selected) }
            .auroraSelectable(
                selected = selected,
                shape = shape,
                interactionSource = source,
                enabled = enabled,
                role = if (multiple) Role.Checkbox else Role.RadioButton,
                onClick = onSelect,
            )
            .heightIn(min = if (getPlatform().usesTouchLayout) 48.dp else 36.dp)
            .padding(space.small),
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(space.extraSmall)) {
            Box(Modifier.heightIn(min = markHeight), contentAlignment = Alignment.Center) {
                Box(
                    Modifier.size(16.dp).border(1.dp, colors.borderStrong, if (multiple) shape else CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (selected) Icon(AuroraIcons.Check, null, Modifier.size(12.dp), tint = ink)
                }
            }
            Text(label, color = ink, style = Aurora.typography.label)
        }
    }
}
