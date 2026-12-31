package ru.aequicor.uikit.components.selection

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import ru.aequicor.uikit.components.AuroraText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import ru.aequicor.getPlatform
import ru.aequicor.uikit.motion.ControlMotion
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.theme.LocalAuroraPreferences

private val TrackWidth = 36.dp
private val TrackHeight = 20.dp
private val ThumbSize = 16.dp
private val ThumbInset = 2.dp
private val ThumbTravel = TrackWidth - ThumbSize - ThumbInset * 2

/** A controlled, immediate setting. Supply a semantic name on [modifier] if [label] is empty. */
@Composable
fun AuroraSwitch(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    targetSize: Dp = if (LocalAuroraPreferences.current.touchLayout ?: getPlatform().usesTouchLayout) 48.dp else 32.dp,
) {
    val colors = Aurora.colors
    val source = remember { MutableInteractionSource() }
    val hovered by source.collectIsHoveredAsState()
    val pressed by source.collectIsPressedAsState()
    val base = when {
        !enabled -> colors.textTertiary.copy(alpha = .38f).compositeOver(colors.surface)
        checked -> colors.primary
        else -> colors.borderStrong
    }
    val overlay = if (checked) colors.onPrimary else colors.textPrimary
    val target = when {
        enabled && pressed -> overlay.copy(alpha = .16f).compositeOver(base)
        enabled && hovered -> overlay.copy(alpha = .08f).compositeOver(base)
        else -> base
    }
    val track by ControlMotion.tint(target)
    val offset by ControlMotion.thumb(if (checked) ThumbTravel else 0.dp)
    Row(
        modifier.widthIn(min = targetSize).heightIn(min = targetSize)
            .toggleable(checked, source, LocalIndication.current, enabled, Role.Switch, onCheckedChange)
            .padding(vertical = Aurora.spacing.extraSmall),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Aurora.spacing.small),
    ) {
        Box(
            Modifier.size(TrackWidth, TrackHeight).testTag("aurora-switch-track")
                .clip(CircleShape).drawBehind { drawRect(track) }.padding(horizontal = ThumbInset),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(Modifier.offset { IntOffset(offset.roundToPx(), 0) }.size(ThumbSize).testTag("aurora-switch-thumb")
                .clip(CircleShape).background(colors.surface))
        }
        if (label.isNotEmpty()) {
            AuroraText(label, style = Aurora.typography.label.copy(
                color = if (enabled) colors.textPrimary else colors.textTertiary,
            ))
        } else Spacer(Modifier.width(0.dp))
    }
}
