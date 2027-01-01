package ru.aequicor.uikit.gallery

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import kotlin.math.roundToInt
import ru.aequicor.uikit.components.AuroraIconButton
import ru.aequicor.uikit.components.dropdown.*
import ru.aequicor.uikit.effects.hoverAction
import ru.aequicor.uikit.gallery.motion.LiveMotion
import ru.aequicor.uikit.gallery.motion.LocalPlayback
import ru.aequicor.uikit.gallery.motion.LocalStoryboardWindow
import ru.aequicor.uikit.gallery.motion.PreviewPlayback
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings

// Reserve space for localized state names and the chevron without moving the preview.
internal val StateSelectorWidth = 176.dp

/** The example owns the value, so direct interactions and the selector stay in sync. */
@Composable
internal fun <T> StatePreview(
    value: T,
    options: List<Pair<T, Label>>,
    onChange: (T) -> Unit,
    title: Label = AuroraStrings.State,
    properties: @Composable () -> Unit,
    code: @Composable () -> String,
    screen: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colors = Aurora.colors
    val playback = LocalPlayback.current
    val selected = options.indexOfFirst { it.first == value }
    val current = options[selected].second.text
    val heading = title.text
    var bounds by remember { mutableStateOf(IntSize.Zero) }
    val density = LocalDensity.current
    val logicalSize = with(density) { bounds.toSize().toDpSize() }
    var zoomed by remember { mutableStateOf(false) }
    val zoomButton = remember { FocusRequester() }
    val picker: @Composable () -> Unit = {
        Box(Modifier.fillMaxWidth().background(colors.background)) {
            AuroraDropdownMenu {
                AuroraDropdownMenuTrigger(
                    text = current,
                    style = AuroraDropdownMenuTriggerStyle.Underlined,
                    modifier = Modifier.width(StateSelectorWidth).testTag("preview-state")
                        .semantics { contentDescription = "$heading, $current" },
                )
                AuroraDropdownMenuContent(Modifier.width(212.dp), align = AuroraDropdownMenuAlign.End) {
                    AuroraDropdownMenuRadioGroup(selected.toString(), { key ->
                        playback?.release()
                        onChange(options[key.toInt()].first)
                    }) {
                        options.forEachIndexed { index, (_, label) ->
                            AuroraDropdownMenuRadioItem(label.text, index.toString(),
                                Modifier.testTag("preview-state-option-$index"), closeOnSelect = true)
                        }
                    }
                }
            }
        }
    }
    val selector: @Composable () -> Unit = {
        PropertyRow(heading, stateLabel = true, content = picker)
    }
    // Stage.Screen already provides the outer frame, expand action and code tab.
    if (screen) {
        Column(Modifier.fillMaxSize()) {
            val spacing = Aurora.spacing
            // Both insets and the gap are snapped to physical pixels. Leave
            // room for their independent rounding at fractional display scales.
            val required = title.widestLabel() + StateSelectorWidth + spacing.extraSmall + spacing.tiny
            BoxWithConstraints(Modifier.fillMaxWidth().background(colors.background)) {
                // Reduce the inset before wrapping. Keep the picker width and
                // the layout decision stable through every language change.
                if (maxWidth < required) {
                    Column(Modifier.fillMaxWidth().padding(horizontal = spacing.small)) {
                        Text(heading, style = Aurora.typography.label, color = colors.textSecondary)
                        Box(Modifier.width(StateSelectorWidth).align(Alignment.End)) { picker() }
                    }
                } else {
                    val inset = minOf(spacing.medium, (maxWidth - required) / 2)
                    Box(Modifier.fillMaxWidth().padding(horizontal = inset)) { selector() }
                }
            }
            Box(Modifier.fillMaxWidth().weight(1f).testTag("live-preview"), propagateMinConstraints = true) {
                LiveMotion(content)
            }
        }
        return
    }
    PreviewWorkspace(selector, properties, code) {
        val space = Aurora.spacing
        Column(
            Modifier.fillMaxWidth().testTag("preview-canvas").previewDots()
                .padding(top = space.small, bottom = space.large),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // The two flexible gaps center the live control above the measurement row.
            Spacer(Modifier.height(0.dp))
            Box(
                Modifier.fillMaxWidth().testTag("live-preview").padding(horizontal = space.large, vertical = space.medium),
                contentAlignment = Alignment.Center,
            ) {
                if (zoomed) {
                    Spacer(Modifier.size(logicalSize))
                } else {
                    Box(Modifier.testTag("preview-content").onSizeChanged { bounds = it }) { LiveMotion(content) }
                }
            }
            Row(
                Modifier.fillMaxWidth().heightIn(min = 40.dp).padding(start = space.medium, end = space.small),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Aurora.spacing.small),
            ) {
                Text("${logicalSize.width.value.roundToInt()} × ${logicalSize.height.value.roundToInt()} dp",
                    modifier = Modifier.weight(1f).testTag("preview-size"),
                    style = Aurora.typography.caption, color = colors.textSecondary)
                AuroraIconButton(
                    icon = AuroraIcons.ZoomIn,
                    contentDescription = AuroraStrings.ZoomPreview.text,
                    onClick = {
                        playback?.playing = false
                        zoomed = true
                    },
                    modifier = Modifier.testTag("preview-zoom").focusRequester(zoomButton),
                )
                if (playback != null && LocalStoryboardWindow.current?.layer == null) AnimationButton(playback)
            }
        }
    }
    if (zoomed) {
        PreviewZoom(logicalSize, onDismiss = {
            zoomed = false
            zoomButton.requestFocus()
        }) { LiveMotion(content) }
    }
}

@Composable
internal fun Modifier.previewDots(firstRow: Dp = 16.dp): Modifier {
    val colors = Aurora.colors
    val ink = colors.brandViolet.copy(alpha = if (colors.isDark) .34f else .27f)
    return drawBehind {
        val step = 16.dp.toPx()
        val radius = 1.05.dp.toPx()
        var y = firstRow.toPx()
        while (y < size.height) {
            var x = step / 2
            while (x < size.width) {
                drawCircle(ink, radius, Offset(x, y))
                x += step
            }
            y += step
        }
    }
}

@Composable
internal fun AnimationButton(playback: PreviewPlayback) {
    val colors = Aurora.colors
    // Row rounds each inset, icon and gap independently at fractional display scales.
    val padding = 10.dp
    val icon = 16.dp
    val gap = 5.dp
    val extra = with(LocalDensity.current) { (2 * padding.roundToPx() + icon.roundToPx() + gap.roundToPx()).toDp() }
    Row(
        Modifier.width(AuroraStrings.Animation.widestLabel(Aurora.typography.bodySmall) + extra)
            .testTag("storyboard-expand").focusRequester(playback.opener)
            .hoverAction(Aurora.shapes.small, colors.navigationSelected, onClick = { playback.open() })
            .padding(horizontal = padding, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(gap, Alignment.CenterHorizontally),
    ) {
        Icon(AuroraIcons.Play, null, Modifier.size(icon), tint = colors.primary)
        Text(AuroraStrings.Animation.text, style = Aurora.typography.bodySmall, color = colors.primary)
    }
}
