package ru.aequicor.uikit.components.ai_chat.items

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.unit.dp
import ru.aequicor.getPlatform
import ru.aequicor.uikit.components.ai_chat.MessageAction
import ru.aequicor.uikit.components.ai_chat.referenceIcon
import ru.aequicor.uikit.effects.hoverEffect
import ru.aequicor.uikit.primitives.auroraClickable
import ru.aequicor.uikit.primitives.rememberFocusVisibility
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.dangerOn

@Composable
fun AuroraMessageActionItem(
    action: MessageAction,
    modifier: Modifier = Modifier,
    message: Boolean = true,
    keyboardActive: Boolean = false,
    surface: Color = Aurora.colors.chatBadge,
    onChoose: () -> Unit = action.choose,
) {
    // A standalone desktop row is transparent. Only the menu knows its actual panel fill.
    val base = if (message && !getPlatform().usesTouchLayout) Aurora.colors.surfaceContainer else surface
    MessageActionRow(action, modifier, message, keyboardActive, base, allowHover = true, onChoose = onChoose)
}

@Composable
internal fun MessageActionRow(
    action: MessageAction,
    modifier: Modifier,
    message: Boolean,
    keyboardActive: Boolean,
    surface: Color,
    allowHover: Boolean,
    onChoose: () -> Unit,
) {
    val touch = getPlatform().usesTouchLayout
    val desktopMessage = message && !touch
    val colors = Aurora.colors
    val type = Aurora.typography.label
    val base = modifier.fillMaxWidth()
    val source = remember { MutableInteractionSource() }
    val hover by source.collectIsHoveredAsState()
    val keyboard = rememberFocusVisibility()
    val active = (allowHover && hover) || (desktopMessage && keyboard.visible) || keyboardActive
    val tint = when {
        desktopMessage -> colors.chatActionTint.copy(alpha = 26f / 255)
        surface.alpha == 0f -> colors.navigationHover
        else -> colors.primary.copy(alpha = .065f).compositeOver(surface)
    }
    val ink = if (action.destructive) remember(colors, active, surface, tint) {
        colors.dangerOn(if (active) tint.compositeOver(surface) else surface)
    } else colors.chatInk
    val row = if (desktopMessage) {
        val shape = Aurora.shapes.small
        val background = if (active) tint else Color.Transparent
        base.heightIn(min = 32.dp).clip(shape).background(background)
            .then(keyboard.observer).auroraClickable(shape, source, onClick = onChoose)
            .padding(horizontal = Aurora.spacing.small, vertical = 6.dp)
    } else {
        val shape = Aurora.shapes.extraSmall
        val fill = if (keyboardActive) tint else surface
        base.hoverEffect(shape, source, fill, if (allowHover) tint else fill)
            .auroraClickable(shape, source, onClick = onChoose)
            .padding(horizontal = 7.dp, vertical = 6.dp).heightIn(min = if (touch) 36.dp else 20.dp)
    }
    Row(row, verticalAlignment = Alignment.CenterVertically) {
        if (action.icon != null) {
            val reference = desktopMessage && action.referenceIcon
            Icon(action.icon, null, Modifier.size(if (reference) 18.dp else 16.dp),
                tint = if (reference) colors.chatLink else ink)
            Spacer(Modifier.width(Aurora.spacing.small))
        }
        if (desktopMessage) BasicText(action.text, Modifier.weight(1f), style = type.copy(color = ink))
        else Text(action.text, Modifier.weight(1f), color = ink, style = type)
    }
}
