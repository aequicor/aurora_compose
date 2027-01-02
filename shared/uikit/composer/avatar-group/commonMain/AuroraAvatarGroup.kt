package ru.aequicor.uikit.composer

import androidx.compose.foundation.background
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import ru.aequicor.uikit.components.*
import ru.aequicor.uikit.i18n.controls.AuroraStrings as S
import ru.aequicor.uikit.motion.ControlMotion
import ru.aequicor.uikit.motion.smoothContentSize
import ru.aequicor.uikit.primitives.auroraClickable
import ru.aequicor.uikit.primitives.keyboardFocusRing
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.theme.LocalAuroraPreferences

/** A compact roster. Wider names remain available to touch users in the expanded list. */
@Composable
fun AuroraAvatarGroup(
    label: String,
    names: List<String>,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    limit: Int = 3,
) {
    require(limit > 0)
    if (names.isEmpty()) return
    val colors = Aurora.colors
    val group = remember { MutableInteractionSource() }
    val hovered by group.collectIsHoveredAsState()
    val spacing by ControlMotion.thumb(if (hovered) 0.dp else (-10).dp)
    val space = Aurora.spacing
    val resize = if (LocalAuroraPreferences.current.reduceMotion) Modifier else Modifier.smoothContentSize()
    Column(modifier.hoverable(group).then(resize).semantics { contentDescription = label }) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(spacing),
            verticalArrangement = Arrangement.spacedBy(space.extraSmall)) {
            names.take(limit).forEach { name ->
                val source = remember { MutableInteractionSource() }
                val active by source.collectIsHoveredAsState()
                val lift by ControlMotion.thumb(if (active) (-4).dp else 0.dp)
                AuroraTooltip(name, Modifier.zIndex(if (active) 1f else 0f).hoverable(source)
                    .graphicsLayer { translationY = lift.toPx() }) {
                    Box(Modifier.background(colors.background, CircleShape).padding(2.dp)) {
                        AuroraAvatar(name)
                    }
                }
            }
            if (names.size > limit) {
                val action = if (expanded) S.Collapse.text else S.Expand.text
                val hidden = names.size - limit
                Box(Modifier.sizeIn(minWidth = 44.dp, minHeight = 44.dp)
                    .background(colors.background, CircleShape).padding(2.dp)
                    .background(colors.surfaceInset, CircleShape)
                    .semantics { contentDescription = "$action · $label ($hidden)" }
                    .keyboardFocusRing(CircleShape).auroraClickable(CircleShape) { onExpandedChange(!expanded) }
                    .padding(horizontal = space.small), contentAlignment = Alignment.Center) {
                    AuroraText(if (expanded) "−" else "+$hidden", style = Aurora.typography.label)
                }
            }
        }
        ControlMotion.Details(expanded && names.size > limit) {
            Column(Modifier.padding(top = space.small), verticalArrangement = Arrangement.spacedBy(space.small)) {
                names.forEach { name ->
                    Row(verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(space.small)) {
                        AuroraAvatar(name, Modifier.clearAndSetSemantics {}, size = 28.dp)
                        AuroraText(name, style = Aurora.typography.bodySmall)
                    }
                }
            }
        }
    }
}
