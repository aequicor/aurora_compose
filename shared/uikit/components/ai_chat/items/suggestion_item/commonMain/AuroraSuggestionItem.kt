package ru.aequicor.uikit.components.ai_chat.items

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.TextUnitType
import ru.aequicor.getPlatform
import ru.aequicor.uikit.effects.hoverEffect
import ru.aequicor.uikit.motion.promptResize
import ru.aequicor.uikit.motion.surfacePress
import ru.aequicor.uikit.primitives.auroraClickable
import ru.aequicor.uikit.theme.Aurora
import androidx.compose.material3.Icon
import androidx.compose.ui.graphics.Color
import ru.aequicor.uikit.chat.ChatIcons
import ru.aequicor.uikit.chat.CompletionAction
import ru.aequicor.uikit.chat.CompletionItem
import ru.aequicor.uikit.icons.AuroraIcons

/** The owning editor decides whether to insert text, attach a file or run a command. */
@Composable
fun AuroraSuggestionItem(
    item: CompletionItem,
    onChoose: (CompletionItem) -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
) {
    val colors = Aurora.colors
    val space = Aurora.spacing
    val shape = Aurora.shapes.small
    val source = remember { MutableInteractionSource() }
    val background = if (selected) colors.navigationSelected else Color.Transparent
    val hover = if (selected) colors.navigationSelectedHover else colors.navigationHover
    val press = if (Aurora.motion.fast.inWholeMilliseconds > 0) Modifier.surfacePress(source) else Modifier
    val lineHeight = Aurora.typography.label.lineHeight
    val iconHeight = with(LocalDensity.current) { if (lineHeight.type == TextUnitType.Sp) lineHeight.toDp() else 18.dp }
    Box(
        modifier.fillMaxWidth().promptResize().testTag("suggestion-${item.id}")
            .semantics { this.selected = selected }
            .then(press)
            .hoverEffect(shape, source, background, hover)
            .auroraClickable(shape, source) { onChoose(item) }
            .then(if (getPlatform().usesTouchLayout) Modifier.heightIn(min = 48.dp) else Modifier)
            .padding(space.small),
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(space.small)) {
            val icon = when (item.action) {
                is CompletionAction.Attach -> ChatIcons.Attach
                is CompletionAction.Link -> AuroraIcons.Link
                is CompletionAction.Insert -> AuroraIcons.Type
                is CompletionAction.Custom -> AuroraIcons.Sparkles
            }
            Box(Modifier.heightIn(min = iconHeight), contentAlignment = Alignment.Center) {
                Icon(icon, null, Modifier.size(18.dp), tint = colors.primary)
            }
            Column(Modifier.weight(1f)) {
                Text(item.title, color = colors.textPrimary, style = Aurora.typography.label)
                item.detail?.let { Text(it, style = Aurora.typography.caption, color = colors.textSecondary) }
            }
        }
    }
}
