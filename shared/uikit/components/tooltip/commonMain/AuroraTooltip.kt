package ru.aequicor.uikit.components

import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.*
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import ru.aequicor.uikit.motion.smoothContentSize
import ru.aequicor.uikit.primitives.LocalCanvasText
import ru.aequicor.uikit.primitives.LocalFocusNavigation
import ru.aequicor.uikit.primitives.popupMask
import ru.aequicor.uikit.theme.Aurora

private val LocalTooltipGroup = compositionLocalOf<State<IntRect?>?> { null }

/** Keep the other anchors in a wrapping group available to the pointer. */
@Composable
internal fun TooltipGroup(content: @Composable () -> Unit) {
    val bounds = remember { mutableStateOf<IntRect?>(null) }
    Box(Modifier.onGloballyPositioned { bounds.value = it.boundsInWindow().roundToIntRect() }) {
        CompositionLocalProvider(LocalTooltipGroup provides bounds, content = content)
    }
}

/** A non-focusable hint. Pass null for pointer and keyboard control. */
@Composable
fun AuroraTooltip(
    text: String,
    modifier: Modifier = Modifier,
    visible: Boolean? = null,
    leading: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val hover = remember { MutableInteractionSource() }
    val hovered by hover.collectIsHoveredAsState()
    var focused by remember { mutableStateOf(false) }
    val active = hovered || (focused && LocalFocusNavigation.current?.keyboard != false)
    var dismissed by remember(active) { mutableStateOf(false) }
    val show = visible ?: (active && !dismissed)
    var inView by remember { mutableStateOf(true) }
    Box(modifier.onGloballyPositioned { inView = !it.boundsInWindow().isEmpty }
        .hoverable(hover)
        .onFocusChanged { focused = it.hasFocus }
        .onPreviewKeyEvent {
            if (show && visible == null && it.key == Key.Escape && it.type == KeyEventType.KeyDown) {
                dismissed = true
                true
            } else false
        }
        .focusGroup()
    ) {
        content()
        if (show && inView) {
            val inset = with(LocalDensity.current) { Aurora.spacing.small.roundToPx() }
            val group = LocalTooltipGroup.current?.value
            Popup(
                popupPositionProvider = remember(group, inset) { TooltipPosition(group, inset) },
                properties = PopupProperties(focusable = false, dismissOnClickOutside = false),
            ) {
                // Include the gap in the hover region so the pointer can reach the hint.
                Box(Modifier.hoverable(hover).padding(vertical = Aurora.spacing.extraSmall)) {
                    TooltipLabel(text, leading)
                }
            }
        }
    }
}

@Composable
private fun TooltipLabel(text: String, leading: (@Composable () -> Unit)?) {
    val spacing = Aurora.spacing
    Row(
        modifier = Modifier.widthIn(max = 280.dp)
            .popupMask(Aurora.shapes.small)
            .background(Aurora.colors.textPrimary, Aurora.shapes.small)
            .padding(horizontal = spacing.medium, vertical = spacing.small)
            .smoothContentSize(),
        horizontalArrangement = Arrangement.spacedBy(spacing.small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalContentColor provides Aurora.colors.background, LocalCanvasText provides true) {
            leading?.invoke()
            Text(text, style = Aurora.typography.caption, color = LocalContentColor.current)
        }
    }
}

private class TooltipPosition(val group: IntRect?, val inset: Int) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize,
    ): IntOffset {
        val x = anchorBounds.center.x - popupContentSize.width / 2
        val band = group ?: anchorBounds
        val above = band.top - popupContentSize.height
        val fitsBelow = band.bottom + popupContentSize.height <= windowSize.height
        val y = when {
            fitsBelow && anchorBounds.center.y > band.center.y -> band.bottom
            above >= 0 -> above
            fitsBelow -> band.bottom
            anchorBounds.top >= popupContentSize.height -> anchorBounds.top - popupContentSize.height
            else -> anchorBounds.bottom
        }
        val remaining = (windowSize.width - popupContentSize.width).coerceAtLeast(0)
        val edge = inset.coerceIn(0, remaining / 2)
        return IntOffset(
            x.coerceIn(edge, remaining - edge),
            y.coerceIn(0, (windowSize.height - popupContentSize.height).coerceAtLeast(0)),
        )
    }
}
