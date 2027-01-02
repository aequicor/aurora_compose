package ru.aequicor.uikit.components.selection

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.*
import androidx.compose.ui.input.key.*
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.*
import ru.aequicor.getPlatform
import ru.aequicor.uikit.components.AuroraText
import ru.aequicor.uikit.motion.ControlMotion
import ru.aequicor.uikit.primitives.auroraSelectable
import ru.aequicor.uikit.primitives.keyboardFocusRing
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.theme.LocalAuroraPreferences

/** One tab stop. Arrow keys move the focus and request selection, skipping disabled rows. */
@Composable
fun AuroraRadioGroup(
    label: String,
    options: List<String>,
    selectedIndex: Int?,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    disabledIndices: Set<Int> = emptySet(),
) {
    val colors = Aurora.colors
    val gap = Aurora.spacing.small
    val shape = Aurora.shapes.small
    val touch = LocalAuroraPreferences.current.touchLayout ?: getPlatform().usesTouchLayout
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val active = options.indices.filter { enabled && it !in disabledIndices }
    val stop = selectedIndex?.takeIf { it in active } ?: active.firstOrNull()
    val centers = remember(options.size) { mutableStateMapOf<Int, Float>() }
    val requesters = remember(options.size) { List(options.size) { FocusRequester() } }
    var pending by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(pending, stop) {
        if (stop != null && pending == stop) requesters[stop].requestFocus()
        pending = null
    }
    Box(modifier.widthIn(max = 280.dp).selectableGroup().semantics { contentDescription = label }) {
        Column {
            options.forEachIndexed { index, text ->
                val selected = index == selectedIndex
                val available = enabled && index !in disabledIndices
                val fill by ControlMotion.tint(if (selected) colors.surfaceInset else colors.surfaceInset.copy(alpha = 0f))
                Row(
                    Modifier.fillMaxWidth().heightIn(min = if (touch) 48.dp else 40.dp)
                        .onPlaced { centers[index] = it.positionInParent().y + it.size.height / 2f }
                        .background(fill, shape)
                        .focusRequester(requesters[index])
                        .focusProperties { canFocus = index == stop }
                        .onPreviewKeyEvent { event ->
                            if (!available || event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                            val step = when (event.key) {
                                Key.DirectionDown -> 1
                                Key.DirectionUp -> -1
                                Key.DirectionRight -> if (rtl) -1 else 1
                                Key.DirectionLeft -> if (rtl) 1 else -1
                                else -> return@onPreviewKeyEvent false
                            }
                            val target = active[(active.indexOf(index) + step + active.size) % active.size]
                            if (target != selectedIndex) {
                                pending = target
                                onSelect(target)
                            }
                            true
                        }
                        .keyboardFocusRing(shape)
                        .auroraSelectable(selected, shape, enabled = available) {
                            if (!selected) onSelect(index)
                        }.padding(gap),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Aurora.spacing.medium),
                ) {
                    Spacer(Modifier.size(18.dp).border(1.dp, colors.borderStrong, CircleShape))
                    AuroraText(text, style = Aurora.typography.label.copy(
                        color = if (available) colors.textPrimary else colors.textTertiary,
                    ))
                }
            }
        }
        // Measure actual rows so wrapped labels and large type keep the dot centered.
        val center = selectedIndex?.takeIf { it in options.indices }?.let { centers[it] }
        if (center != null) {
            val top by ControlMotion.thumb(with(LocalDensity.current) { center.toDp() } - 5.dp)
            Spacer(Modifier.offset { IntOffset((gap + 4.dp).roundToPx(), top.roundToPx()) }
                .size(10.dp).testTag("radio-dot")
                .background(if (selectedIndex in active) colors.primary else colors.textTertiary, CircleShape))
        }
    }
}
