package ru.aequicor.uikit.components

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.effects.hoverAction
import ru.aequicor.uikit.effects.hoverEffect
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.motion.*
import ru.aequicor.uikit.primitives.GalleryText as Text
import ru.aequicor.uikit.primitives.LocalCanvasText
import ru.aequicor.uikit.primitives.auroraClickable
import ru.aequicor.uikit.primitives.auroraSelectable
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings

/** A disclosure and its selectable children. Selection is independent of expansion. */
@Composable
fun <T : Any> AnimatedCollapsingItems(
    title: String,
    icon: ImageVector,
    items: List<T>,
    itemLabel: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    selectedItem: T? = null,
    expanded: Boolean? = null,
    defaultExpanded: Boolean = false,
    onExpandedChange: (Boolean) -> Unit = {},
    rail: Boolean = false,
    showCount: Boolean = false,
    reduceMotion: Boolean = false,
    onGroupClick: (() -> Unit)? = null,
    groupSelected: Boolean = false,
    itemKey: (T) -> Any = { it },
) {
    var internalOpen by remember { mutableStateOf(defaultExpanded) }
    CollapsingBranch(
        title = title, icon = icon, items = items, itemKey = itemKey, modifier = modifier,
        expanded = expanded ?: internalOpen,
        onExpandedChange = {
            if (expanded == null) internalOpen = it
            onExpandedChange(it)
        },
        active = groupSelected || (selectedItem != null && selectedItem in items),
        rail = rail, count = if (showCount) items.size else null, reduceMotion = reduceMotion,
        onGroupClick = onGroupClick, groupSelected = groupSelected,
    ) { item, itemModifier, enabled ->
        CollapsingItem(itemLabel(item), item == selectedItem, enabled, reduceMotion, itemModifier) { onSelect(item) }
    }
}

/** The gallery can render another disclosure in the same animated slot as a leaf. */
@Composable
internal fun <T : Any> CollapsingBranch(
    title: String,
    icon: ImageVector?,
    items: List<T>,
    itemKey: (T) -> Any,
    modifier: Modifier,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    active: Boolean,
    count: Int?,
    onGroupClick: (() -> Unit)?,
    groupSelected: Boolean,
    rail: Boolean = false,
    reduceMotion: Boolean = false,
    parentOpen: Boolean = true,
    content: @Composable (T, Modifier, Boolean) -> Unit,
) {
    val enabled = parentOpen && items.isNotEmpty()
    val open = expanded && !rail && items.isNotEmpty()
    val header = remember { FocusRequester() }
    val nested = icon == null
    val separateToggle = onGroupClick != null && !rail && items.isNotEmpty()
    val colors = Aurora.colors
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val state = if (open) AuroraStrings.Expanded.text else AuroraStrings.Collapsed.text
    fun change(next: Boolean) {
        if (!enabled || open == next) return
        onExpandedChange(next)
    }
    Column(modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 36.dp)
                .navigationPress(pressed, reduceMotion)
                .hoverEffect(
                    Aurora.shapes.pill, interactions,
                    if (active) colors.navigationSelected else Color.Transparent,
                    when {
                        !enabled -> Color.Transparent
                        active -> colors.navigationSelectedHover
                        else -> colors.navigationHover
                    },
                )
                .focusRequester(header)
                .onPreviewKeyEvent {
                    if (!enabled || it.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (it.key) {
                        Key.DirectionRight -> {
                            change(true)
                            true
                        }
                        Key.DirectionLeft -> {
                            if (nested && !open) return@onPreviewKeyEvent false
                            change(false)
                            true
                        }
                        else -> false
                    }
                }
                .semantics {
                    stateDescription = state
                    if (onGroupClick != null) selected = groupSelected
                    if (rail) contentDescription = title
                    if (enabled) {
                        if (open) collapse { change(false); true } else expand { change(true); true }
                    }
                }
                .auroraClickable(Aurora.shapes.pill, interactions, enabled = enabled, role = Role.Button) {
                    if (onGroupClick != null) onGroupClick() else change(!open)
                }
                .padding(start = 12.dp, end = if (separateToggle) 4.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val ink = if (active || open) colors.primary else colors.textSecondary
            if (icon != null) Box(Modifier.size(20.dp), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = if (enabled) ink else colors.textTertiary, modifier = Modifier.size(17.dp))
            }
            Box(Modifier.weight(1f).sidebarLabel(rail, reduceMotion)
                .then(if (rail) Modifier.clearAndSetSemantics {} else Modifier)) {
                CompositionLocalProvider(LocalCanvasText provides (rail || LocalCanvasText.current)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        if (!nested) Spacer(Modifier.width(10.dp))
                        Text(title, Modifier.weight(1f), maxLines = if (nested) Int.MAX_VALUE else 1, overflow = TextOverflow.Ellipsis,
                            style = (if (nested) Aurora.typography.bodySmall else Aurora.typography.label)
                                .copy(fontWeight = FontWeight.Medium), color = ink)
                        if (count != null) {
                            Text(count.toString(), Modifier.padding(horizontal = 6.dp),
                                style = Aurora.typography.caption, color = colors.textTertiary)
                        }
                        val toggle = if (separateToggle) {
                            val action = if (open) AuroraStrings.CollapseGroup.text else AuroraStrings.ExpandGroup.text
                            Modifier.size(32.dp)
                                .semantics { contentDescription = action.replace("{title}", title) }
                                .then(if (enabled) Modifier.hoverAction(Aurora.shapes.pill) { change(!open) } else Modifier)
                        } else Modifier
                        Box(toggle, contentAlignment = Alignment.Center) {
                            Icon(AuroraIcons.ChevronRight, null, tint = ink,
                                modifier = Modifier.size(16.dp).disclosureIndicator(open, reduceMotion))
                        }
                    }
                }
            }
        }
        CollapsingGroup(open, reduceMotion) {
            val motion = this
            Column(
                Modifier.fillMaxWidth()
                    .then(if (reduceMotion) Modifier else Modifier.smoothContentSize())
                    .padding(top = 4.dp, start = if (nested) 12.dp else 20.dp)
                    .drawBehind { drawLine(colors.border, Offset.Zero, Offset(0f, size.height), 1.dp.toPx()) }
                    .padding(start = if (nested) 5.dp else 13.dp)
                    .then(if (!open) Modifier.clearAndSetSemantics {} else Modifier)
                    .onKeyEvent {
                        if (open && it.type == KeyEventType.KeyDown &&
                            (it.key == Key.DirectionLeft || it.key == Key.Escape)) {
                            header.requestFocus()
                            change(false)
                            true
                        } else false
                    },
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                items.forEachIndexed { index, item ->
                    key(itemKey(item)) {
                        content(item, motion.item(index, items.size), open && enabled)
                    }
                }
            }
        }
    }
}

@Composable
internal fun CollapsingItem(label: String, selected: Boolean, enabled: Boolean, reduced: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = Aurora.colors
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val ink = if (selected) colors.primary else colors.textSecondary
    Row(
        modifier.fillMaxWidth().heightIn(min = 32.dp)
            .navigationPress(pressed, reduced)
            .hoverEffect(Aurora.shapes.pill, source,
                if (selected) colors.navigationSelected else Color.Transparent,
                if (selected) colors.navigationSelectedHover else colors.navigationHover)
            .auroraSelectable(selected, Aurora.shapes.pill, source, enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(16.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.size(4.dp).background(ink, CircleShape))
        }
        Spacer(Modifier.width(8.dp))
        Text(label, style = Aurora.typography.label, color = ink)
    }
}
